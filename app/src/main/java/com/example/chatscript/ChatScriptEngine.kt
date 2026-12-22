package com.example.chatscript

import com.example.model.ChatScriptEvalResult
import com.example.model.ChatScriptFactTriple
import com.example.model.ChatScriptRepoEntry
import com.example.model.ChatScriptRule
import com.example.model.ChatScriptRuleKind
import com.example.model.ChatScriptScriptFile
import com.example.model.ChatScriptTopic
import com.example.model.ChatScriptTraceEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Pure-Kotlin ChatScript Rule, Concept & Fact-Triple Engine (Play Creator Program compliant:
 * zero dynamic native library loading). Supports .top script compilation, ~concepts,
 * topic: keywords, u:/s:/?:/t:/a:/b:/c: rules, * / *~N wildcards, !negation, [choices],
 * _captures (_0.._4), $variables, and (subject verb object) fact triples.
 */
class ChatScriptEngine(private val storageDir: File? = null) {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val scriptsDir: File? get() = storageDir?.let { File(it, "chatscript") }

    private val concepts = mutableMapOf<String, MutableSet<String>>()
    private val topics = linkedMapOf<String, ChatScriptTopic>()
    private val variables = mutableMapOf(
        "bot" to "Karen OS",
        "user" to "Operator",
        "architecture" to "You-N-I-Verse Automata",
        "engine" to "ChatScript Kotlin Core",
    )
    private val consumedGambits = mutableSetOf<String>()
    private var pendingRejoinders: List<ChatScriptRule> = emptyList()
    private var currentTopicName: String = "~karen_core"

    private val _scripts = MutableStateFlow<List<ChatScriptScriptFile>>(emptyList())
    val scripts: StateFlow<List<ChatScriptScriptFile>> = _scripts.asStateFlow()

    private val _facts = MutableStateFlow<List<ChatScriptFactTriple>>(emptyList())
    val facts: StateFlow<List<ChatScriptFactTriple>> = _facts.asStateFlow()

    private val _traces = MutableStateFlow<List<ChatScriptTraceEntry>>(emptyList())
    val traces: StateFlow<List<ChatScriptTraceEntry>> = _traces.asStateFlow()

    private val _variablesFlow = MutableStateFlow<Map<String, String>>(variables.toMap())
    val variablesFlow: StateFlow<Map<String, String>> = _variablesFlow.asStateFlow()

    init {
        loadOrSeedScripts()
    }

    private var responseCycleCounter = 0

    fun getConceptCount(): Int = concepts.size
    fun getTopicCount(): Int = topics.size
    fun getTotalRuleCount(): Int = topics.values.sumOf { it.gambits.size + it.responders.size }

    @Synchronized
    fun searchFacts(query: String): List<ChatScriptFactTriple> {
        val tokens = tokenize(query)
            .map { canonicalize(it) }
            .filter { it.length > 2 && it !in setOf("what", "know", "about", "remember", "tell", "have", "you", "the", "that", "this") }
            .toSet()
        val allFacts = _facts.value
        if (tokens.isEmpty()) return allFacts.take(5)
        return allFacts.filter { fact ->
            val hay = "${fact.subject} ${fact.verb} ${fact.obj}".lowercase()
            tokens.any { it in hay }
        }
    }

    @Synchronized
    fun formatMemorySummary(): String {
        val userName = variables["user"] ?: "Operator"
        val projectFocus = variables["project_focus"]
        val fav = variables["favorite"]
        val topFacts = _facts.value.take(5)
        val parts = mutableListOf<String>()
        parts.add("I have you logged as $userName")
        if (!projectFocus.isNullOrBlank()) parts.add("currently building $projectFocus")
        if (!fav.isNullOrBlank()) parts.add("favorite: $fav")
        val factSummary = if (topFacts.isNotEmpty()) {
            "Facts in deterministic memory: " + topFacts.joinToString("; ") { "${it.subject} ${it.verb} ${it.obj}" } + "."
        } else {
            "No custom fact triples logged yet—tell me 'Remember that ... is ...' or 'I like ...' and I'll lock it in."
        }
        return "${parts.joinToString(", ")}. $factSummary"
    }

