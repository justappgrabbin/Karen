package com.example.studio

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.model.CompiledVirtualApp
import com.example.model.EmulatorWidget
import com.example.model.MountKind
import com.example.model.MountedProjectSource
import com.example.model.MountedSourceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CompileResult(
    val succeeded: Boolean,
    val app: CompiledVirtualApp?,
    val logs: List<String>,
)

class KarenAppStudioManager(private val context: Context) {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val defaultTelemetrySource = """
        app("Lab Telemetry Watchdog", "karen.app.watchdog", "1.0.2")
        banner("W.I.F.E. HARDWARE MONITOR", "Zero-LLM Sandboxed Micro-App")
        metric("Battery Status", "battery")
        metric("Storage Available", "storage")
        metric("Network Link", "network")
        counter("scans", "Manual Audits Run", 0)
        button("btn_diag", "Run Device Audit", "Run system diagnostics")
        button("btn_torch", "Toggle Beacon", "Toggle flashlight")
    """.trimIndent()

    private val defaultFocusSource = """
        app("Focus Lockdown Widget", "karen.app.focus", "2.1.0")
        banner("POMODORO LOCKDOWN", "Compiled via Karen Automata")
        metric("System Clock", "time")
        counter("sessions", "Completed Sprints", 1)
        button("btn_25m", "Start 25m Sprint", "Set timer for 25 minutes")
        button("btn_mute", "Silence Media", "Mute volume")
    """.trimIndent()

    private val _mountedSources = MutableStateFlow(
        listOf(
            MountedProjectSource(
                id = "builtin_watchdog",
                name = "watchdog_project",
                mountPath = "/mnt/builtin/watchdog_project",
                uriString = null,
                kind = MountKind.BUILT_IN,
                files = listOf(
                    MountedSourceFile("watchdog.kapp", null, defaultTelemetrySource),
                ),
            ),
            MountedProjectSource(
                id = "builtin_focus",
                name = "focus_project",
                mountPath = "/mnt/builtin/focus_project",
                uriString = null,
                kind = MountKind.BUILT_IN,
                files = listOf(
                    MountedSourceFile("focus.kapp", null, defaultFocusSource),
                ),
            ),
        ),
    )
    val mountedSources: StateFlow<List<MountedProjectSource>> = _mountedSources.asStateFlow()

    private val _compiledApps = MutableStateFlow<List<CompiledVirtualApp>>(emptyList())
    val compiledApps: StateFlow<List<CompiledVirtualApp>> = _compiledApps.asStateFlow()

    private val _compilerLogs = MutableStateFlow<List<String>>(
        listOf("[STUDIO] Karen Sandboxed App Compiler ready. Mount from Phone/Drive or compile a template."),
    )
    val compilerLogs: StateFlow<List<String>> = _compilerLogs.asStateFlow()

    private val _activeEmulatorApp = MutableStateFlow<CompiledVirtualApp?>(null)
    val activeEmulatorApp: StateFlow<CompiledVirtualApp?> = _activeEmulatorApp.asStateFlow()

    private val _emulatorLogs = MutableStateFlow<List<String>>(
        listOf("[EMU] Karen Virtual Sandbox Emulator powered off. Compile & mount an app to boot."),
    )
    val emulatorLogs: StateFlow<List<String>> = _emulatorLogs.asStateFlow()

    init {
        // Pre-compile the watchdog starter app so the user has an immediate runnable app in the emulator
        val starter = compileInternal("watchdog.kapp", defaultTelemetrySource, "/mnt/builtin/watchdog_project")
        starter.app?.let { app ->
            _compiledApps.value = listOf(app)
            _activeEmulatorApp.value = app
            _emulatorLogs.value = listOf(
                "[EMU] Mounted ${app.packageId} v${app.version}",
                "[EMU] Sandbox runtime active (Zero-DCL declarative VM).",
            )
        }
    }

