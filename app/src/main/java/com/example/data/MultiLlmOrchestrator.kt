package com.example.data

import com.example.model.LlmModelConfig
import com.example.model.LlmProviderType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class MultiLlmResponse(
    val modelName: String,
    val modelId: String,
    val providerType: LlmProviderType,
    val succeeded: Boolean,
    val outputText: String,
)

/**
 * Multi-LLM Orchestrator supporting built-in Firebase AI Logic Gemini models
 * PLUS user-configured custom LLMs (additional Gemini IDs, OpenAI-compatible, or custom REST).
 */
class MultiLlmOrchestrator(private val vaultDir: File? = null) {

    private val modelsFile: File? get() = vaultDir?.let { File(it, "llm_models.json") }

    private val defaultModels = listOf(
        LlmModelConfig(
            id = "gemini_primary",
            displayName = "Gemini (Primary • Firebase)",
            providerType = LlmProviderType.FIREBASE_GEMINI,
            modelId = "gemini-4-hydrogen",
            isActive = true,
        ),
        LlmModelConfig(
            id = "gemini_flash",
            displayName = "Gemini 3.5 Flash Lite",
            providerType = LlmProviderType.FIREBASE_GEMINI,
            modelId = "gemini-3.5-flash-lite",
            isActive = false,
        ),
    )

    private val _models = MutableStateFlow(defaultModels)
    val models: StateFlow<List<LlmModelConfig>> = _models.asStateFlow()

    init {
        loadModelsFromDisk()
    }

    fun addCustomModel(
        displayName: String,
        providerType: LlmProviderType,
        modelId: String,
        endpointUrl: String = "",
        apiKey: String = "",
    ): LlmModelConfig {
        val config = LlmModelConfig(
            id = UUID.randomUUID().toString(),
            displayName = displayName.trim().ifBlank { modelId.trim() },
            providerType = providerType,
            modelId = modelId.trim(),
            endpointUrl = endpointUrl.trim(),
            apiKey = apiKey.trim(),
            isActive = true,
        )
        _models.update { it + config }
        saveModelsToDisk()
        return config
    }

    fun toggleModelActive(id: String) {
        _models.update { list ->
            list.map { if (it.id == id) it.copy(isActive = !it.isActive) else it }
        }
        saveModelsToDisk()
    }

    fun removeModel(id: String) {
        if (id == "gemini_primary") return
        _models.update { list -> list.filterNot { it.id == id } }
        saveModelsToDisk()
    }

    suspend fun runMultiLlmCollaboration(prompt: String): List<MultiLlmResponse> = withContext(Dispatchers.IO) {
        val active = _models.value.filter { it.isActive }
        if (active.isEmpty()) return@withContext emptyList()

        coroutineScope {
            active.map { cfg ->
                async { executeSingleModel(cfg, prompt) }
            }.map { it.await() }
        }
    }

    private suspend fun executeSingleModel(cfg: LlmModelConfig, prompt: String): MultiLlmResponse {
        return try {
            val text = when (cfg.providerType) {
                LlmProviderType.FIREBASE_GEMINI -> {
                    withTimeout(22_000L) {
                        val model = Firebase.ai.generativeModel(modelName = cfg.modelId)
                        val resp = model.generateContent(prompt)
                        resp.text?.trim().orEmpty().ifBlank { "Empty response from ${cfg.modelId}" }
                    }
                }
                LlmProviderType.OPENAI_COMPATIBLE -> callOpenAiCompatible(cfg, prompt)
                LlmProviderType.CUSTOM_REST -> callCustomRest(cfg, prompt)
            }
            MultiLlmResponse(
                modelName = cfg.displayName,
                modelId = cfg.modelId,
                providerType = cfg.providerType,
                succeeded = true,
                outputText = text,
            )
        } catch (e: Exception) {
            MultiLlmResponse(
                modelName = cfg.displayName,
                modelId = cfg.modelId,
                providerType = cfg.providerType,
                succeeded = false,
                outputText = "Error: ${e.localizedMessage ?: "Request failed"}",
            )
        }
    }

    private fun callOpenAiCompatible(cfg: LlmModelConfig, prompt: String): String {
        val base = cfg.endpointUrl.trimEnd('/')
        require(base.startsWith("http://") || base.startsWith("https://")) {
            "Valid HTTP/HTTPS endpoint URL required for ${cfg.displayName}"
        }
        val target = if (base.endsWith("/chat/completions")) base else "$base/v1/chat/completions"
        val payload = JSONObject()
            .put("model", cfg.modelId)
            .put(
                "messages",
                JSONArray().put(JSONObject().put("role", "user").put("content", prompt)),
            )
            .toString()

        val conn = (URL(target).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (cfg.apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${cfg.apiKey}")
            }
        }
        return try {
            conn.outputStream.bufferedWriter().use { it.write(payload) }
            val body = if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("HTTP ${conn.responseCode}: ${err.take(120)}")
            }
            val root = JSONObject(body)
            root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                ?.ifBlank { body.take(240) } ?: body.take(240)
        } finally {
            conn.disconnect()
        }
    }

    private fun callCustomRest(cfg: LlmModelConfig, prompt: String): String {
        val base = cfg.endpointUrl.trim()
        require(base.startsWith("http://") || base.startsWith("https://")) {
            "Valid HTTP/HTTPS endpoint URL required"
        }
        val payload = JSONObject()
            .put("model", cfg.modelId)
            .put("prompt", prompt)
            .put("stream", false)
            .toString()

        val conn = (URL(base).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (cfg.apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${cfg.apiKey}")
            }
        }
        return try {
            conn.outputStream.bufferedWriter().use { it.write(payload) }
            val body = if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val root = runCatching { JSONObject(body) }.getOrNull()
            root?.optString("response")?.ifBlank { null }
                ?: root?.optString("output")?.ifBlank { null }
                ?: root?.optString("text")?.ifBlank { null }
                ?: body.take(300)
        } finally {
            conn.disconnect()
        }
    }

    private fun saveModelsToDisk() {
        val file = modelsFile ?: return
        runCatching {
            file.parentFile?.mkdirs()
            val arr = JSONArray()
            _models.value.forEach { m ->
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("displayName", m.displayName)
                        .put("providerType", m.providerType.name)
                        .put("modelId", m.modelId)
                        .put("endpointUrl", m.endpointUrl)
                        .put("apiKey", m.apiKey)
                        .put("isActive", m.isActive),
                )
            }
            file.writeText(arr.toString(2))
        }
    }

    private fun loadModelsFromDisk() {
        val file = modelsFile ?: return
        if (!file.exists()) return
        runCatching {
            val arr = JSONArray(file.readText())
            val list = mutableListOf<LlmModelConfig>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val pType = LlmProviderType.entries.firstOrNull { it.name == o.optString("providerType") }
                    ?: LlmProviderType.FIREBASE_GEMINI
                list.add(
                    LlmModelConfig(
                        id = o.getString("id"),
                        displayName = o.optString("displayName", o.getString("modelId")),
                        providerType = pType,
                        modelId = o.getString("modelId"),
                        endpointUrl = o.optString("endpointUrl", ""),
                        apiKey = o.optString("apiKey", ""),
                        isActive = o.optBoolean("isActive", true),
                    ),
                )
            }
            if (list.isNotEmpty()) {
                _models.value = list
            }
        }
    }
}