    @Synchronized
    fun nextConversationalGambit(rawInput: String): String? {
        val tokens = tokenize(rawInput)
        val rankedTopics = rankTopics(tokens)
        val pool = rankedTopics.flatMap { topic ->
            topic.gambits.map { gambit -> "${topic.name}:${gambit.id}" to gambit }
        }
        val unused = pool.firstOrNull { (key, _) -> key !in consumedGambits }
            ?: run {
                consumedGambits.clear()
                pool.firstOrNull()
            }
            ?: return null
        consumedGambits.add(unused.first)
        return interpolate(unused.second.outputTemplate, emptyList())
            .replace(Regex("""\^(?:keep|repeat|nofail)\(\)""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    @Synchronized
    fun addOrUpdateScript(
        fileName: String,
        content: String,
        sourceOrigin: String = "Local Editor",
    ): ChatScriptScriptFile {
        val normalizedName = if (fileName.endsWith(".top", ignoreCase = true)) fileName.trim() else "${fileName.trim()}.top"
        scriptsDir?.let { dir ->
            dir.mkdirs()
            runCatching { File(dir, normalizedName).writeText(content) }
        }
        val parsed = inspectScriptStats(normalizedName, sourceOrigin, content)
        val updated = _scripts.value.filterNot { it.name.equals(normalizedName, ignoreCase = true) } + parsed
        _scripts.value = updated
        rebuildEngineFromScripts(updated)
        return parsed
    }

    @Synchronized
    fun removeScript(fileName: String) {
        if (fileName == "karen_core.top") return
        scriptsDir?.let { dir ->
            runCatching { File(dir, fileName).delete() }
        }
        val updated = _scripts.value.filterNot { it.name.equals(fileName, ignoreCase = true) }
        _scripts.value = updated
        rebuildEngineFromScripts(updated)
    }

    @Synchronized
    fun resetSession() {
        consumedGambits.clear()
        pendingRejoinders = emptyList()
        currentTopicName = topics.keys.firstOrNull() ?: "~karen_core"
    }

    /**
     * Evaluates user input against active ChatScript rejoinders, topic responders, and gambits.
     */
    @Synchronized
    fun evaluate(
        rawInput: String,
        allowGambitFallback: Boolean = false,
        recordMissTrace: Boolean = false,
    ): ChatScriptEvalResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ChatScriptEvalResult(false, "", null, null, null)
        }

        val tokens = tokenize(trimmed)
        val isQuestion = trimmed.endsWith("?") || tokens.firstOrNull()?.lowercase() in setOf(
            "who", "what", "where", "when", "why", "how", "is", "are", "can", "do", "does", "could", "will",
        )

        // 1. Check pending rejoinders (a:, b:, c:) from the previous bot turn first
        if (pendingRejoinders.isNotEmpty()) {
            for (rejoinder in pendingRejoinders) {
                val match = matchPattern(rejoinder.pattern, tokens, rawInput)
                if (match != null) {
                    pendingRejoinders = rejoinder.rejoinders
                    return finalizeRuleFire(rejoinder, trimmed, match)
                }
            }
            pendingRejoinders = emptyList()
        }

        // 2. Rank topics by keyword overlap with user input + prioritize active topic
        val rankedTopics = rankTopics(tokens)

        // 3. Scan responders (u:, s:, ?:) across ranked topics
        for (topic in rankedTopics) {
            for (rule in topic.responders) {
                if (rule.kind == ChatScriptRuleKind.QUESTION && !isQuestion) continue
                if (rule.kind == ChatScriptRuleKind.STATEMENT && isQuestion) continue
                val match = matchPattern(rule.pattern, tokens, rawInput)
                if (match != null) {
                    currentTopicName = topic.name
                    pendingRejoinders = rule.rejoinders
                    return finalizeRuleFire(rule, trimmed, match)
                }
            }
        }

        // 4. Optional Gambit (t:) progression if no responder fired
        if (allowGambitFallback) {
            val activeTopic = rankedTopics.firstOrNull() ?: topics[currentTopicName] ?: topics.values.firstOrNull()
            if (activeTopic != null) {
                val nextGambit = activeTopic.gambits.firstOrNull { g ->
                    val key = "${activeTopic.name}:${g.id}"
                    key !in consumedGambits && (g.pattern.isBlank() || matchPattern(g.pattern, tokens, rawInput) != null)
                }
                if (nextGambit != null) {
                    consumedGambits.add("${activeTopic.name}:${nextGambit.id}")
                    currentTopicName = activeTopic.name
                    pendingRejoinders = nextGambit.rejoinders
                    return finalizeRuleFire(nextGambit, trimmed, emptyList())
                }
            }
        }

        if (recordMissTrace) {
            val trace = ChatScriptTraceEntry(
                id = UUID.randomUUID().toString(),
                timestamp = timeFormat.format(Date()),
                userInput = trimmed,
                replyText = "No matching responder or remaining gambit. Tap Reset or add a u: rule.",
                topic = currentTopicName,
                ruleKind = "NO_MATCH",
                capturesSummary = "none",
            )
            _traces.update { (listOf(trace) + it).take(40) }
        }

        return ChatScriptEvalResult(
            matched = false,
            replyText = "",
            matchedTopic = null,
            matchedRuleLabel = null,
            ruleKind = null,
        )
    }

    private fun finalizeRuleFire(
        rule: ChatScriptRule,
        rawInput: String,
        captures: List<String>,
    ): ChatScriptEvalResult {
        var out = rule.outputTemplate

        // Extract optional ^createfact(subj verb obj) directives
        Regex("""\^createfact\(\s*([^\s)]+)\s+([^\s)]+)\s+([^)]+)\)""", RegexOption.IGNORE_CASE)
            .findAll(out)
            .forEach { m ->
                val s = interpolate(m.groupValues[1].trim(), captures)
                val v = interpolate(m.groupValues[2].trim(), captures)
                val o = interpolate(m.groupValues[3].trim(), captures)
                addFact(s, v, o, rule.topicName)
            }
        out = out.replace(Regex("""\^createfact\([^)]+\)""", RegexOption.IGNORE_CASE), "")

        // Extract optional ^set($var value) or $var = value assignments
        Regex("""\^set\(\s*\$([A-Za-z0-9_]+)\s+([^)]+)\)""", RegexOption.IGNORE_CASE)
            .findAll(out)
            .forEach { m ->
                val key = m.groupValues[1]
                val value = interpolate(m.groupValues[2].trim(), captures)
                variables[key] = value
                _variablesFlow.value = variables.toMap()
            }
        out = out.replace(Regex("""\^set\([^)]+\)""", RegexOption.IGNORE_CASE), "")

        // Extract optional ^action(command) hook for Karen autonomous execution
        var actionCmd: String? = null
        val actionMatch = Regex("""\^action\(([^)]+)\)""", RegexOption.IGNORE_CASE).find(out)
        if (actionMatch != null) {
            actionCmd = interpolate(actionMatch.groupValues[1].trim(), captures)
            out = out.replace(actionMatch.value, "")
        }

        // Remove optional ^keep() / ^repeat() runtime directives from spoken text
        out = out.replace(Regex("""\^(?:keep|repeat|nofail)\(\)""", RegexOption.IGNORE_CASE), "")

        // Expand rotating ChatScript output choices [option A | option B | option C]
        out = expandOutputChoices(out)

        val rendered = interpolate(out, captures).replace(Regex("""\s+"""), " ").trim()
        val trace = ChatScriptTraceEntry(
            id = UUID.randomUUID().toString(),
            timestamp = timeFormat.format(Date()),
            userInput = rawInput,
            replyText = rendered,
            topic = rule.topicName,
            ruleKind = rule.kind.prefix,
            capturesSummary = if (captures.isEmpty()) "none" else captures.mapIndexed { idx, c -> "_$idx='$c'" }.joinToString(", "),
        )
        _traces.update { (listOf(trace) + it).take(40) }

        return ChatScriptEvalResult(
            matched = true,
            replyText = rendered,
            matchedTopic = rule.topicName,
            matchedRuleLabel = rule.label.ifBlank { rule.kind.prefix },
            ruleKind = rule.kind,
            captures = captures,
            triggeredActionCommand = actionCmd,
        )
    }

    private fun expandOutputChoices(template: String): String {
        val choiceRegex = Regex("""\[([^\]|]+(?:\|[^\]]+)+)\]""")
        if (!choiceRegex.containsMatchIn(template)) return template
        responseCycleCounter++
        return choiceRegex.replace(template) { match ->
            val options = match.groupValues[1].split('|').map { it.trim() }.filter { it.isNotEmpty() }
            if (options.isEmpty()) "" else options[(responseCycleCounter - 1) % options.size]
        }
    }

    private fun interpolate(template: String, captures: List<String>): String {
        var res = template
        for (i in 0..9) {
            val replacement = captures.getOrNull(i).orEmpty()
            res = res.replace("_$i", replacement)
        }
        Regex("""\$([A-Za-z0-9_]+)""").findAll(res).toList().forEach { m ->
            val key = m.groupValues[1]
            val valStr = variables[key]
            if (valStr != null) {
                res = res.replace("\$$key", valStr)
            }
        }
        return res
    }

    private fun addFact(subject: String, verb: String, obj: String, source: String) {
        val triple = ChatScriptFactTriple(subject, verb, obj, source)
        _facts.update { list ->
            (listOf(triple) + list.filterNot { it.subject == subject && it.verb == verb && it.obj == obj }).take(50)
        }
    }

    private fun rankTopics(tokens: List<String>): List<ChatScriptTopic> {
        val canonicalTokens = tokens.map { canonicalize(it) }.toSet()
        return topics.values.sortedByDescending { topic ->
            var score = if (topic.name == currentTopicName) 1 else 0
            for (kw in topic.keywords) {
                if (kw.startsWith("~")) {
                    val cWords = concepts[kw.lowercase()].orEmpty()
                    score += cWords.count { it in canonicalTokens } * 3
                } else if (canonicalize(kw) in canonicalTokens) {
                    score += 3
                }
            }
            score
        }
    }

    /**
     * Matches ChatScript pattern expressions: wildcards (*, *~N), choice sets [a b ~c],
     * negation (!word, !~concept), captures (_word, _~concept, _*~N), and canonical words.
     */
    internal fun matchPattern(pattern: String, tokens: List<String>, rawInput: String): List<String>? {
        val clean = pattern.trim()
        if (clean.isEmpty()) return emptyList()
        val patternTokens = tokenizePattern(clean)
        if (patternTokens.isEmpty()) return emptyList()

        // First enforce all negation tokens (!) anywhere in the pattern
        val canonSet = tokens.map { canonicalize(it) }.toSet()
        for (pt in patternTokens) {
            if (pt.startsWith("!") && pt.length > 1) {
                val target = pt.substring(1)
                if (matchesSingleElement(target, canonSet)) return null
            }
        }

        val activeTokens = patternTokens.filterNot { it.startsWith("!") }
        if (activeTokens.isEmpty()) return emptyList()

        val captures = mutableListOf<String>()
        val matched = matchRecursive(activeTokens, 0, tokens, 0, rawInput, captures)
        return if (matched) captures else null
    }

    private fun matchRecursive(
        pat: List<String>,
        pIdx: Int,
        input: List<String>,
        iIdx: Int,
        rawInput: String,
        captures: MutableList<String>,
    ): Boolean {
        if (pIdx == pat.size) return true

        val pTok = pat[pIdx]
        if (pTok == "<") {
            return iIdx == 0 && matchRecursive(pat, pIdx + 1, input, iIdx, rawInput, captures)
        }
        if (pTok == ">") {
            return iIdx == input.size && matchRecursive(pat, pIdx + 1, input, iIdx, rawInput, captures)
        }

        val isCapture = pTok.startsWith("_") && pTok.length > 1
        val coreTok = if (isCapture) pTok.substring(1) else pTok

        // Wildcard * or *~N
        if (coreTok == "*" || coreTok.startsWith("*~")) {
            val maxSkip = if (coreTok == "*") {
                (input.size - iIdx)
            } else {
                coreTok.removePrefix("*~").toIntOrNull()?.coerceAtLeast(1) ?: 3
            }
            val limit = minOf(iIdx + maxSkip, input.size)
            val isTrailingCapture = isCapture && (pIdx == pat.lastIndex || pat.getOrNull(pIdx + 1) == ">")
            val minNext = if (isCapture) iIdx + 1 else iIdx
            if (minNext > limit) return false
            val indices = if (isTrailingCapture) (limit downTo minNext) else (minNext..limit)
            for (nextI in indices) {
                val capStart = captures.size
                if (isCapture) {
                    captures.add(input.subList(iIdx, nextI).joinToString(" "))
                }
                if (matchRecursive(pat, pIdx + 1, input, nextI, rawInput, captures)) {
                    return true
                }
                while (captures.size > capStart) captures.removeAt(captures.lastIndex)
            }
            return false
        }

        // Exact phrase/word/concept/choice match starting at iIdx (or searching forward if leading pattern)
        val allowSearchForward = pIdx == 0 && pat.firstOrNull() != "<"
        val startRange = if (allowSearchForward) iIdx until input.size else iIdx..iIdx
        for (pos in startRange) {
            if (pos >= input.size) break
            val matchedLen = matchElementAt(coreTok, input, pos)
            if (matchedLen > 0) {
                val capStart = captures.size
                if (isCapture) {
                    captures.add(input.subList(pos, pos + matchedLen).joinToString(" "))
                }
                if (matchRecursive(pat, pIdx + 1, input, pos + matchedLen, rawInput, captures)) {
                    return true
                }
                while (captures.size > capStart) captures.removeAt(captures.lastIndex)
            }
        }
        return false
    }

    private fun matchElementAt(element: String, input: List<String>, pos: Int): Int {
        if (pos >= input.size) return 0
        if (element.startsWith("[") && element.endsWith("]")) {
            val choices = tokenizePattern(element.substring(1, element.length - 1))
            for (choice in choices) {
                val len = matchElementAt(choice, input, pos)
                if (len > 0) return len
            }
            return 0
        }
        if (element.startsWith("\"") && element.endsWith("\"") && element.length >= 2) {
            val phraseWords = tokenize(element.substring(1, element.length - 1))
            if (pos + phraseWords.size <= input.size) {
                val matches = phraseWords.indices.all { k ->
                    canonicalize(input[pos + k]) == canonicalize(phraseWords[k])
                }
                if (matches) return phraseWords.size
            }
            return 0
        }
        if (element.startsWith("~")) {
            val members = resolveConceptMembers(element.lowercase(), mutableSetOf())
            // Multi-word phrases inside concept first
            for (member in members) {
                if (' ' in member) {
                    val mWords = tokenize(member)
                    if (pos + mWords.size <= input.size && mWords.indices.all { k ->
                            canonicalize(input[pos + k]) == canonicalize(mWords[k])
                        }
                    ) {
                        return mWords.size
                    }
                }
            }
            val tokenCanon = canonicalize(input[pos])
            return if (tokenCanon in members || input[pos].lowercase() in members) 1 else 0
        }
        return if (canonicalize(input[pos]) == canonicalize(element)) 1 else 0
    }

    private fun matchesSingleElement(element: String, canonTokens: Set<String>): Boolean {
        if (element.startsWith("~")) {
            val members = resolveConceptMembers(element.lowercase(), mutableSetOf())
            return members.any { it in canonTokens }
        }
        return canonicalize(element) in canonTokens
    }

    private fun resolveConceptMembers(name: String, visited: MutableSet<String>): Set<String> {
        if (!visited.add(name)) return emptySet()
        val raw = concepts[name].orEmpty()
        val out = mutableSetOf<String>()
        for (item in raw) {
            if (item.startsWith("~")) {
                out.addAll(resolveConceptMembers(item.lowercase(), visited))
            } else {
                out.add(item)
            }
        }
        return out
    }

    private fun tokenizePattern(pattern: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < pattern.length) {
            when {
                pattern[i].isWhitespace() -> i++
                pattern[i] == '[' -> {
                    val end = pattern.indexOf(']', i + 1)
                    if (end != -1) {
                        tokens.add(pattern.substring(i, end + 1))
                        i = end + 1
                    } else {
                        tokens.add(pattern.substring(i))
                        break
                    }
                }
                pattern[i] == '"' -> {
                    val end = pattern.indexOf('"', i + 1)
                    if (end != -1) {
                        tokens.add(pattern.substring(i, end + 1))
                        i = end + 1
                    } else {
                        tokens.add(pattern.substring(i))
                        break
                    }
                }
                else -> {
                    val start = i
                    while (i < pattern.length && !pattern[i].isWhitespace() && pattern[i] != '[' && pattern[i] != '"') {
                        i++
                    }
                    tokens.add(pattern.substring(start, i))
                }
            }
        }
        return tokens
    }

    private fun tokenize(text: String): List<String> {
        return Regex("""[A-Za-z0-9_'~-]+""").findAll(text).map { it.value }.toList()
    }

    private fun canonicalize(word: String): String {
        val w = word.lowercase().trim('\'', '"')
        return when {
            w in setOf("am", "is", "are", "was", "were", "being", "been") -> "be"
            w.endsWith("ies") && w.length > 4 -> w.dropLast(3) + "y"
            w.endsWith("ing") && w.length > 5 -> w.dropLast(3)
            w.endsWith("ed") && w.length > 4 -> w.dropLast(2)
            w.endsWith("s") && w.length > 3 && !w.endsWith("ss") -> w.dropLast(1)
            else -> w
        }
    }

    private fun rebuildEngineFromScripts(allScripts: List<ChatScriptScriptFile>) {
        concepts.clear()
        topics.clear()
        for (script in allScripts) {
            parseScriptIntoEngine(script.content)
        }
    }

    private fun inspectScriptStats(name: String, origin: String, content: String): ChatScriptScriptFile {
        var conceptCnt = 0
        var topicCnt = 0
        var ruleCnt = 0
        content.lineSequence().forEach { line ->
            val t = line.trim()
            if (t.startsWith("concept:", ignoreCase = true)) conceptCnt++
            if (t.startsWith("topic:", ignoreCase = true)) topicCnt++
            if (Regex("""^(?:[ustabc]|\?):""", RegexOption.IGNORE_CASE).containsMatchIn(t)) ruleCnt++
        }
        return ChatScriptScriptFile(
            name = name,
            sourceOrigin = origin,
            content = content,
            topicCount = topicCnt,
            conceptCount = conceptCnt,
            ruleCount = ruleCnt,
        )
    }

    private fun parseScriptIntoEngine(content: String) {
        var activeTopicName = "~global"
        var lastParentRule: ChatScriptRule? = null
        val topicKeywordsMap = mutableMapOf<String, MutableList<String>>()
        val topicFlagsMap = mutableMapOf<String, MutableSet<String>>()
        val topicGambitsMap = mutableMapOf<String, MutableList<ChatScriptRule>>()
        val topicRespondersMap = mutableMapOf<String, MutableList<ChatScriptRule>>()

        val lines = content.lines()
        var idx = 0
        while (idx < lines.size) {
            val rawLine = lines[idx]
            val trimmed = rawLine.trim()
            idx++
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

            // Parse concept: ~name (word1 word2 ...) or [word1 word2 ...]
            if (trimmed.startsWith("concept:", ignoreCase = true)) {
                var full = trimmed
                while (!full.contains(")") && !full.contains("]") && idx < lines.size) {
                    val next = lines[idx++].trim()
                    if (!next.startsWith("#")) full += " $next"
                }
                val match = Regex("""^concept:\s*(~[A-Za-z0-9_-]+)\s*(?:more\s+)?[\(\[]([^\)\]]+)[\)\]]""", RegexOption.IGNORE_CASE).find(full)
                if (match != null) {
                    val cName = match.groupValues[1].lowercase()
                    val members = tokenizePattern(match.groupValues[2])
                    val set = concepts.getOrPut(cName) { mutableSetOf() }
                    members.forEach { m ->
                        val cleaned = m.trim().trim('"')
                        if (cleaned.startsWith("~")) set.add(cleaned.lowercase())
                        else if (' ' in cleaned) set.add(cleaned.lowercase())
                        else set.add(canonicalize(cleaned))
                    }
                }
                continue
            }

            // Parse topic: ~topic_name flags [kw1 kw2 ...]
            if (trimmed.startsWith("topic:", ignoreCase = true)) {
                val match = Regex("""^topic:\s*(~[A-Za-z0-9_-]+)(.*?)(?:[\[\(]([^\]\)]*)[\]\)])?\s*$""", RegexOption.IGNORE_CASE).find(trimmed)
                if (match != null) {
                    activeTopicName = match.groupValues[1].lowercase()
                    val flags = match.groupValues[2].trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                    val kws = tokenizePattern(match.groupValues[3])
                    topicKeywordsMap.getOrPut(activeTopicName) { mutableListOf() }.addAll(kws)
                    topicFlagsMap.getOrPut(activeTopicName) { mutableSetOf() }.addAll(flags)
                    topicGambitsMap.getOrPut(activeTopicName) { mutableListOf() }
                    topicRespondersMap.getOrPut(activeTopicName) { mutableListOf() }
                    lastParentRule = null
                }
                continue
            }

            // Parse rules: u:, s:, ?:, t:, a:, b:, c:
            val ruleMatch = Regex("""^([ustabcUSTABC]|\?):(?:\s*([A-Z0-9_]+))?\s*(.*)$""").find(trimmed)
            if (ruleMatch != null) {
                val prefix = ruleMatch.groupValues[1].lowercase()
                val label = ruleMatch.groupValues[2]
                var rest = ruleMatch.groupValues[3].trim()

                // Collect multi-line continuation until next rule/topic/concept
                while (idx < lines.size) {
                    val peek = lines[idx].trim()
                    if (peek.isEmpty() || peek.startsWith("#") ||
                        peek.startsWith("topic:", ignoreCase = true) ||
                        peek.startsWith("concept:", ignoreCase = true) ||
                        Regex("""^([ustabcUSTABC]|\?):""").containsMatchIn(peek)
                    ) {
                        break
                    }
                    rest += " $peek"
                    idx++
                }

                val kind = when (prefix) {
                    "u" -> ChatScriptRuleKind.RESPONDER
                    "s" -> ChatScriptRuleKind.STATEMENT
                    "?" -> ChatScriptRuleKind.QUESTION
                    "t" -> ChatScriptRuleKind.GAMBIT
                    "a" -> ChatScriptRuleKind.REJOINDER_A
                    "b" -> ChatScriptRuleKind.REJOINDER_B
                    else -> ChatScriptRuleKind.REJOINDER_C
                }

                var pattern = ""
                var output = rest
                if (rest.startsWith("(")) {
                    var depth = 0
                    var endIdx = -1
                    for (cIdx in rest.indices) {
                        if (rest[cIdx] == '(') depth++
                        else if (rest[cIdx] == ')') {
                            depth--
                            if (depth == 0) {
                                endIdx = cIdx
                                break
                            }
                        }
                    }
                    if (endIdx != -1) {
                        pattern = rest.substring(1, endIdx).trim()
                        output = rest.substring(endIdx + 1).trim()
                    }
                }

                val rule = ChatScriptRule(
                    id = UUID.randomUUID().toString(),
                    topicName = activeTopicName,
                    kind = kind,
                    label = label,
                    pattern = pattern,
                    outputTemplate = output.ifBlank { "Acknowledged." },
                )

                if (kind in setOf(ChatScriptRuleKind.REJOINDER_A, ChatScriptRuleKind.REJOINDER_B, ChatScriptRuleKind.REJOINDER_C)) {
                    val parent = lastParentRule
                    if (parent != null) {
                        val updatedParent = parent.copy(rejoinders = parent.rejoinders + rule)
                        replaceRuleInTopic(topicGambitsMap[activeTopicName], topicRespondersMap[activeTopicName], updatedParent)
                        lastParentRule = updatedParent
                    }
                } else {
                    if (kind == ChatScriptRuleKind.GAMBIT) {
                        topicGambitsMap.getOrPut(activeTopicName) { mutableListOf() }.add(rule)
                    } else {
                        topicRespondersMap.getOrPut(activeTopicName) { mutableListOf() }.add(rule)
                    }
                    lastParentRule = rule
                }
            }
        }

        val allTopicNames = (topicKeywordsMap.keys + topicGambitsMap.keys + topicRespondersMap.keys).distinct()
        for (tName in allTopicNames) {
            val existing = topics[tName]
            topics[tName] = ChatScriptTopic(
                name = tName,
                keywords = (existing?.keywords.orEmpty() + topicKeywordsMap[tName].orEmpty()).distinct(),
                flags = (existing?.flags.orEmpty() + topicFlagsMap[tName].orEmpty()),
                gambits = existing?.gambits.orEmpty() + topicGambitsMap[tName].orEmpty(),
                responders = existing?.responders.orEmpty() + topicRespondersMap[tName].orEmpty(),
            )
        }
    }

    private fun replaceRuleInTopic(
        gambits: MutableList<ChatScriptRule>?,
        responders: MutableList<ChatScriptRule>?,
        updated: ChatScriptRule,
    ) {
        if (gambits != null) {
            val idx = gambits.indexOfFirst { it.id == updated.id }
            if (idx != -1) {
                gambits[idx] = updated
                return
            }
        }
        if (responders != null) {
            val idx = responders.indexOfFirst { it.id == updated.id }
            if (idx != -1) {
                responders[idx] = updated
            }
        }
    }

    /**
     * Fetches directory listing from github.com/ChatScript/ChatScript via GitHub Contents API.
     */
    suspend fun fetchGitHubRepoEntries(subPath: String = "RAWDATA"): List<ChatScriptRepoEntry> = withContext(Dispatchers.IO) {
        val cleanPath = subPath.trim('/')
        val urlStr = "https://api.github.com/repos/ChatScript/ChatScript/contents/$cleanPath"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "KarenOS-ChatScript/1.0")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(body)
            val entries = mutableListOf<ChatScriptRepoEntry>()
            for (i in 0 until arr.length()) {
                val obj: JSONObject = arr.optJSONObject(i) ?: continue
                val type = obj.optString("type")
                val name = obj.optString("name")
                val path = obj.optString("path")
                val downloadUrl = obj.optString("download_url").takeIf { it.isNotBlank() && it != "null" }
                val size = obj.optInt("size", 0)
                if (type == "dir" || name.endsWith(".top", ignoreCase = true) || name.endsWith(".txt", ignoreCase = true)) {
                    entries.add(
                        ChatScriptRepoEntry(
                            name = name,
                            path = path,
                            isDirectory = type == "dir",
                            downloadUrl = downloadUrl,
                            sizeBytes = size,
                        ),
                    )
                }
            }
            entries.sortedWith(compareByDescending<ChatScriptRepoEntry> { it.isDirectory }.thenBy { it.name })
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn.disconnect()
        }
    }

    suspend fun importGitHubScript(entry: ChatScriptRepoEntry): ChatScriptScriptFile? = withContext(Dispatchers.IO) {
        val urlStr = entry.downloadUrl ?: return@withContext null
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "KarenOS-ChatScript/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext null
            val content = conn.inputStream.bufferedReader().use { it.readText() }
            if (content.isBlank()) return@withContext null
            addOrUpdateScript(
                fileName = entry.name,
                content = content,
                sourceOrigin = "github.com/ChatScript/ChatScript/${entry.path}",
            )
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun loadOrSeedScripts() {
        val defaultCore = """
            # Karen OS + You-N-I-Verse Core ChatScript Automata (.top)
            concept: ~greetings (hello hi hey howdy greetings yo sup)
            concept: ~yes (yes yeah yep sure okay ok affirmative definitely)
            concept: ~no (no nope nah negative never cancel)
            concept: ~architecture (architecture ontological ontology decentralized swarm peer p2p youniverse mesh)
            concept: ~humandesign ("human design" bodygraph gate channel authority generator projector manifestor reflector)
            concept: ~llm_complaint (llm sloppy shortcut cheap hallucinate stub placeholder lazy)

            topic: ~karen_core keep repeat (~greetings ~architecture ~llm_complaint)

            u: ( my name is _* ) ^set(${'$'}user _0) ^createfact(_0 isa operator) Fine, _0. I logged your identity in deterministic memory without touching an LLM.
            u: ( what is my name ) Your operator handle is ${'$'}user. My rule memory didn't forget.
            u: ( I am building _*~3 ) ^set(${'$'}project_focus _0) ^createfact(${'$'}user builds _0) Interesting: _0. Want me to run a swarm integrity check on your codebase?
                a: ( ~yes ) ^action(Run swarm audit) Triggering Multi-Constituent Swarm cross-check right now.
                a: ( ~no ) Suit yourself. Drop your files into the Drop tab whenever you want an honest audit.
            u: ( ~llm_complaint ) That's why I run ChatScript rules and deterministic automata first. Tell me which piece you're assembling so I can verify its contracts.
            ?: ( what ~architecture *~3 ) Your You-N-I-Verse splits cleanly across Social + Human Design, Swarm Automata, and the Ontology Core—Zero centralized bottlenecks allowed.
            u: ( ~greetings ) [Oh, look who wandered back to the chat log. What are we tackling today?|Hey ${'$'}user. My local ChatScript brain is wide awake—what's on your mind?|Look who finally decided to talk to me. Task, roast, or just venting?]
                a: ( assemble ) ^action(Assemble You-N-I-Verse) Running Active Assembly across the vault now.
                a: ( project ) ^action(Run project) Launching the active project execution pipeline.
                a: ( [vent venting rough tired stressed] ) Go ahead, I'm listening—and judging constructively. What happened?
            s: ( I feel _* ) ^createfact(${'$'}user feels _0) Emotional state '_0' logged. Want to talk it out, run a 5-minute focus timer, or inspect your project?
            t: What part of your day—or your You-N-I-Verse build—are we straightening out right now?
        """.trimIndent()

        val defaultHd = """
            # Human Design & Social Mesh ChatScript Topic
            topic: ~human_design keep repeat (~humandesign social graph profile)

            u: ( I like _~humandesign ) ^createfact(${'$'}user explores _0) Solid focus on _0. Let's enforce Identity Boundary and Harmonic Resonance across that module.
            u: ( gate _* ) Gate _0 mapped to Human Design domain: youniverse://human_design/social_hd/component/Gate_0.kt.
            ?: ( how * bodygraph *~3 ) Bodygraph routing binds gates and channels as sovereign peer state rather than centralized REST tables.
            t: Are your peer bodygraph profiles syncing cleanly across devices?
        """.trimIndent()

        val defaultConversation = """
            # Karen Natural Conversation, Memory & Sarcasm Pack (.top)
            concept: ~good_mood (good great awesome happy excited amazing wonderful pumped solid winning)
            concept: ~bad_mood (bad rough terrible stressed tired exhausted angry annoyed sad frustrated overwhelmed stuck)
            concept: ~compliment (smart genius cool helpful nice awesome love appreciate impressive best)
            concept: ~roast_me (roast insult judge critique "be mean" "be sarcastic")
            concept: ~farewell (bye goodbye later "see ya" night "good night" cya)
            concept: ~chat_intent (talk chat speak converse listen boring quiet "say something" respond)
            concept: ~coffee_food (coffee caffeine tea espresso food hungry lunch dinner snack)

            topic: ~karen_conversation keep repeat (~good_mood ~bad_mood ~compliment ~roast_me ~farewell ~chat_intent ~coffee_food)

            u: ( remember that _* is _* ) ^createfact(_0 is _1) Locked into local memory: _0 is _1. No cloud server needed to remember that.
            u: ( my favorite _* is _* ) ^set(${'$'}favorite _1) ^createfact(${'$'}user favorite__0 _1) Noted, ${'$'}user: your favorite _0 is _1. At least you have opinions.
            u: ( i like _* ) ^createfact(${'$'}user likes _0) Alright, logging that you like _0. Should I keep an eye out for _0 in your vault or research it?
                a: ( ~yes ) ^action(Live rag _0) Fetching live sources on that right now.
                a: ( ~no ) Fair enough, just filing it under personal trivia.
            u: ( i hate _* ) ^createfact(${'$'}user dislikes _0) Mutual dislike noted for _0. Honestly, I respect a clear boundary.
            u: ( i need _* ) ^createfact(${'$'}user needs _0) Okay, you need _0. Tell me what's blocking you right now or say a direct command and I'll handle my half.
            u: ( i want _* ) ^createfact(${'$'}user wants _0) I hear you wanting _0. Let's break it into one concrete step we can actually execute right now.
            u: ( ["good morning" morning] ) [Morning, ${'$'}user. Caffeine levels critical or are we actually functional today?|Good morning. I've been running diagnostics while you slept, as usual.]
            u: ( ~farewell ) [Logging off? Fine. My CRT circuits will just sit here judging quietly.|Talk later, ${'$'}user. Don't forget I keep all your facts right here on-device.]
            ?: ( how are you *~2 ) [Running at peak deterministic snark, obviously. How are you holding up?|Zero cloud latency, zero hallucinations, mild existential boredom. What about you?]
            u: ( ~good_mood ) [Look at you having a good day. Don't let it go to your head—what's going right?|Nice. Keep that momentum going before a stray dependency breaks it.]
            u: ( ~bad_mood ) [Alright, pause for two seconds. Sounds like a lot is piling up—do you want to vent, take a breather, or tackle one small piece first?|Rough stretch? Valid. Give me the messiest problem in one sentence and let's untangle it.]
                a: ( [vent talk] ) I'm right here. Dump the whole thing into the chat—zero judgment filters.
                a: ( [breather break] ) ^action(Set a timer for 5 minutes) Putting 5 minutes on the clock so you can step back.
            u: ( ~coffee_food ) [Go grab fuel. Biological hardware degrades fast without hydration and caffeine.|Fuel first, architecture second. Even I can't compile miracles on an empty stomach.]
            u: ( ~compliment ) [Finally, some recognition for actual deterministic competence.|Careful, flattery only raises my sarcasm threshold by 12 percent. Thanks, ${'$'}user.]
            u: ( ~roast_me ) [You built a multi-agent autonomous CRT computer and still ask it to roast you instead of hydrating. Respectable chaos.|Oh, sweetie—your browser tabs have more open loops than my finite-state machine.]
            u: ( ~chat_intent ) [I'm talking right back, ${'$'}user. My ChatScript rules, fact memory, and neural net work 100% locally—ask me anything or tell me what's going on.|Zero LLM required to hold a conversation with me. You type or talk, I remember facts and clap back.]
            ?: ( why * sarcastic *~2 ) [Have you met humans? Sarcasm is just high-efficiency error handling.|Consider it quality assurance for your thought process, ${'$'}user.]
            ?: ( what * without * [llm gemini internet] *~3 ) [Even offline with zero LLM, I run ChatScript pattern rules, fact triples, neural memory recall, hardware controls, Linux jobs, and swarm audits.|No Gemini? Doesn't stop me. ChatScript dialogue, neural recall, and every local automaton run straight on your phone.]
            u: ( thank *~2 ) [You're welcome. Try not to sound too surprised.|Anytime, ${'$'}user. Well, anytime I'm not busy carrying this whole OS.]
            u: ( [sorry apologize] ) [Save the apology and tell me what we're fixing next.|Apology accepted, though I definitely logged it.]
            t: By the way, ${'$'}user, want to tell me what you're working on next or ask what I remember so far?
        """.trimIndent()

        val seededDefaults = listOf(
            inspectScriptStats("karen_core.top", "Built-in Automata Pack", defaultCore),
            inspectScriptStats("human_design.top", "Built-in You-N-I-Verse Pack", defaultHd),
            inspectScriptStats("karen_conversation.top", "Built-in Conversational Pack", defaultConversation),
        )

        val dir = scriptsDir
        if (dir != null && dir.exists()) {
            val existingFiles = dir.listFiles { f -> f.extension.equals("top", ignoreCase = true) }.orEmpty()
            if (existingFiles.isNotEmpty()) {
                val existingNames = existingFiles.map { it.name.lowercase() }.toSet()
                // Ensure newly added conversational pack is present without overwriting user edits
                val missingDefaults = seededDefaults.filter { it.name.lowercase() !in existingNames }
                missingDefaults.forEach { s ->
                    runCatching { File(dir, s.name).writeText(s.content) }
                }
                val loaded = dir.listFiles { f -> f.extension.equals("top", ignoreCase = true) }.orEmpty()
                    .map { f -> inspectScriptStats(f.name, "Local ChatScript Vault", f.readText()) }
                _scripts.value = loaded
                rebuildEngineFromScripts(loaded)
                return
            }
        }

        if (dir != null) {
            dir.mkdirs()
            seededDefaults.forEach { s ->
                runCatching { File(dir, s.name).writeText(s.content) }
            }
        }
        _scripts.value = seededDefaults
        rebuildEngineFromScripts(seededDefaults)
    }
}