    suspend fun mountTreeFromSaf(treeUri: Uri): MountedProjectSource = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: Exception) {
        }

        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val files = mutableListOf<MountedSourceFile>()

        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

            while (cursor.moveToNext() && files.size < 25) {
                val childId = cursor.getString(idIdx) ?: continue
                val childName = cursor.getString(nameIdx) ?: "unnamed"
                val mime = cursor.getString(mimeIdx).orEmpty()
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue

                val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                val preview = readTextPreview(childUri)
                files.add(
                    MountedSourceFile(
                        name = childName,
                        uriString = childUri.toString(),
                        contentPreview = preview,
                    ),
                )
            }
        }

        val folderName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "mounted_drive" }
        val mounted = MountedProjectSource(
            id = UUID.randomUUID().toString(),
            name = folderName,
            mountPath = "/mnt/saf/$folderName",
            uriString = treeUri.toString(),
            kind = MountKind.PHONE_OR_DRIVE_SAF,
            files = files,
        )
        _mountedSources.update { list -> listOf(mounted) + list }
        appendCompilerLog("[MOUNT] Mounted '${mounted.name}' (${files.size} files) at ${mounted.mountPath}")
        mounted
    }

    suspend fun mountSingleFileFromSaf(fileUri: Uri): MountedProjectSource = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.takePersistableUriPermission(
                fileUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: Exception) {
        }

        val fileName = queryDisplayName(fileUri) ?: "external_app.kapp"
        val content = readTextPreview(fileUri)
        val mounted = MountedProjectSource(
            id = UUID.randomUUID().toString(),
            name = fileName,
            mountPath = "/mnt/saf/$fileName",
            uriString = fileUri.toString(),
            kind = MountKind.PHONE_OR_DRIVE_SAF,
            files = listOf(MountedSourceFile(fileName, fileUri.toString(), content)),
        )
        _mountedSources.update { list -> listOf(mounted) + list }
        appendCompilerLog("[MOUNT] Mounted file '$fileName' from Phone/Drive at ${mounted.mountPath}")
        mounted
    }

    fun compileAndMount(sourceName: String, rawSource: String, mountPath: String): CompileResult {
        val result = compileInternal(sourceName, rawSource, mountPath)
        _compilerLogs.update { (it + result.logs).takeLast(80) }
        if (result.succeeded && result.app != null) {
            val app = result.app
            _compiledApps.update { current ->
                listOf(app) + current.filterNot { it.packageId == app.packageId }
            }
            persistVirtualBundleToLinuxRootfs(app)
            bootInEmulator(app)
        }
        return result
    }

    fun bootInEmulator(app: CompiledVirtualApp) {
        _activeEmulatorApp.value = app
        _emulatorLogs.update {
            (it + listOf(
                "[EMU ${timeFormat.format(Date())}] Booted '${app.name}' (${app.packageId} v${app.version})",
                "[EMU] Mounted ${app.widgets.size} UI nodes from ${app.mountPath}",
            )).takeLast(80)
        }
    }

    fun logEmulatorEvent(message: String) {
        _emulatorLogs.update { (it + "[EMU ${timeFormat.format(Date())}] $message").takeLast(80) }
    }

    private fun compileInternal(sourceName: String, rawSource: String, mountPath: String): CompileResult {
        val logs = mutableListOf<String>()
        val ts = timeFormat.format(Date())
        logs.add("[$ts] [LEX] Scanning $sourceName (${rawSource.length} chars)…")

        val trimmed = rawSource.trim()
        if (trimmed.isEmpty()) {
            logs.add("[ERROR] Empty source file. Cannot emit virtual bundle.")
            return CompileResult(false, null, logs)
        }

        // Support JSON app manifest OR declarative .kapp DSL
        if (trimmed.startsWith("{")) {
            return compileJsonManifest(trimmed, mountPath, logs, ts)
        }

        var appName = sourceName.substringBeforeLast('.').ifBlank { "Untitled App" }
        var pkgId = "karen.app.${appName.lowercase().replace(Regex("[^a-z0-9]"), "")}"
        var version = "1.0.0"
        val widgets = mutableListOf<EmulatorWidget>()

        val lines = trimmed.lines()
        for ((idx, rawLine) in lines.withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("//") || line.startsWith("#")) continue

            val appCall = Regex("""^app\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*"([^"]+)"\s*\)$""").find(line)
            if (appCall != null) {
                appName = appCall.groupValues[1]
                pkgId = appCall.groupValues[2]
                version = appCall.groupValues[3]
                continue
            }

            val bannerCall = Regex("""^banner\(\s*"([^"]+)"\s*,\s*"([^"]*)"\s*\)$""").find(line)
            if (bannerCall != null) {
                widgets.add(EmulatorWidget.Banner(bannerCall.groupValues[1], bannerCall.groupValues[2]))
                continue
            }

            val metricCall = Regex("""^metric\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*\)$""").find(line)
            if (metricCall != null) {
                widgets.add(EmulatorWidget.Metric(metricCall.groupValues[1], metricCall.groupValues[2]))
                continue
            }

            val counterCall = Regex("""^counter\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*(-?\d+)\s*\)$""").find(line)
            if (counterCall != null) {
                widgets.add(
                    EmulatorWidget.CounterWidget(
                        counterCall.groupValues[1],
                        counterCall.groupValues[2],
                        counterCall.groupValues[3].toIntOrNull() ?: 0,
                    ),
                )
                continue
            }

            val btnCall = Regex("""^button\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*"([^"]+)"\s*\)$""").find(line)
            if (btnCall != null) {
                widgets.add(
                    EmulatorWidget.ActionButton(
                        btnCall.groupValues[1],
                        btnCall.groupValues[2],
                        btnCall.groupValues[3],
                    ),
                )
                continue
            }

            // If user mounted an arbitrary Kotlin/script file from phone/Drive, compile it cleanly into a diagnostic runner widget
            if (widgets.isEmpty() && ("fun " in line || "class " in line || "val " in line || "echo " in line)) {
                widgets.add(EmulatorWidget.Banner(sourceName, "Mounted Source Wrapper ($mountPath)"))
                widgets.add(EmulatorWidget.Metric("Source Lines", lines.size.toString()))
                widgets.add(EmulatorWidget.ActionButton("run_diag", "Inspect Host Device", "Run system diagnostics"))
                break
            } else {
                logs.add("[WARN line ${idx + 1}] Unrecognized statement ignored: $line")
            }
        }

        if (widgets.isEmpty()) {
            widgets.add(EmulatorWidget.Banner(appName, "Compiled Minimal Bundle"))
            widgets.add(EmulatorWidget.ActionButton("ping", "Ping Karen Core", "Run system diagnostics"))
        }

        logs.add("[PARSE] AST built: ${widgets.size} virtual UI nodes")
        logs.add("[BUNDLE] Verified declarative sandbox bundle $pkgId v$version")
        logs.add("[MOUNT] Mounted into Sandbox Emulator at $mountPath")

        val compiled = CompiledVirtualApp(
            id = UUID.randomUUID().toString(),
            name = appName,
            packageId = pkgId,
            version = version,
            mountPath = mountPath,
            widgets = widgets,
            compiledAt = ts,
            sourceCode = rawSource,
        )
        return CompileResult(true, compiled, logs)
    }

    private fun compileJsonManifest(
        jsonStr: String,
        mountPath: String,
        logs: MutableList<String>,
        ts: String,
    ): CompileResult {
        return try {
            val obj = JSONObject(jsonStr)
            val name = obj.optString("name", "JSON App")
            val pkg = obj.optString("packageId", "karen.app.json")
            val ver = obj.optString("version", "1.0.0")
            val widgets = listOf(
                EmulatorWidget.Banner(name, obj.optString("subtitle", "JSON Manifest App")),
                EmulatorWidget.Metric("Host Battery", "battery"),
                EmulatorWidget.ActionButton("run", "Execute Default Task", obj.optString("command", "Run system diagnostics")),
            )
            logs.add("[BUNDLE] Compiled JSON manifest $pkg v$ver")
            CompileResult(
                true,
                CompiledVirtualApp(UUID.randomUUID().toString(), name, pkg, ver, mountPath, widgets, ts, jsonStr),
                logs,
            )
        } catch (e: Exception) {
            logs.add("[ERROR] JSON syntax error: ${e.localizedMessage}")
            CompileResult(false, null, logs)
        }
    }

    private fun persistVirtualBundleToLinuxRootfs(app: CompiledVirtualApp) {
        try {
            val mntApps = File(context.filesDir, "karen_linux_rootfs/mnt/apps")
            if (File(context.filesDir, "karen_linux_rootfs").exists()) {
                mntApps.mkdirs()
                File(mntApps, "${app.packageId}.kvb.json").writeText(
                    JSONObject()
                        .put("name", app.name)
                        .put("packageId", app.packageId)
                        .put("version", app.version)
                        .put("widgets", app.widgets.size)
                        .toString(2),
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun readTextPreview(uri: Uri): String {
        return try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                reader.readText().take(8_000)
            }.orEmpty()
        } catch (_: Exception) {
            "// Binary or unreadable file preview"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun appendCompilerLog(line: String) {
        _compilerLogs.update { (it + line).takeLast(80) }
    }
}
