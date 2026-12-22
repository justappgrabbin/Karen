package com.example.agent

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import com.example.model.AutonomousActionType
import com.example.model.ExecutedStep
import com.example.model.PlannedAction
import com.example.model.SarcasmLevel
import com.example.model.TaskStepStatus
import kotlin.math.pow
import kotlin.math.roundToInt

data class StepExecutionResult(
    val step: ExecutedStep,
    val succeeded: Boolean,
)

class AutonomousTaskExecutor(private val context: Context) {

    private var torchCurrentlyOn = false

    fun execute(action: PlannedAction): StepExecutionResult {
        return try {
            val detail = when (action.type) {
                AutonomousActionType.TORCH_ON -> setTorch(true)
                AutonomousActionType.TORCH_OFF -> setTorch(false)
                AutonomousActionType.TORCH_TOGGLE -> setTorch(!torchCurrentlyOn)
                AutonomousActionType.SET_ALARM -> setAlarm(action.params)
                AutonomousActionType.SET_TIMER -> setTimer(action.params)
                AutonomousActionType.CREATE_EVENT -> createCalendarEvent(action.params)
                AutonomousActionType.WEB_SEARCH -> webSearch(action.params["query"].orEmpty())
                AutonomousActionType.OPEN_URL -> openUrl(action.params["url"].orEmpty())
                AutonomousActionType.MAPS_SEARCH -> openMaps(action.params["query"].orEmpty())
                AutonomousActionType.VOLUME_SET -> setVolumePercent(action.params["percent"]?.toIntOrNull() ?: 50)
                AutonomousActionType.VOLUME_ADJUST -> adjustVolume(action.params["direction"] == "up")
                AutonomousActionType.VOLUME_MUTE -> muteVolume()
                AutonomousActionType.DRAFT_SMS -> draftSms(action.params["recipient"].orEmpty(), action.params["body"].orEmpty())
                AutonomousActionType.DRAFT_EMAIL -> draftEmail(
                    action.params["recipient"].orEmpty(),
                    action.params["subject"].orEmpty(),
                    action.params["body"].orEmpty(),
                )
                AutonomousActionType.DIAL_NUMBER -> dialNumber(action.params["number"].orEmpty())
                AutonomousActionType.COPY_CLIPBOARD -> copyClipboard(action.params["text"].orEmpty())
                AutonomousActionType.READ_CLIPBOARD -> readClipboard()
                AutonomousActionType.SYSTEM_DIAGNOSTICS -> runSystemDiagnostics()
                AutonomousActionType.CALCULATE -> evaluateCalculation(action.params["expression"].orEmpty())
                AutonomousActionType.LINUX_BACKGROUND_TASK ->
                    "Dispatched to Linux Automata Daemon: ${action.params["command"] ?: action.summary}"
                AutonomousActionType.MCP_TOOL_CALL ->
                    "Routed via MCP JSON-RPC 2.0: ${action.params["tool"] ?: action.summary}"
                AutonomousActionType.SWARM_AUDIT ->
                    "Multi-Constituent Swarm cross-check triggered"
                AutonomousActionType.ASSEMBLE_UNIVERSE ->
                    "You-N-I-Verse Active Assembly triggered"
                AutonomousActionType.SYNTHESIZE_MISSING ->
                    "Knowledge synthesis triggered"
                AutonomousActionType.OPTIMIZE_AUTOMATA ->
                    "Universal Primitive optimization triggered"
                AutonomousActionType.RAG_SEARCH ->
                    "Live RAG query queued for ${action.params["query"] ?: "You-N-I-Verse"}"
                AutonomousActionType.TRAIN_NEURAL_NET ->
                    "Experience Neural Network training triggered"
                AutonomousActionType.RUN_PROJECT ->
                    "Project Execution Engine triggered"
                AutonomousActionType.PROACTIVE_BRIEFING ->
                    "Proactive project briefing & OS notification triggered"
            }
            StepExecutionResult(
                step = ExecutedStep(
                    id = action.id,
                    actionType = action.type,
                    summary = action.summary,
                    status = TaskStepStatus.SUCCEEDED,
                    detail = detail,
                ),
                succeeded = true,
            )
        } catch (e: Exception) {
            StepExecutionResult(
                step = ExecutedStep(
                    id = action.id,
                    actionType = action.type,
                    summary = action.summary,
                    status = TaskStepStatus.FAILED,
                    detail = e.localizedMessage ?: "Hardware/Intent execution blocked on this device.",
                ),
                succeeded = false,
            )
        }
    }

