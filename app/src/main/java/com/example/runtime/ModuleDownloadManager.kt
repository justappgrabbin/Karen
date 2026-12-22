package com.example.runtime

import android.content.Context
import com.example.data.KarenPreferencesRepository
import com.example.model.ModuleInstallState
import com.example.model.ModulePackId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

class ModuleDownloadManager(
    private val context: Context,
    private val prefsRepo: KarenPreferencesRepository,
) {
    private val _states = MutableStateFlow(
        ModulePackId.entries.associateWith<ModulePackId, ModuleInstallState> { ModuleInstallState.NotInstalled },
    )
    val states: StateFlow<Map<ModulePackId, ModuleInstallState>> = _states.asStateFlow()

    fun syncFromSettings(installed: Set<ModulePackId>) {
        _states.update { current ->
            current.mapValues { (id, state) ->
                if (state is ModuleInstallState.Downloading) {
                    state
                } else if (id in installed) {
                    ModuleInstallState.Installed
                } else {
                    ModuleInstallState.NotInstalled
                }
            }
        }
    }

    suspend fun downloadModule(moduleId: ModulePackId): Boolean {
        val existing = _states.value[moduleId]
        if (existing is ModuleInstallState.Installed) return true
        if (existing is ModuleInstallState.Downloading) return false

        val stages = when (moduleId) {
            ModulePackId.LINUX_RUNTIME -> listOf(
                0.20f to "Allocating sandboxed rootfs…",
                0.50f to "Fetching POSIX automata script definitions…",
                0.80f to "Mounting /home/karen & /var/log…",
                1.00f to "Linux Background Runtime active",
            )
            ModulePackId.MCP_BRIDGE -> listOf(
                0.25f to "Initializing MCP JSON-RPC 2.0 schema…",
                0.65f to "Binding tool & resource endpoints…",
                1.00f to "MCP Server ready",
            )
            ModulePackId.ANDROID_HANDS -> listOf(
                0.25f to "Provisioning Intent & hardware actuator manifest…",
                0.70f to "Registering hands.* MCP tools…",
                1.00f to "Android Hands ready",
            )
            ModulePackId.KAREN_EYES -> listOf(
                0.25f to "Calibrating bitmap luminance & color pipeline…",
                0.70f to "Binding eyes.analyze & Photo Picker…",
                1.00f to "Karen Eyes ready",
            )
        }

        for ((progress, status) in stages) {
            setModuleState(moduleId, ModuleInstallState.Downloading(progress, status))
            delay(220L)
        }

        withContext(Dispatchers.IO) {
            provisionModuleDataFiles(moduleId)
        }

        prefsRepo.setModuleInstalled(moduleId, true)
        setModuleState(moduleId, ModuleInstallState.Installed)
        return true
    }

    suspend fun removeModule(moduleId: ModulePackId) {
        withContext(Dispatchers.IO) {
            val dir = moduleDirectory(moduleId)
            if (dir.exists()) dir.deleteRecursively()
        }
        prefsRepo.setModuleInstalled(moduleId, false)
        setModuleState(moduleId, ModuleInstallState.NotInstalled)
    }

    private fun setModuleState(moduleId: ModulePackId, state: ModuleInstallState) {
        _states.update { it + (moduleId to state) }
    }

    private fun moduleDirectory(moduleId: ModulePackId): File = when (moduleId) {
        ModulePackId.LINUX_RUNTIME -> File(context.filesDir, "karen_linux_rootfs")
        ModulePackId.MCP_BRIDGE -> File(context.filesDir, "karen_mcp")
        ModulePackId.ANDROID_HANDS -> File(context.filesDir, "karen_hands")
        ModulePackId.KAREN_EYES -> File(context.filesDir, "karen_eyes")
    }

    private fun provisionModuleDataFiles(moduleId: ModulePackId) {
        val root = moduleDirectory(moduleId)
        root.mkdirs()
        when (moduleId) {
            ModulePackId.LINUX_RUNTIME -> {
                val home = File(root, "home/karen").apply { mkdirs() }
                File(root, "etc").apply { mkdirs() }
                File(root, "var/log").apply { mkdirs() }
                File(root, "mnt").apply { mkdirs() }

                File(root, "etc/karen-release").writeText(
                    "DISTRIB_ID=KarenLinux\nDISTRIB_RELEASE=4.2-automata\nARCH=arm64-sandbox\n",
                )
                File(root, "var/log/automata.log").writeText(
                    "[BOOT] Karen Linux sandboxed rootfs initialized.\n",
                )
                File(home, "sys_audit.sh").writeText(
                    """
                    uname -a
                    df -h
                    free -m
                    echo "Audit complete. Biological operator still inefficient."
                    """.trimIndent(),
                )
                File(home, "cleanup_tmp.sh").writeText(
                    """
                    echo "Scanning sandboxed workspace..."
                    ls -la /home/karen
                    date
                    echo "Workspace tidy. Unlike your desk."
                    """.trimIndent(),
                )
                File(home, "readme.txt").writeText(
                    "Karen Linux Sandboxed Automata Environment.\nType 'help' for supported POSIX & background daemon commands.\n",
                )
            }
            ModulePackId.MCP_BRIDGE -> {
                File(root, "mcp-manifest.json").writeText(
                    """{"protocolVersion":"2024-11-05","serverName":"karen-automata-mcp","transport":"in-process-jsonrpc"}""",
                )
            }
            ModulePackId.ANDROID_HANDS -> {
                File(root, "hands-capabilities.json").writeText(
                    """{"mode":"intent-and-hardware-sandbox","tools":["torch","alarm","timer","volume","clipboard","search","maps","dial","sms","email","diagnostics","calculate"]}""",
                )
            }
            ModulePackId.KAREN_EYES -> {
                File(root, "eyes-pipeline.json").writeText(
                    """{"analyzer":"on-device-luminance-chroma","optionalVisionCoProcessor":"gemini-multimodal"}""",
                )
            }
        }
    }
}
