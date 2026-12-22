package com.example.linux

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.model.BackgroundJob
import com.example.model.BackgroundJobStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class LinuxAutomataRuntime(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val rootDir: File
        get() = File(context.filesDir, "karen_linux_rootfs")

    private var currentVirtualPath = "/home/karen"

    private val _shellHistory = MutableStateFlow<List<String>>(
        listOf(
            "KarenLinux 4.2-automata (ttyS0)",
            "Type 'help' for commands or queue a background daemon job.",
        ),
    )
    val shellHistory: StateFlow<List<String>> = _shellHistory.asStateFlow()

    private val _cwd = MutableStateFlow("/home/karen")
    val cwd: StateFlow<String> = _cwd.asStateFlow()

    private val _backgroundJobs = MutableStateFlow<List<BackgroundJob>>(emptyList())
    val backgroundJobs: StateFlow<List<BackgroundJob>> = _backgroundJobs.asStateFlow()

    fun isInstalled(): Boolean = File(rootDir, "etc/karen-release").exists()

    suspend fun runCommand(rawCommand: String): String {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return ""
        appendHistory("karen@sandbox:$currentVirtualPath$ $trimmed")

        val output = withContext(Dispatchers.IO) {
            executeLine(trimmed)
        }
        if (output == "__CLEAR__") {
            _shellHistory.value = emptyList()
            return "Terminal cleared."
        }
        if (output.isNotBlank()) {
            output.lines().forEach { appendHistory(it) }
        }
        return output
    }

    fun enqueueBackgroundJob(name: String, scriptCommand: String): BackgroundJob {
        val job = BackgroundJob(
            id = UUID.randomUUID().toString(),
            name = name,
            command = scriptCommand,
            status = BackgroundJobStatus.QUEUED,
            outputLines = listOf("[QUEUED] $scriptCommand"),
            timestamp = timeFormat.format(Date()),
        )
        _backgroundJobs.update { listOf(job) + it }

        scope.launch {
            updateJob(job.id) {
                it.copy(
                    status = BackgroundJobStatus.RUNNING,
                    outputLines = it.outputLines + "[RUNNING] Executing in Linux Automata worker…",
                )
            }
            delay(350L)

            val lines = mutableListOf<String>()
            var failed = false
            try {
                for (line in scriptCommand.lines().map { it.trim() }.filter { it.isNotBlank() }) {
                    val res = withContext(Dispatchers.IO) { executeLine(line) }
                    if (res.isNotBlank()) {
                        lines.addAll(res.lines())
                    }
                    delay(140L)
                }
                withContext(Dispatchers.IO) {
                    val logFile = File(rootDir, "var/log/automata.log")
                    logFile.parentFile?.mkdirs()
                    logFile.appendText("[${timeFormat.format(Date())}] JOB '$name' completed.\n")
                }
            } catch (e: Exception) {
                failed = true
                lines.add("[ERROR] ${e.localizedMessage ?: "Job failed"}")
            }

            updateJob(job.id) {
                it.copy(
                    status = if (failed) BackgroundJobStatus.FAILED else BackgroundJobStatus.COMPLETED,
                    outputLines = it.outputLines + lines + if (failed) "[FAILED]" else "[EXIT 0]",
                )
            }
        }
        return job
    }

    private fun updateJob(id: String, transform: (BackgroundJob) -> BackgroundJob) {
        _backgroundJobs.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }

    private fun executeLine(line: String): String {
        if (!isInstalled()) {
            return "Linux Runtime not installed. Download it in Settings or trigger an auto-download task."
        }

        // Handle simple output redirection '>' or '>>'
        val appendMatch = Regex("""^(.+?)\s*>>\s*(\S+)$""").find(line)
        if (appendMatch != null) {
            val cmdOut = executeCore(appendMatch.groupValues[1].trim())
            val target = resolveVirtualFile(appendMatch.groupValues[2].trim())
            target.parentFile?.mkdirs()
            target.appendText(cmdOut + "\n")
            return ""
        }
        val writeMatch = Regex("""^(.+?)\s*>\s*(\S+)$""").find(line)
        if (writeMatch != null) {
            val cmdOut = executeCore(writeMatch.groupValues[1].trim())
            val target = resolveVirtualFile(writeMatch.groupValues[2].trim())
            target.parentFile?.mkdirs()
            target.writeText(cmdOut + "\n")
            return ""
        }

        return executeCore(line)
    }

    private fun executeCore(line: String): String {
        val parts = tokenize(line)
        if (parts.isEmpty()) return ""
        val cmd = parts[0]
        val args = parts.drop(1)

        return when (cmd) {
            "clear" -> "__CLEAR__"
            "pwd" -> currentVirtualPath
            "whoami" -> "karen"
            "date" -> Date().toString()
            "uname" -> {
                if ("-a" in args) {
                    "KarenLinux karen-crt 4.2.0-automata #1 SMP ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"} Android-Sandbox"
                } else {
                    "KarenLinux"
                }
            }
            "echo" -> args.joinToString(" ")
            "ls" -> listDirectory(args.lastOrNull { !it.startsWith("-") })
            "cd" -> changeDirectory(args.firstOrNull() ?: "/home/karen")
            "mkdir" -> {
                val targetName = args.firstOrNull { !it.startsWith("-") } ?: return "mkdir: missing operand"
                val dir = resolveVirtualFile(targetName)
                if (dir.mkdirs() || dir.exists()) "" else "mkdir: cannot create '$targetName'"
            }
            "touch" -> {
                val targetName = args.firstOrNull() ?: return "touch: missing file operand"
                val file = resolveVirtualFile(targetName)
                file.parentFile?.mkdirs()
                if (!file.exists()) file.createNewFile()
                ""
            }
            "cat" -> {
                val targetName = args.firstOrNull() ?: return "cat: missing file"
                val file = resolveVirtualFile(targetName)
                if (!file.exists()) "cat: $targetName: No such file"
                else if (file.isDirectory) "cat: $targetName: Is a directory"
                else file.readText().trimEnd()
            }
            "rm" -> {
                val recursive = args.any { it == "-r" || it == "-rf" }
                val targetName = args.firstOrNull { !it.startsWith("-") } ?: return "rm: missing operand"
                val file = resolveVirtualFile(targetName)
                if (!file.exists()) return "rm: cannot remove '$targetName': No such file"
                if (file.isDirectory && !recursive) return "rm: cannot remove '$targetName': Is a directory"
                if (file.deleteRecursively()) "" else "rm: failed to remove '$targetName'"
            }
            "grep" -> {
                if (args.size < 2) return "usage: grep <pattern> <file>"
                val pattern = args[0]
                val file = resolveVirtualFile(args[1])
                if (!file.isFile) return "grep: ${args[1]}: No such file"
                file.readLines().filter { pattern in it }.joinToString("\n").ifBlank { "(no matches)" }
            }
            "wc" -> {
                val targetName = args.lastOrNull { !it.startsWith("-") } ?: return "wc: missing file"
                val file = resolveVirtualFile(targetName)
                if (!file.isFile) return "wc: $targetName: No such file"
                val text = file.readText()
                val lines = text.lines().size
                val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                "$lines $words ${text.length} $targetName"
            }
            "df" -> {
                val statFs = StatFs(Environment.getDataDirectory().path)
                val totalMb = statFs.totalBytes / (1024 * 1024)
                val availMb = statFs.availableBytes / (1024 * 1024)
                "Filesystem      Size     Avail    Mounted on\n/dev/sandbox   ${totalMb}M   ${availMb}M   /"
            }
            "free" -> {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                val totalMb = memInfo.totalMem / (1024 * 1024)
                val availMb = memInfo.availMem / (1024 * 1024)
                "              total        used        free\nMem:          ${totalMb}M      ${totalMb - availMb}M      ${availMb}M"
            }
            "ps" -> {
                val activeJobs = _backgroundJobs.value.count { it.status == BackgroundJobStatus.RUNNING }
                "PID   TTY      CMD\n  1   ttyS0    karen-automata-init\n 42   ttyS0    karen-shell\n 88   daemon   bg-workers ($activeJobs active)"
            }
            "sh" -> {
                val scriptName = args.firstOrNull() ?: return "sh: missing script path"
                val scriptFile = resolveVirtualFile(scriptName)
                if (!scriptFile.isFile) return "sh: $scriptName: No such script"
                scriptFile.readLines()
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.startsWith("#") }
                    .mapNotNull { sub -> executeCore(sub).takeIf { it.isNotBlank() } }
                    .joinToString("\n")
            }
            "cron" -> {
                val bgCmd = args.joinToString(" ").ifBlank { "sh /home/karen/sys_audit.sh" }
                val job = enqueueBackgroundJob("Cron: ${bgCmd.take(24)}", bgCmd)
                "Scheduled background job ${job.id.take(8)}: $bgCmd"
            }
            "help" -> """
                KarenLinux Built-in Commands:
                pwd, ls, cd, mkdir, touch, cat, echo, rm, grep, wc
                uname, whoami, date, ps, df, free, sh <script>, cron <cmd>, clear
            """.trimIndent()
            else -> "karen-sh: $cmd: command not found (type 'help')"
        }
    }

    private fun listDirectory(pathArg: String?): String {
        val dir = if (pathArg == null) resolveVirtualFile(".") else resolveVirtualFile(pathArg)
        if (!dir.exists()) return "ls: cannot access '$pathArg': No such file or directory"
        if (dir.isFile) return dir.name
        val entries = dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name })).orEmpty()
        if (entries.isEmpty()) return "(empty)"
        return entries.joinToString("  ") { if (it.isDirectory) "${it.name}/" else it.name }
    }

    private fun changeDirectory(pathArg: String): String {
        val resolvedVirtual = normalizeVirtualPath(pathArg)
        val file = virtualToRealFile(resolvedVirtual)
        if (!file.exists() || !file.isDirectory) {
            return "cd: $pathArg: No such directory"
        }
        currentVirtualPath = resolvedVirtual
        _cwd.value = resolvedVirtual
        return ""
    }

    private fun resolveVirtualFile(pathArg: String): File {
        val virtual = normalizeVirtualPath(pathArg)
        return virtualToRealFile(virtual)
    }

    private fun normalizeVirtualPath(raw: String): String {
        val combined = if (raw.startsWith("/")) raw else "$currentVirtualPath/$raw"
        val stack = mutableListOf<String>()
        for (segment in combined.split("/")) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
                else -> stack.add(segment)
            }
        }
        return "/" + stack.joinToString("/")
    }

    private fun virtualToRealFile(virtualPath: String): File {
        val relative = virtualPath.trimStart('/')
        return if (relative.isEmpty()) rootDir else File(rootDir, relative)
    }

    private fun tokenize(input: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var quoteChar = '"'
        for (ch in input) {
            when {
                inQuotes && ch == quoteChar -> inQuotes = false
                !inQuotes && (ch == '"' || ch == '\'') -> {
                    inQuotes = true
                    quoteChar = ch
                }
                !inQuotes && ch.isWhitespace() -> {
                    if (current.isNotEmpty()) {
                        tokens.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) tokens.add(current.toString())
        return tokens
    }

    private fun appendHistory(line: String) {
        _shellHistory.update { (it + line).takeLast(160) }
    }
}
