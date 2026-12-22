package com.example.agent

import com.example.model.AutonomousActionType
import com.example.model.PlannedAction
import java.util.Calendar
import java.util.UUID

object KarenCommandPlanner {

    private val compoundSplitRegex = Regex("""\s*(?:;\s*|\band\s+then\b|\bthen\b|\band\b(?=\s+(?:turn|set|mute|unmute|run|check|search|google|look|open|find|directions|navigate|call|dial|text|sms|email|copy|read|calculate|compute|convert|schedule|add|create)))""", RegexOption.IGNORE_CASE)

    fun plan(rawInput: String): List<PlannedAction> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()

        // 1. Check multi-step named W.I.F.E. autonomous protocols first
        val lowerFull = trimmed.lowercase()
        if ("night protocol" in lowerFull || "bedtime protocol" in lowerFull) {
            return listOf(
                action(AutonomousActionType.TORCH_OFF, "Ensure flashlight is off"),
                action(AutonomousActionType.VOLUME_MUTE, "Mute media audio"),
                action(
                    AutonomousActionType.SET_ALARM,
                    "Set morning alarm for 07:30",
                    mapOf("hour" to "7", "minute" to "30", "label" to "Karen Wakeup Call"),
                ),
                action(AutonomousActionType.SYSTEM_DIAGNOSTICS, "Run overnight device diagnostics"),
            )
        }
        if ("focus lockdown" in lowerFull || "focus mode" in lowerFull || "pomodoro" in lowerFull) {
            return listOf(
                action(AutonomousActionType.VOLUME_MUTE, "Silence media distractions"),
                action(
                    AutonomousActionType.SET_TIMER,
                    "Start 25-minute focus timer",
                    mapOf("seconds" to (25 * 60).toString(), "label" to "Karen Focus Lockdown"),
                ),
            )
        }
        if ("emergency search" in lowerFull || "emergency protocol" in lowerFull) {
            return listOf(
                action(AutonomousActionType.TORCH_ON, "Activate flashlight beacon"),
                action(AutonomousActionType.SYSTEM_DIAGNOSTICS, "Inspect battery and network health"),
            )
        }

        // 2. Split compound multi-step commands into sequential clauses
        val clauses = trimmed.split(compoundSplitRegex)
            .map { it.trim().trimEnd('.', '!') }
            .filter { it.isNotBlank() }

