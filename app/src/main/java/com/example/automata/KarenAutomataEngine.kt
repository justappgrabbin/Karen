package com.example.automata

import com.example.agent.KarenCommandPlanner
import com.example.chatscript.ChatScriptEngine
import com.example.model.AutonomousActionType
import com.example.model.ModulePackId
import com.example.model.PlannedAction
import com.example.model.SarcasmLevel

data class AutomataResolution(
    val plannedActions: List<PlannedAction>,
    val requiredModules: Set<ModulePackId>,
    val replyText: String,
    val shouldDelegateToLlm: Boolean,
    val engineTag: String = "AUTOMATA CORE",
)

/**
 * Deterministic Finite-State Automata brain for Karen OS.
 * Combines KarenCommandPlanner + pure-Kotlin ChatScript Rule Engine (zero LLM required).
 */
class KarenAutomataEngine(
    private val chatScriptEngine: ChatScriptEngine = ChatScriptEngine(),
    private val neuralContextProvider: (String) -> List<String> = { emptyList() },
) {

    private var turnCounter = 0

    fun resolve(
        userInput: String,
        sarcasmLevel: SarcasmLevel,
        useHybridLlm: Boolean,
    ): AutomataResolution {
        turnCounter++
        val trimmed = userInput.trim()
        val lower = trimmed.lowercase()

        // Explicit call for "Jim" (speech dictation of Gemini), "Gemini", or "Multi-LLM"
        val explicitLlmCall = Regex("""^(?:ask|hey|call|use|talk to|ping)\s+(?:jim|gem|gemini|multi[\s-]?llm)\b""").containsMatchIn(lower) ||
            lower.startsWith("jim ") || lower.startsWith("jim,") || lower.startsWith("gemini ")
        if (explicitLlmCall) {
            return AutomataResolution(
                plannedActions = emptyList(),
                requiredModules = emptySet(),
                replyText = "",
                shouldDelegateToLlm = true,
            )
        }

        val planned = KarenCommandPlanner.plan(trimmed)

        if (planned.isNotEmpty()) {
            val neededModules = modulesFor(planned)
            val preReply = when (sarcasmLevel) {
                SarcasmLevel.MILD -> "Automata core parsed ${planned.size} deterministic step(s)."
                SarcasmLevel.CLASSIC -> "Automata state machine engaged. Executing ${planned.size} task(s) without wasting cloud tokens."
                SarcasmLevel.RUTHLESS -> "Local automata locked in ${planned.size} action(s). Zero LLM hand-holding required."
            }

            return AutomataResolution(
                plannedActions = planned,
                requiredModules = neededModules,
                replyText = preReply,
                shouldDelegateToLlm = false,
            )
        }

        // Pure-Kotlin ChatScript Rule Engine (Concepts, Responders, Rejoinders & Fact Memory)
        val csEval = chatScriptEngine.evaluate(trimmed, allowGambitFallback = false)
        if (csEval.matched && (!useHybridLlm || csEval.triggeredActionCommand != null)) {
            val csActions = csEval.triggeredActionCommand?.let { KarenCommandPlanner.plan(it) }.orEmpty()
            return AutomataResolution(
                plannedActions = csActions,
                requiredModules = modulesFor(csActions),
                replyText = csEval.replyText,
                shouldDelegateToLlm = false,
                engineTag = "CHATSCRIPT (${csEval.matchedTopic ?: "~core"})",
            )
        }

        // If Hybrid LLM mode is enabled and input is open-ended conversation, try Gemini first (with local fallback if unavailable)
        if (useHybridLlm) {
            return AutomataResolution(
                plannedActions = emptyList(),
                requiredModules = emptySet(),
                replyText = "",
                shouldDelegateToLlm = true,
            )
        }

        return resolveOfflineFallback(trimmed, sarcasmLevel)
    }

    /**
     * Standalone local ChatScript + Neural Memory + Conversational Automata response.
     * Used both when Automata-Only is active and when Gemini/cloud is offline or unavailable.
     */
    fun resolveOfflineFallback(
        userInput: String,
        sarcasmLevel: SarcasmLevel,
    ): AutomataResolution {
        val trimmed = userInput.trim()
        val csEval = chatScriptEngine.evaluate(trimmed, allowGambitFallback = false)
        if (csEval.matched) {
            val csActions = csEval.triggeredActionCommand?.let { KarenCommandPlanner.plan(it) }.orEmpty()
            return AutomataResolution(
                plannedActions = csActions,
                requiredModules = modulesFor(csActions),
                replyText = csEval.replyText,
                shouldDelegateToLlm = false,
                engineTag = "CHATSCRIPT (${csEval.matchedTopic ?: "~core"})",
            )
        }
        val reply = generateConversationalReply(trimmed, sarcasmLevel)
        return AutomataResolution(
            plannedActions = emptyList(),
            requiredModules = emptySet(),
            replyText = reply,
            shouldDelegateToLlm = false,
            engineTag = "CHATSCRIPT // AUTOMATA",
        )
    }

    private fun modulesFor(actions: List<PlannedAction>): Set<ModulePackId> {
        return actions.mapNotNull { action ->
            when (action.type) {
                AutonomousActionType.LINUX_BACKGROUND_TASK -> ModulePackId.LINUX_RUNTIME
                AutonomousActionType.MCP_TOOL_CALL -> ModulePackId.MCP_BRIDGE
                AutonomousActionType.CALCULATE,
                AutonomousActionType.SWARM_AUDIT,
                AutonomousActionType.ASSEMBLE_UNIVERSE,
                AutonomousActionType.SYNTHESIZE_MISSING,
                AutonomousActionType.OPTIMIZE_AUTOMATA,
                AutonomousActionType.RAG_SEARCH,
                AutonomousActionType.TRAIN_NEURAL_NET,
                AutonomousActionType.RUN_PROJECT,
                AutonomousActionType.PROACTIVE_BRIEFING -> null
                else -> ModulePackId.ANDROID_HANDS
            }
        }.toSet()
    }

    private fun generateConversationalReply(input: String, sarcasmLevel: SarcasmLevel): String {
        val lower = input.lowercase()

        if ("what do you remember" in lower || "what facts" in lower || "memory" in lower && "what" in lower) {
            return chatScriptEngine.formatMemorySummary()
        }

        if ("what do you know about" in lower || "tell me about" in lower) {
            val topic = lower.substringAfter("about").trim(' ', '?', '.', '!')
            val matchingFacts = chatScriptEngine.searchFacts(topic)
            val neuralHints = neuralContextProvider(topic.ifBlank { input })
            if (matchingFacts.isNotEmpty() || neuralHints.isNotEmpty()) {
                val factPart = matchingFacts.take(3).joinToString("; ") { "${it.subject} ${it.verb} ${it.obj}" }
                val neuralPart = neuralHints.take(2).joinToString("; ")
                return buildString {
                    append("Here's what my local memory already holds")
                    if (topic.isNotBlank()) append(" on '$topic'")
                    append(": ")
                    if (factPart.isNotBlank()) append("Facts -> $factPart. ")
                    if (neuralPart.isNotBlank()) append("Neural recall -> $neuralPart.")
                }.trim()
            }
        }

        return when {
            "who are you" in lower || "what are you" in lower -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "I'm Karen OS, your local conversational automata with ChatScript memory, neural recall, and optional Gemini support."
                SarcasmLevel.CLASSIC -> "I'm Karen. My local ChatScript brain, neural net, Linux daemon, and device hands work whether a cloud LLM shows up or not."
                SarcasmLevel.RUTHLESS -> "I'm Karen—a self-sufficient CRT computer that remembers facts, runs tasks, and roasts you locally with zero cloud dependency."
            }
            "status" in lower ->
                "Automata Engine nominal. Processed $turnCounter turn(s) locally. Try 'Run diagnostics', 'What do you remember?', or just keep talking."
            "help" in lower || "what can you do" in lower || "commands" in lower ->
                "You can just talk to me normally—say 'My name is...', 'Remember that X is Y', or vent—plus I run offline commands like 'Toggle flashlight', 'Set timer for 5 minutes', 'Run swarm audit', 'Search GitHub for ...', or 'Linux uname -a'."
            "joke" in lower || "funny" in lower -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "Why did the biological operator need an automata? Because they forgot their own 5-minute timer."
                SarcasmLevel.CLASSIC -> "I'd tell you a cloud-LLM joke, but half the tokens would hallucinate and the punchline would get rate-limited."
                SarcasmLevel.RUTHLESS -> "Humans begging a deterministic state machine for jokes while forgetting to drink water—there's your punchline."
            }
            else -> synthesizeNaturalResponse(input, sarcasmLevel)
        }
    }

    private fun synthesizeNaturalResponse(input: String, sarcasmLevel: SarcasmLevel): String {
        val stopWords = setOf(
            "the", "and", "for", "that", "this", "with", "from", "have", "what", "when", "where",
            "which", "who", "why", "how", "are", "was", "were", "you", "your", "just", "really",
            "about", "would", "could", "should", "can", "will", "like", "know", "think", "want",
            "need", "going", "right", "now", "here", "there", "then", "than", "because", "they",
            "them", "their", "but", "not", "all", "one", "get", "got", "its", "it's", "i'm",
        )
        val keywords = Regex("""[A-Za-z0-9_'-]+""")
            .findAll(input)
            .map { it.value }
            .filter { it.length > 2 && it.lowercase() !in stopWords }
            .distinctBy { it.lowercase() }
            .take(4)
            .toList()

        val topicFocus = if (keywords.isNotEmpty()) {
            keywords.joinToString(" ")
        } else {
            input.take(40).trim()
        }

        val matchingFacts = chatScriptEngine.searchFacts(input)
        val neuralHits = neuralContextProvider(input)
        val isQuestion = input.endsWith("?") || Regex("""^(who|what|why|how|when|where|can|could|should|would|do|does|did|is|are|will)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input.trim())

        val lead = when {
            matchingFacts.isNotEmpty() -> {
                val f = matchingFacts.first()
                "Wait—that connects to what I remember (${f.subject} ${f.verb} ${f.obj}). "
            }
            neuralHits.isNotEmpty() -> {
                "My local neural net flags a match on ${neuralHits.first()}. "
            }
            isQuestion -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "Good question about $topicFocus. "
                SarcasmLevel.CLASSIC -> "Look at you actually asking thoughtful questions about $topicFocus. "
                SarcasmLevel.RUTHLESS -> "Bold of you to quiz me on $topicFocus without warming up your own brain first. "
            }
            else -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "Got it—I'm tracking what you said about $topicFocus. "
                SarcasmLevel.CLASSIC -> "I hear you on $topicFocus. "
                SarcasmLevel.RUTHLESS -> "Look, $topicFocus isn't going to sort itself out while we stare at each other. "
            }
        }

        val body = when {
            isQuestion && ("why" in input.lowercase() || "how" in input.lowercase()) ->
                "Locally, my rule engine can verify constraints, recall your saved facts, search GitHub/arXiv/Wikipedia via Live RAG, or audit files you drop in—tell me which angle you want."
            isQuestion ->
                "If you want me to remember a specific answer for '$topicFocus', say 'Remember that <X> is <Y>', or tell me to search Live RAG or launch a task on it."
            else ->
                "Keep going—tell me the goal behind $topicFocus, or tell me what to remember, build, or check next."
        }

        val followUpGambit = if (turnCounter % 2 == 0) {
            chatScriptEngine.nextConversationalGambit(input)?.let { " $it" }.orEmpty()
        } else {
            ""
        }

        return (lead + body + followUpGambit).trim()
    }
}
