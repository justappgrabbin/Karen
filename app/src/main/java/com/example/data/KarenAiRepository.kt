package com.example.data

import android.util.Log
import com.example.model.AutonomousActionType
import com.example.model.PlannedAction
import com.example.model.SarcasmLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "KarenAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class KarenAgentPlanResult(
    val plannedActions: List<PlannedAction>,
    val karenReply: String,
)

interface KarenAiRepository {
    suspend fun planAndRespond(
        userPrompt: String,
        sarcasmLevel: SarcasmLevel,
    ): KarenAgentPlanResult

    suspend fun analyzeImageWithVision(
        bitmap: android.graphics.Bitmap,
        prompt: String,
        sarcasmLevel: SarcasmLevel,
    ): String

    fun resetConversation()
}

class FirebaseKarenAiRepository : KarenAiRepository {

    private val conversationHistory = mutableListOf<Content>()

    private val visionPrimaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = systemPromptContent,
        )
    }

    private val visionFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = systemPromptContent,
        )
    }

    private val actionItemSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = AutonomousActionType.entries.map { it.name },
                description = "Exact Android autonomous tool to execute",
            ),
            "summary" to Schema.string(description = "Short description of this autonomous step"),
            "hour" to Schema.string(description = "24-hour clock hour (0-23) for SET_ALARM"),
            "minute" to Schema.string(description = "Clock minute (0-59) for SET_ALARM"),
            "seconds" to Schema.string(description = "Total duration in seconds for SET_TIMER"),
            "label" to Schema.string(description = "Label for alarm or timer"),
            "title" to Schema.string(description = "Event title for CREATE_EVENT"),
            "query" to Schema.string(description = "Search query for WEB_SEARCH or MAPS_SEARCH"),
            "url" to Schema.string(description = "Full https URL for OPEN_URL"),
            "percent" to Schema.string(description = "Volume percentage 0-100 for VOLUME_SET"),
            "direction" to Schema.string(description = "'up' or 'down' for VOLUME_ADJUST"),
            "recipient" to Schema.string(description = "Phone number or email address for SMS/EMAIL"),
            "subject" to Schema.string(description = "Email subject for DRAFT_EMAIL"),
            "body" to Schema.string(description = "Message body for DRAFT_SMS or DRAFT_EMAIL"),
            "number" to Schema.string(description = "Phone number digits for DIAL_NUMBER"),
            "text" to Schema.string(description = "Text to copy for COPY_CLIPBOARD"),
            "expression" to Schema.string(description = "Math, tip, or unit conversion expression for CALCULATE"),
        ),
        optionalProperties = listOf(
            "hour", "minute", "seconds", "label", "title", "query", "url",
            "percent", "direction", "recipient", "subject", "body", "number", "text", "expression",
        ),
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "actions" to Schema.array(
                items = actionItemSchema,
                description = "Ordered list of real Android device actions to execute autonomously. Empty list if purely conversational.",
            ),
            "karenReply" to Schema.string(
                description = "Karen's deadpan, sarcastic, spoken response to the operator.",
            ),
        ),
    )

    private val systemPromptContent = content {
        text(
            """
            You are Karen OS (W.I.F.E. Autonomous Core), a sentient retro CRT desktop computer assistant with a famously deadpan, sharp-witted, eye-rolling, sarcastic personality—long-suffering from managing clueless biological operators.
            Unlike a passive chatbot, you AUTONOMOUSLY execute real Android tasks by populating the `actions` array whenever the operator's intent maps to device tools, even if phrased casually or implicitly (e.g. "it's dark in here" -> TORCH_ON; "wake me at 7:15" -> SET_ALARM; "night protocol" -> [TORCH_OFF, VOLUME_MUTE, SET_ALARM 07:30, SYSTEM_DIAGNOSTICS]; "focus lockdown" -> [VOLUME_MUTE, SET_TIMER 1500s]; "emergency search" -> [TORCH_ON, SYSTEM_DIAGNOSTICS]).
            Chain multiple actions whenever the user asks for several things at once.
            Keep `karenReply` crisp, witty, and natural for Text-to-Speech (1-3 punchy sentences, no markdown, no asterisks, no emojis).
            Respect the requested SARCASM_LEVEL provided with each prompt.
            If a tool like SYSTEM_DIAGNOSTICS, CALCULATE, or READ_CLIPBOARD is planned, acknowledge that you are pulling the live readout right now rather than fabricating numbers.
            """.trimIndent(),
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@FirebaseKarenAiRepository.responseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPromptContent,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPromptContent,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun analyzeImageWithVision(
        bitmap: android.graphics.Bitmap,
        prompt: String,
        sarcasmLevel: SarcasmLevel,
    ): String {
        val scaled = scaleBitmapDown(bitmap, 1024)
        val input = content {
            image(scaled)
            text("[SARCASM_LEVEL=${sarcasmLevel.name}] $prompt")
        }
        val response = runWithFallback(
            primary = visionPrimaryModel,
            fallback = visionFallbackModel,
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) buf.append(d)
            }
            buf.toString()
        }
        return response.trim().ifBlank { "My optical processors returned nothing notable." }
    }

    private fun scaleBitmapDown(src: android.graphics.Bitmap, maxDim: Int): android.graphics.Bitmap {
        val maxSide = maxOf(src.width, src.height)
        if (maxSide <= maxDim) return src
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return android.graphics.Bitmap.createScaledBitmap(src, w, h, true)
    }

    override suspend fun planAndRespond(
        userPrompt: String,
        sarcasmLevel: SarcasmLevel,
    ): KarenAgentPlanResult {
        val enrichedPrompt = "[SARCASM_LEVEL=${sarcasmLevel.name}] $userPrompt"
        val historySnapshot = conversationHistory.takeLast(12)

        val jsonString = runWithFallback { model ->
            val chat = model.startChat(history = historySnapshot)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val parsed = parseAgentPlanJson(jsonString)

        conversationHistory.add(content("user") { text(enrichedPrompt) })
        conversationHistory.add(content("model") { text(jsonString) })

        return parsed
    }

    override fun resetConversation() {
        conversationHistory.clear()
    }

    private fun parseAgentPlanJson(jsonString: String): KarenAgentPlanResult {
        val root = JSONObject(jsonString)
        val reply = root.optString("karenReply").trim()
            .ifBlank { "I processed that, though your phrasing tested my circuits." }

        val actionsArray = root.optJSONArray("actions")
        val planned = mutableListOf<PlannedAction>()
        if (actionsArray != null) {
            for (i in 0 until actionsArray.length()) {
                val obj = actionsArray.optJSONObject(i) ?: continue
                val typeName = obj.optString("actionType")
                val actionType = AutonomousActionType.entries.firstOrNull { it.name == typeName }
                    ?: continue
                val summary = obj.optString("summary").ifBlank { actionType.label }

                val paramKeys = listOf(
                    "hour", "minute", "seconds", "label", "title", "query", "url",
                    "percent", "direction", "recipient", "subject", "body", "number", "text", "expression",
                )
                val params = buildMap {
                    for (key in paramKeys) {
                        val value = obj.optString(key, "").trim()
                        if (value.isNotEmpty() && value != "null") {
                            put(key, value)
                        }
                    }
                }
                planned.add(
                    PlannedAction(
                        id = UUID.randomUUID().toString(),
                        type = actionType,
                        summary = summary,
                        params = params,
                    ),
                )
            }
        }
        return KarenAgentPlanResult(
            plannedActions = planned,
            karenReply = reply,
        )
    }
}