        val planned = mutableListOf<PlannedAction>()
        for (clause in clauses) {
            parseSingleClause(clause)?.let { planned.add(it) }
        }
        return planned
    }

    private fun parseSingleClause(clause: String): PlannedAction? {
        val lower = clause.lowercase()

        // Linux Background Tasks / Shell Daemon
        if (lower.startsWith("linux ") || "background task" in lower || "background job" in lower || lower.startsWith("cron ") || "sys_audit" in lower) {
            val cmd = when {
                lower.startsWith("linux ") -> clause.substring(6).trim()
                lower.startsWith("cron ") -> clause.substring(5).trim()
                "sys_audit" in lower -> "sh /home/karen/sys_audit.sh"
                else -> clause
                    .replace(Regex("""^(?:run|start|queue)\s+(?:a\s+)?background\s+(?:task|job)\s*(?:to|for)?\s*""", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .ifBlank { "sh /home/karen/sys_audit.sh" }
            }
            return action(
                AutonomousActionType.LINUX_BACKGROUND_TASK,
                "Run Linux background task: $cmd",
                mapOf("command" to cmd),
            )
        }

        // MCP JSON-RPC Dispatch
        if (lower.startsWith("mcp ") || "model context protocol" in lower) {
            val tool = when {
                "flashlight" in lower || "torch" in lower -> "hands.flashlight"
                "timer" in lower -> "hands.timer"
                "volume" in lower -> "hands.volume"
                "search" in lower -> "hands.web_search"
                "linux" in lower -> "linux.exec"
                else -> "hands.diagnostics"
            }
            return action(
                AutonomousActionType.MCP_TOOL_CALL,
                "Dispatch MCP tool '$tool'",
                mapOf("tool" to tool),
            )
        }

        // Swarm Audit & Cross-Check
        if ("swarm audit" in lower || "cross check" in lower || "cross-check" in lower || "flag discrepancies" in lower || "check integrity" in lower) {
            return action(
                AutonomousActionType.SWARM_AUDIT,
                "Run Multi-Constituent Swarm Cross-Check Audit",
            )
        }

        // Active You-N-I-Verse Assembly
        if ("assemble" in lower || "build youniverse" in lower || "active assembly" in lower || "repair artifacts" in lower) {
            return action(
                AutonomousActionType.ASSEMBLE_UNIVERSE,
                "Gather, repair, and assemble You-N-I-Verse artifacts",
            )
        }

        // Synthesize Missing Pieces / Learn from sources
        if ("synthesize" in lower || "build missing" in lower || "missing piece" in lower || "learn from sources" in lower) {
            return action(
                AutonomousActionType.SYNTHESIZE_MISSING,
                "Learn from sources and synthesize missing ontological pieces",
            )
        }

        // Live Internet RAG Search (GitHub / arXiv / Wikipedia / pasted arxiv.org URL)
        if ("live rag" in lower || lower.startsWith("rag ") || lower == "rag" ||
            "search github" in lower || "search arxiv" in lower || "search wikipedia" in lower || "search wiki" in lower ||
            "arxiv.org/" in lower
        ) {
            val providerHint = when {
                "github" in lower -> "GITHUB"
                "arxiv" in lower -> "ARXIV"
                "wiki" in lower -> "WIKIPEDIA"
                else -> "ALL"
            }
            val query = clause
                .replace(Regex("""^(?:live\s+rag|rag|search\s+github(?:\s+for)?|search\s+arxiv(?:\s+for)?|search\s+wikipedia(?:\s+for)?|search\s+wiki(?:\s+for)?|read|ingest|learn)\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "decentralized multi-agent automata" }
            return action(
                AutonomousActionType.RAG_SEARCH,
                "Live RAG search ($providerHint): '$query'",
                mapOf("query" to query, "provider" to providerHint),
            )
        }

        // Train On-Device Experience Neural Network
        if ("train neural" in lower || "train net" in lower || "train experience" in lower || "train memory" in lower) {
            return action(
                AutonomousActionType.TRAIN_NEURAL_NET,
                "Train Experience Neural Net from ingested sources",
            )
        }

        // Proactive Project Check / Status Briefing & Notification
        if ("check my project" in lower || "check project" in lower || "project update" in lower ||
            "project status" in lower || "proactive briefing" in lower || "notify me on project" in lower ||
            "notify me about project" in lower || "current projects" in lower
        ) {
            return action(
                AutonomousActionType.PROACTIVE_BRIEFING,
                "Generate proactive briefing & OS notification for current projects",
            )
        }

        // Execute Project Page
        if (lower.startsWith("run project") || lower.startsWith("start project") || lower.startsWith("execute project")) {
            val hint = clause
                .replace(Regex("""^(?:run|start|execute)\s+project\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
            return action(
                AutonomousActionType.RUN_PROJECT,
                if (hint.isNotBlank()) "Start Project '$hint'" else "Start first queued Project Page",
                mapOf("title" to hint),
            )
        }

        // Optimize Automata & Solve System Issues with Primitives
        if ("optimize" in lower || "solve system" in lower || "primitive" in lower || "heal system" in lower) {
            return action(
                AutonomousActionType.OPTIMIZE_AUTOMATA,
                "Resolve cross-scale primitive issues & optimize all automata",
            )
        }

        // Flashlight / Torch
        if ("flashlight" in lower || "torch" in lower || "flash light" in lower) {
            return when {
                "off" in lower || "disable" in lower || "stop" in lower ->
                    action(AutonomousActionType.TORCH_OFF, "Turn off hardware flashlight")
                "on" in lower || "enable" in lower || "start" in lower ->
                    action(AutonomousActionType.TORCH_ON, "Turn on hardware flashlight")
                else ->
                    action(AutonomousActionType.TORCH_TOGGLE, "Toggle hardware flashlight")
            }
        }

        // System Diagnostics / Battery / Storage / Network
        if (listOf("diagnostic", "diagnostics", "system status", "battery", "storage", "health check", "telemetry").any { it in lower }) {
            return action(AutonomousActionType.SYSTEM_DIAGNOSTICS, "Scan battery, storage, and network telemetry")
        }

        // Timer
        if ("timer" in lower || "countdown" in lower) {
            val seconds = parseDurationSeconds(lower)
            if (seconds > 0) {
                val mins = seconds / 60
                val remSec = seconds % 60
                val label = if (mins > 0 && remSec == 0) "${mins}m Timer" else "${seconds}s Timer"
                return action(
                    AutonomousActionType.SET_TIMER,
                    "Start $label",
                    mapOf("seconds" to seconds.toString(), "label" to "Karen: $label"),
                )
            }
        }

        // Alarm
        if ("alarm" in lower || "wake me" in lower) {
            val parsedTime = parseClockTime(lower)
            if (parsedTime != null) {
                val (hour, minute) = parsedTime
                val formatted = "%02d:%02d".format(hour, minute)
                return action(
                    AutonomousActionType.SET_ALARM,
                    "Set system alarm for $formatted",
                    mapOf("hour" to hour.toString(), "minute" to minute.toString(), "label" to "Karen Alarm"),
                )
            }
        }

        // Calendar Event
        if (listOf("calendar", "schedule", "meeting", "appointment", "remind me to", "event").any { it in lower }) {
            val title = clause
                .replace(Regex("""^(?:add|create|schedule|put)\s+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s+(?:to|on)\s+(?:my\s+)?calendar.*$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""^remind me to\s+""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "Karen Scheduled Task" }
            val startMillis = computeEventMillis(lower)
            return action(
                AutonomousActionType.CREATE_EVENT,
                "Insert calendar event: $title",
                mapOf("title" to title, "startMillis" to startMillis.toString()),
            )
        }

        // Volume / Audio
        if ("mute" in lower && ("volume" in lower || "audio" in lower || "sound" in lower || "media" in lower || lower == "mute")) {
            return action(AutonomousActionType.VOLUME_MUTE, "Mute media audio stream")
        }
        if ("volume" in lower || "louder" in lower || "quieter" in lower) {
            val pctMatch = Regex("""(\d{1,3})\s*%?""").find(lower)
            if (pctMatch != null && ("to" in lower || "at" in lower || "%" in lower)) {
                val pct = pctMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: 50
                return action(
                    AutonomousActionType.VOLUME_SET,
                    "Set media volume to $pct%",
                    mapOf("percent" to pct.toString()),
                )
            }
            if ("up" in lower || "increase" in lower || "louder" in lower || "raise" in lower) {
                return action(
                    AutonomousActionType.VOLUME_ADJUST,
                    "Increase media volume",
                    mapOf("direction" to "up"),
                )
            }
            if ("down" in lower || "decrease" in lower || "quieter" in lower || "lower" in lower) {
                return action(
                    AutonomousActionType.VOLUME_ADJUST,
                    "Decrease media volume",
                    mapOf("direction" to "down"),
                )
            }
        }

        // Clipboard
        if ("clipboard" in lower) {
            if ("read" in lower || "what" in lower || "show" in lower || "check" in lower) {
                return action(AutonomousActionType.READ_CLIPBOARD, "Inspect system clipboard")
            }
            val content = clause
                .replace(Regex("""^copy\s+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s+to\s+(?:my\s+)?clipboard.*$""", RegexOption.IGNORE_CASE), "")
                .trim()
            if (content.isNotBlank()) {
                return action(
                    AutonomousActionType.COPY_CLIPBOARD,
                    "Copy text to clipboard",
                    mapOf("text" to content),
                )
            }
        } else if (lower.startsWith("copy ")) {
            val content = clause.removePrefix("copy ").removePrefix("Copy ").trim()
            if (content.isNotBlank()) {
                return action(
                    AutonomousActionType.COPY_CLIPBOARD,
                    "Copy text to clipboard",
                    mapOf("text" to content),
                )
            }
        }

        // Dial Phone Number
        if (lower.startsWith("call ") || lower.startsWith("dial ")) {
            val target = clause.replace(Regex("""^(?:call|dial)\s+""", RegexOption.IGNORE_CASE), "").trim()
            val digits = target.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
            if (digits.length >= 3) {
                return action(
                    AutonomousActionType.DIAL_NUMBER,
                    "Open dialer for $digits",
                    mapOf("number" to digits),
                )
            }
        }

        // Draft SMS
        if (lower.startsWith("text ") || lower.startsWith("sms ") || lower.startsWith("send a text") || lower.startsWith("message ")) {
            val body = clause
                .replace(Regex("""^(?:send a text to|text|sms|message)\s+""", RegexOption.IGNORE_CASE), "")
                .trim()
            val splitSaying = Regex("""^([^\s]+)\s+(?:saying|that|:)\s*(.+)$""", RegexOption.IGNORE_CASE).find(body)
            val recipient = splitSaying?.groupValues?.get(1)?.filter { it.isDigit() || it == '+' }.orEmpty()
            val messageBody = splitSaying?.groupValues?.get(2)?.trim() ?: body
            return action(
                AutonomousActionType.DRAFT_SMS,
                "Draft SMS message",
                mapOf("recipient" to recipient, "body" to messageBody),
            )
        }

        // Draft Email
        if (lower.startsWith("email ") || lower.startsWith("send email") || lower.startsWith("draft email")) {
            val rest = clause.replace(Regex("""^(?:draft\s+email|send\s+email|email)\s+(?:to\s+)?""", RegexOption.IGNORE_CASE), "").trim()
            val emailMatch = Regex("""([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,})""").find(rest)
            val recipient = emailMatch?.groupValues?.get(1).orEmpty()
            val subjectAndBody = if (emailMatch != null) rest.replace(recipient, "").trim() else rest
            return action(
                AutonomousActionType.DRAFT_EMAIL,
                if (recipient.isNotBlank()) "Draft email to $recipient" else "Draft email",
                mapOf("recipient" to recipient, "subject" to "Karen OS Dispatch", "body" to subjectAndBody),
            )
        }

        // Maps / Directions
        if (lower.startsWith("directions to ") || lower.startsWith("navigate to ") || lower.startsWith("find ") && "near me" in lower) {
            val query = clause
                .replace(Regex("""^(?:directions to|navigate to|find)\s+""", RegexOption.IGNORE_CASE), "")
                .trim()
            if (query.isNotBlank()) {
                return action(
                    AutonomousActionType.MAPS_SEARCH,
                    "Open maps for '$query'",
                    mapOf("query" to query),
                )
            }
        }

        // Open URL
        val urlMatch = Regex("""(https?://\S+|(?:www\.)?[a-z0-9-]+\.(?:com|org|net|io|dev|edu|gov)\S*)""", RegexOption.IGNORE_CASE).find(clause)
        if (urlMatch != null && (lower.startsWith("open ") || lower.startsWith("go to ") || lower.startsWith("visit "))) {
            var url = urlMatch.groupValues[1]
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "https://$url"
            }
            return action(
                AutonomousActionType.OPEN_URL,
                "Launch URL: $url",
                mapOf("url" to url),
            )
        }

        // Web Search
        val searchRegex = Regex("""^(?:search(?:\s+the\s+web)?(?:\s+for)?|google|look\s+up|bing)\s+(.+)$""", RegexOption.IGNORE_CASE)
        val searchMatch = searchRegex.find(clause)
        if (searchMatch != null) {
            val query = searchMatch.groupValues[1].trim()
            if (query.isNotBlank()) {
                return action(
                    AutonomousActionType.WEB_SEARCH,
                    "Web search: '$query'",
                    mapOf("query" to query),
                )
            }
        }

        // Autonomous Math / Tip / Unit Conversion
        if (looksLikeCalculation(lower)) {
            return action(
                AutonomousActionType.CALCULATE,
                "Compute: $clause",
                mapOf("expression" to clause),
            )
        }

        return null
    }

    private fun looksLikeCalculation(lower: String): Boolean {
        if ("tip" in lower && Regex("""\d""").containsMatchIn(lower)) return true
        if (lower.startsWith("calculate ") || lower.startsWith("compute ") || lower.startsWith("convert ")) return true
        return Regex("""(?:what is|what's)?\s*-?\d+(?:\.\d+)?\s*[+\-*/^%x×÷]\s*-?\d+(?:\.\d+)?""").containsMatchIn(lower)
    }

    private fun parseDurationSeconds(lower: String): Int {
        var totalSeconds = 0
        val hourMatch = Regex("""(\d+)\s*(?:hours?|hrs?|h)\b""").find(lower)
        val minMatch = Regex("""(\d+)\s*(?:minutes?|mins?|m)\b""").find(lower)
        val secMatch = Regex("""(\d+)\s*(?:seconds?|secs?|s)\b""").find(lower)
        if (hourMatch != null) totalSeconds += (hourMatch.groupValues[1].toIntOrNull() ?: 0) * 3600
        if (minMatch != null) totalSeconds += (minMatch.groupValues[1].toIntOrNull() ?: 0) * 60
        if (secMatch != null) totalSeconds += secMatch.groupValues[1].toIntOrNull() ?: 0
        if (totalSeconds == 0) {
            val bareNumber = Regex("""\b(\d+)\b""").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            if (bareNumber != null) {
                totalSeconds = bareNumber * 60
            }
        }
        return totalSeconds.coerceAtMost(86_400)
    }

    private fun parseClockTime(lower: String): Pair<Int, Int>? {
        val match = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(a\.?m\.?|p\.?m\.?)?\b""").find(lower) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val amPm = match.groupValues[3].replace(".", "")
        if (amPm == "pm" && hour in 1..11) hour += 12
        if (amPm == "am" && hour == 12) hour = 0
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    private fun computeEventMillis(lower: String): Long {
        val cal = Calendar.getInstance()
        if ("tomorrow" in lower) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val time = parseClockTime(lower)
        if (time != null) {
            cal.set(Calendar.HOUR_OF_DAY, time.first)
            cal.set(Calendar.MINUTE, time.second)
            cal.set(Calendar.SECOND, 0)
        } else {
            cal.add(Calendar.HOUR_OF_DAY, 1)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun action(
        type: AutonomousActionType,
        summary: String,
        params: Map<String, String> = emptyMap(),
    ) = PlannedAction(
        id = UUID.randomUUID().toString(),
        type = type,
        summary = summary,
        params = params,
    )
}
