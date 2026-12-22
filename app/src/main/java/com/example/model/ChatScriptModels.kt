package com.example.model

enum class ChatScriptRuleKind(val prefix: String) {
    RESPONDER("u:"),
    STATEMENT("s:"),
    QUESTION("?:"),
    GAMBIT("t:"),
    REJOINDER_A("a:"),
    REJOINDER_B("b:"),
    REJOINDER_C("c:"),
}

data class ChatScriptRule(
    val id: String,
    val topicName: String,
    val kind: ChatScriptRuleKind,
    val label: String,
    val pattern: String,
    val outputTemplate: String,
    val rejoinders: List<ChatScriptRule> = emptyList(),
)

data class ChatScriptTopic(
    val name: String,
    val keywords: List<String>,
    val flags: Set<String>,
    val gambits: List<ChatScriptRule>,
    val responders: List<ChatScriptRule>,
)

data class ChatScriptFactTriple(
    val subject: String,
    val verb: String,
    val obj: String,
    val source: String = "ChatScript",
)

data class ChatScriptScriptFile(
    val name: String,
    val sourceOrigin: String,
    val content: String,
    val topicCount: Int,
    val conceptCount: Int,
    val ruleCount: Int,
)

data class ChatScriptEvalResult(
    val matched: Boolean,
    val replyText: String,
    val matchedTopic: String?,
    val matchedRuleLabel: String?,
    val ruleKind: ChatScriptRuleKind?,
    val captures: List<String> = emptyList(),
    val triggeredActionCommand: String? = null,
)

data class ChatScriptRepoEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val downloadUrl: String?,
    val sizeBytes: Int,
)

data class ChatScriptTraceEntry(
    val id: String,
    val timestamp: String,
    val userInput: String,
    val replyText: String,
    val topic: String,
    val ruleKind: String,
    val capturesSummary: String,
)
