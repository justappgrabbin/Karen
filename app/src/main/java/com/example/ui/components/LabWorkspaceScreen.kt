package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundJob
import com.example.model.ChatScriptFactTriple
import com.example.model.ChatScriptRepoEntry
import com.example.model.ChatScriptScriptFile
import com.example.model.ChatScriptTraceEntry
import com.example.model.CompiledVirtualApp
import com.example.model.McpCallLog
import com.example.model.McpToolDefinition
import com.example.model.ModuleInstallState
import com.example.model.ModulePackId
import com.example.model.MountedProjectSource
import com.example.ui.theme.BioCyan
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber

@Composable
fun LabWorkspaceScreen(
    shellHistory: List<String>,
    cwd: String,
    backgroundJobs: List<BackgroundJob>,
    mcpTools: List<McpToolDefinition>,
    mcpCallLogs: List<McpCallLog>,
    moduleStates: Map<ModulePackId, ModuleInstallState>,
    onDownloadModule: (ModulePackId) -> Unit,
    onRunShellCommand: (String) -> Unit,
    onQueueBackgroundJob: (String, String) -> Unit,
    onInvokeMcpTool: (String, String) -> Unit,
    onSendRawMcp: (String) -> Unit,
    mountedSources: List<MountedProjectSource>,
    compiledApps: List<CompiledVirtualApp>,
    compilerLogs: List<String>,
    activeEmulatorApp: CompiledVirtualApp?,
    emulatorLogs: List<String>,
    onMountSafTree: (Uri) -> Unit,
    onMountSafFile: (Uri) -> Unit,
    onCompileAndMount: (String, String, String) -> Unit,
    onBootApp: (CompiledVirtualApp) -> Unit,
    onExecuteEmulatorCommand: (String) -> Unit,
    onReadHostMetric: (String) -> String,
    chatScriptFiles: List<ChatScriptScriptFile>,
    chatScriptFacts: List<ChatScriptFactTriple>,
    chatScriptTraces: List<ChatScriptTraceEntry>,
    chatScriptVariables: Map<String, String>,
    chatScriptRepoEntries: List<ChatScriptRepoEntry>,
    chatScriptRepoPath: String,
    isFetchingChatScriptRepo: Boolean,
    onEvaluateChatScript: (String) -> Unit,
    onSaveChatScript: (String, String) -> Unit,
    onDeleteChatScript: (String) -> Unit,
    onResetChatScript: () -> Unit,
    onBrowseChatScriptRepo: (String) -> Unit,
    onImportChatScriptRepoFile: (ChatScriptRepoEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Linux & MCP, 1 = Studio & Emulator, 2 = ChatScript

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = mode == 0,
                onClick = { mode = 0 },
                label = { Text("Linux & MCP") },
                leadingIcon = { Icon(Icons.Outlined.Terminal, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PhosphorLime.copy(alpha = 0.2f),
                    selectedLabelColor = PhosphorLime,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("lab_mode_linux_mcp"),
            )
            FilterChip(
                selected = mode == 1,
                onClick = { mode = 1 },
                label = { Text("Studio & Emu") },
                leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BioCyan.copy(alpha = 0.2f),
                    selectedLabelColor = BioCyan,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("lab_mode_studio_emu"),
            )
            FilterChip(
                selected = mode == 2,
                onClick = { mode = 2 },
                label = { Text("ChatScript (${chatScriptFiles.size})") },
                leadingIcon = { Icon(Icons.Outlined.Forum, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SarcasticAmber.copy(alpha = 0.2f),
                    selectedLabelColor = SarcasticAmber,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("lab_mode_chatscript"),
            )
        }

        when (mode) {
            0 -> LinuxMcpScreen(
                shellHistory = shellHistory,
                cwd = cwd,
                backgroundJobs = backgroundJobs,
                mcpTools = mcpTools,
                mcpCallLogs = mcpCallLogs,
                moduleStates = moduleStates,
                onDownloadModule = onDownloadModule,
                onRunShellCommand = onRunShellCommand,
                onQueueBackgroundJob = onQueueBackgroundJob,
                onInvokeMcpTool = onInvokeMcpTool,
                onSendRawMcp = onSendRawMcp,
                modifier = Modifier.weight(1f),
            )
            1 -> StudioEmulatorScreen(
                mountedSources = mountedSources,
                compiledApps = compiledApps,
                compilerLogs = compilerLogs,
                activeEmulatorApp = activeEmulatorApp,
                emulatorLogs = emulatorLogs,
                onMountSafTree = onMountSafTree,
                onMountSafFile = onMountSafFile,
                onCompileAndMount = onCompileAndMount,
                onBootApp = onBootApp,
                onExecuteEmulatorCommand = onExecuteEmulatorCommand,
                onReadHostMetric = onReadHostMetric,
                modifier = Modifier.weight(1f),
            )
            else -> ChatScriptWorkbenchScreen(
                scripts = chatScriptFiles,
                facts = chatScriptFacts,
                traces = chatScriptTraces,
                variables = chatScriptVariables,
                repoEntries = chatScriptRepoEntries,
                repoPath = chatScriptRepoPath,
                isFetchingRepo = isFetchingChatScriptRepo,
                onEvaluateInput = onEvaluateChatScript,
                onSaveScript = onSaveChatScript,
                onDeleteScript = onDeleteChatScript,
                onResetSession = onResetChatScript,
                onBrowseRepo = onBrowseChatScriptRepo,
                onImportRepoFile = onImportChatScriptRepoFile,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

