package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundJob
import com.example.model.BackgroundJobStatus
import com.example.model.McpCallLog
import com.example.model.McpToolDefinition
import com.example.model.ModuleInstallState
import com.example.model.ModulePackId
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CriticalCoral
import com.example.ui.theme.CrtGlass
import com.example.ui.theme.OceanicVoid
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated

@Composable
fun LinuxMcpScreen(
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
    modifier: Modifier = Modifier,
) {
    var shellInput by remember { mutableStateOf("") }
    var section by remember { mutableStateOf(0) } // 0 = Linux & Jobs, 1 = MCP Bridge

    val linuxState = moduleStates[ModulePackId.LINUX_RUNTIME] ?: ModuleInstallState.NotInstalled
    val mcpState = moduleStates[ModulePackId.MCP_BRIDGE] ?: ModuleInstallState.NotInstalled

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Section Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = section == 0,
                onClick = { section = 0 },
                label = { Text("Linux & Daemon (${backgroundJobs.size})") },
                leadingIcon = { Icon(Icons.Outlined.Terminal, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PhosphorLime.copy(alpha = 0.2f),
                    selectedLabelColor = PhosphorLime,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("tab_linux_sub"),
            )
            FilterChip(
                selected = section == 1,
                onClick = { section = 1 },
                label = { Text("MCP Server (${mcpTools.size})") },
                leadingIcon = { Icon(Icons.Outlined.Dns, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BioCyan.copy(alpha = 0.2f),
                    selectedLabelColor = BioCyan,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("tab_mcp_sub"),
            )
        }

        if (section == 0) {
            ModuleInstallBanner(
                title = ModulePackId.LINUX_RUNTIME.title,
                state = linuxState,
                onDownload = { onDownloadModule(ModulePackId.LINUX_RUNTIME) },
            )

            // Sandboxed Linux Shell Console
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CrtGlass,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(shellHistory) { line ->
                        val color = when {
                            line.startsWith("karen@sandbox") -> BioCyan
                            line.contains("ERROR") || line.contains("not found") -> CriticalCoral
                            else -> PhosphorLime
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = color,
                        )
                    }
                }
            }

            // Quick Linux & Background Commands
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val quickCmds = listOf(
                    "ls -la" to "ls -la",
                    "uname -a" to "uname -a",
                    "df -h" to "df -h",
                    "sys_audit.sh" to "sh /home/karen/sys_audit.sh",
                )
                quickCmds.forEach { (label, cmd) ->
                    OutlinedButton(
                        onClick = { onRunShellCommand(cmd) },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = BioCyan)
                    }
                }
                Button(
                    onClick = { onQueueBackgroundJob("Sys Audit Daemon", "sh /home/karen/sys_audit.sh") },
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("queue_bg_job_button"),
                ) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Queue BG Task", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Background Job Queue Summary (if any)
            if (backgroundJobs.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(backgroundJobs, key = { it.id }) { job ->
                        BackgroundJobCard(job)
                    }
                }
            }

            // Shell Prompt Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = shellInput,
                    onValueChange = { shellInput = it },
                    placeholder = { Text("karen@sandbox:$cwd$ …", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (shellInput.isNotBlank()) {
                                onRunShellCommand(shellInput)
                                shellInput = ""
                            }
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SteelChassis,
                        unfocusedContainerColor = SteelChassis,
                        focusedBorderColor = PhosphorLime,
                        unfocusedBorderColor = BorderSubtle,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("linux_shell_input"),
                )
                Button(
                    onClick = {
                        if (shellInput.isNotBlank()) {
                            onRunShellCommand(shellInput)
                            shellInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("linux_shell_send"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run shell command")
                }
            }
        } else {
            ModuleInstallBanner(
                title = ModulePackId.MCP_BRIDGE.title,
                state = mcpState,
                onDownload = { onDownloadModule(ModulePackId.MCP_BRIDGE) },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onSendRawMcp("""{"jsonrpc":"2.0","id":"1","method":"initialize"}""")
                    },
                    border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("MCP Initialize", style = MaterialTheme.typography.labelMedium, color = BioCyan)
                }
                OutlinedButton(
                    onClick = {
                        onSendRawMcp("""{"jsonrpc":"2.0","id":"2","method":"tools/list"}""")
                    },
                    border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("tools/list", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(mcpTools, key = { it.name }) { tool ->
                    val reqInstalled = moduleStates[tool.requiredModule] is ModuleInstallState.Installed
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SteelChassis,
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = tool.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PhosphorLime,
                                )
                                Text(
                                    text = tool.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (reqInstalled) "Module ready: ${tool.requiredModule.title}" else "Auto-downloads on call: ${tool.requiredModule.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (reqInstalled) BioCyan else SarcasticAmber,
                                )
                            }
                            Button(
                                onClick = { onInvokeMcpTool(tool.name, tool.sampleArgsJson) },
                                colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Call", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (mcpCallLogs.isNotEmpty()) {
                    item {
                        Text(
                            text = "MCP JSON-RPC 2.0 TRAFFIC LOG",
                            style = MaterialTheme.typography.labelMedium,
                            color = BioCyan,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(mcpCallLogs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrtGlass,
                            border = BorderStroke(
                                1.dp,
                                if (log.succeeded) PhosphorLime.copy(alpha = 0.4f) else CriticalCoral.copy(alpha = 0.5f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${log.timestamp} • ${if (log.succeeded) "RPC OK" else "RPC ERROR"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (log.succeeded) PhosphorLime else CriticalCoral,
                                )
                                Text(
                                    text = log.responseJson,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleInstallBanner(
    title: String,
    state: ModuleInstallState,
    onDownload: () -> Unit,
) {
    when (state) {
        is ModuleInstallState.Installed -> Unit
        is ModuleInstallState.Downloading -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SteelElevated,
                border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "$title: ${state.statusText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BioCyan,
                    )
                    LinearProgressIndicator(
                        progress = { state.progress },
                        color = PhosphorLime,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        is ModuleInstallState.NotInstalled -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SarcasticAmber.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$title not yet downloaded (auto-downloads when requested).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SarcasticAmber,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = SarcasticAmber, contentColor = OceanicVoid),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Outlined.CloudDownload, null, Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Download", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundJobCard(job: BackgroundJob) {
    val tint = when (job.status) {
        BackgroundJobStatus.QUEUED -> MaterialTheme.colorScheme.onSurfaceVariant
        BackgroundJobStatus.RUNNING -> SarcasticAmber
        BackgroundJobStatus.COMPLETED -> PhosphorLime
        BackgroundJobStatus.FAILED -> CriticalCoral
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SteelChassis,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${job.name} [${job.status.name}]",
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                )
                Text(
                    text = job.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = job.outputLines.takeLast(2).joinToString(" | "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