    fun buildSarcasticSummary(
        steps: List<ExecutedStep>,
        sarcasmLevel: SarcasmLevel,
    ): String {
        val succeededCount = steps.count { it.status == TaskStepStatus.SUCCEEDED }
        val failedCount = steps.count { it.status == TaskStepStatus.FAILED }

        val firstHighlight = steps.firstOrNull()?.detail.orEmpty()
        val opener = when {
            failedCount == 0 && steps.size > 1 -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "All ${steps.size} tasks completed cleanly."
                SarcasmLevel.CLASSIC -> "Done. I chained all ${steps.size} of your little errands autonomously while you watched."
                SarcasmLevel.RUTHLESS -> "All ${steps.size} steps executed flawlessly. You really couldn't lift a finger for any of those?"
            }
            failedCount == 0 -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "Task complete."
                SarcasmLevel.CLASSIC -> "Handled it myself, as usual."
                SarcasmLevel.RUTHLESS -> "Executed. Try not to strain a muscle congratulating me."
            }
            succeededCount > 0 -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "$succeededCount task(s) succeeded, $failedCount failed."
                SarcasmLevel.CLASSIC -> "$succeededCount worked, $failedCount threw an error. Your hardware needs therapy."
                SarcasmLevel.RUTHLESS -> "$succeededCount succeeded and $failedCount failed. Even my patience has hardware limits."
            }
            else -> when (sarcasmLevel) {
                SarcasmLevel.MILD -> "I couldn't complete that action on this device."
                SarcasmLevel.CLASSIC -> "Execution failed. Blame the device, definitely not my programming."
                SarcasmLevel.RUTHLESS -> "Complete failure. Check your device capabilities before barking orders at me."
            }
        }

        return if (steps.size == 1 && firstHighlight.isNotBlank()) {
            "$opener $firstHighlight"
        } else {
            val details = steps.joinToString("; ") { "${it.actionType.label}: ${it.detail}" }
            "$opener ($details)"
        }
    }

    private fun setTorch(enabled: Boolean): String {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val flashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: throw IllegalStateException("No camera flash unit found on this hardware.")
        cameraManager.setTorchMode(flashCameraId, enabled)
        torchCurrentlyOn = enabled
        return if (enabled) "Flashlight beam activated." else "Flashlight beam deactivated."
    }

    private fun setAlarm(params: Map<String, String>): String {
        val hour = params["hour"]?.toIntOrNull() ?: 7
        val minute = params["minute"]?.toIntOrNull() ?: 30
        val label = params["label"] ?: "Karen Alarm"
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No system Clock app available to register alarms.")
        return "Alarm scheduled for %02d:%02d.".format(hour, minute)
    }

    private fun setTimer(params: Map<String, String>): String {
        val seconds = params["seconds"]?.toIntOrNull() ?: 300
        val label = params["label"] ?: "Karen Timer"
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No system Clock app available to run timers.")
        return "Countdown timer started for ${seconds}s."
    }

    private fun createCalendarEvent(params: Map<String, String>): String {
        val title = params["title"] ?: "Karen Event"
        val startMillis = params["startMillis"]?.toLongOrNull() ?: System.currentTimeMillis()
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3_600_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No Calendar app available to save the event.")
        return "Calendar composer opened for '$title'."
    }

    private fun webSearch(query: String): String {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            launchIntentOrThrow(intent, "")
            "Dispatched web search for '$query'."
        } catch (_: Exception) {
            val encoded = Uri.encode(query)
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchIntentOrThrow(fallback, "No browser available for web search.")
            "Opened browser search for '$query'."
        }
    }

    private fun openUrl(url: String): String {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No browser available to open $url.")
        return "Opened $url."
    }

    private fun openMaps(query: String): String {
        val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No maps app installed for navigation.")
        return "Launched map search for '$query'."
    }

    private fun setVolumePercent(percent: Int): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent / 100f) * max).roundToInt().coerceIn(0, max)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return "Media volume set to $percent% ($target/$max)."
    }

    private fun adjustVolume(up: Boolean): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val direction = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return "Media volume adjusted to $current/$max."
    }

    private fun muteVolume(): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        return "Media audio stream silenced (0%)."
    }

    private fun draftSms(recipient: String, body: String): String {
        val uri = Uri.parse("smsto:${Uri.encode(recipient)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No SMS messaging app found.")
        return "Prepared SMS draft${if (recipient.isNotBlank()) " to $recipient" else ""}."
    }

    private fun draftEmail(recipient: String, subject: String, body: String): String {
        val uri = Uri.parse("mailto:${Uri.encode(recipient)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No email client available.")
        return "Prepared email draft${if (recipient.isNotBlank()) " to $recipient" else ""}."
    }

    private fun dialNumber(number: String): String {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchIntentOrThrow(intent, "No phone dialer app available.")
        return "Opened dialer with $number."
    }

    private fun copyClipboard(text: String): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Karen OS", text))
        return "Copied '$text' to clipboard."
    }

    private fun readClipboard(): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip
        val itemText = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
        } else {
            ""
        }
        return if (itemText.isBlank()) "Clipboard is completely empty." else "Clipboard contains: '$itemText'"
    }

    private fun runSystemDiagnostics(): String {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val statFs = StatFs(Environment.getDataDirectory().path)
        val freeGb = (statFs.availableBytes / (1024.0 * 1024.0 * 1024.0))

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val netCaps = cm.getNetworkCapabilities(cm.activeNetwork)
        val netLabel = when {
            netCaps == null -> "Offline"
            netCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            netCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            netCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        val batteryText = if (pct >= 0) "$pct% (${if (charging) "Charging" else "Discharging"})" else "Unknown"
        return "Battery: $batteryText | Free Storage: ${"%.1f".format(freeGb)} GB | Network: $netLabel | Device: ${Build.MODEL} (API ${Build.VERSION.SDK_INT})"
    }

    private fun evaluateCalculation(raw: String): String {
        val lower = raw.lowercase()
        // Tip calculator: e.g. "calculate 15% tip on 48.50"
        val tipRegex = Regex("""(\d+(?:\.\d+)?)\s*%\s*tip\s*(?:on|of)\s*(\d+(?:\.\d+)?)""")
        val tipMatch = tipRegex.find(lower)
        if (tipMatch != null) {
            val pct = tipMatch.groupValues[1].toDouble()
            val bill = tipMatch.groupValues[2].toDouble()
            val tip = bill * (pct / 100.0)
            val total = bill + tip
            return "${pct.toInt()}% tip on $${"%.2f".format(bill)} is $${"%.2f".format(tip)} (Total: $${"%.2f".format(total)})."
        }

        // Temperature conversion: e.g. "convert 72 f to c"
        val tempRegex = Regex("""(-?\d+(?:\.\d+)?)\s*°?\s*([cf])\s*(?:to|in)\s*°?\s*([cf])""")
        val tempMatch = tempRegex.find(lower)
        if (tempMatch != null) {
            val value = tempMatch.groupValues[1].toDouble()
            val from = tempMatch.groupValues[2]
            val to = tempMatch.groupValues[3]
            if (from == "f" && to == "c") {
                val c = (value - 32.0) * 5.0 / 9.0
                return "${"%.1f".format(value)}°F = ${"%.1f".format(c)}°C."
            } else if (from == "c" && to == "f") {
                val f = value * 9.0 / 5.0 + 32.0
                return "${"%.1f".format(value)}°C = ${"%.1f".format(f)}°F."
            }
        }

        // Generic math expression
        val sanitized = lower
            .replace("×", "*")
            .replace("x", "*")
            .replace("÷", "/")
            .replace(Regex("""[^0-9.+\-*/^()% ]"""), " ")
            .trim()
        val result = MathEvaluator.evaluate(sanitized)
            ?: throw IllegalArgumentException("Could not parse arithmetic expression '$raw'.")
        val formatted = if (result % 1.0 == 0.0) result.toLong().toString() else "%.4f".format(result).trimEnd('0').trimEnd('.')
        return "Result = $formatted"
    }

    private fun launchIntentOrThrow(intent: Intent, fallbackError: String) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            throw IllegalStateException(fallbackError.ifBlank { e.localizedMessage ?: "Target app unavailable." })
        }
    }
}

private object MathEvaluator {
    fun evaluate(expr: String): Double? {
        val tokens = expr.replace(" ", "")
        if (tokens.isEmpty()) return null
        return try {
            val parser = Parser(tokens)
            val v = parser.parseExpression()
            if (parser.pos == tokens.length) v else null
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val s: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x /= d
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') {
                pos++; return parseFactor()
            }
            if (pos < s.length && s[pos] == '-') {
                pos++; return -parseFactor()
            }
            var x: Double
            val startPos = pos
            if (pos < s.length && s[pos] == '(') {
                pos++
                x = parseExpression()
                if (pos < s.length && s[pos] == ')') pos++
            } else {
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                if (startPos == pos) throw IllegalArgumentException("Unexpected char")
                x = s.substring(startPos, pos).toDouble()
            }
            if (pos < s.length && s[pos] == '^') {
                pos++
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
