package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MultiLlmResponse
import com.example.model.KarenNavTab
import com.example.model.LlmModelConfig
import com.example.model.LlmProviderType
import com.example.model.NeuralNetStateSummary
import com.example.model.ProactiveProjectBriefing
import com.example.model.ProjectExecutionStatus
import com.example.model.ProjectPage
import com.example.model.TaskStepStatus
import com.example.model.UniverseDomain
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
fun ProjectsHubScreen(
    projects: List<ProjectPage>,
    llmModels: List<LlmModelConfig>,
    multiLlmResults: List<MultiLlmResponse>,
    isMultiLlmRunning: Boolean,
    artifactsCount: Int,
    watchersCount: Int,
    compiledAppsCount: Int,
    neuralSummary: NeuralNetStateSummary,
    proactiveBriefingsEnabled: Boolean,
    proactiveIntervalMinutes: Int,
    latestBriefing: ProactiveProjectBriefing?,
    hasNotificationPermission: Boolean,
    onToggleProactiveBriefings: (Boolean) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onTriggerBriefingNow: () -> Unit,
    onAddProject: (String, String, UniverseDomain?, Boolean, Boolean) -> Unit,
    onStartProject: (String) -> Unit,
    onStopProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddCustomModel: (String, LlmProviderType, String, String, String) -> Unit,
    onToggleModel: (String) -> Unit,
    onRemoveModel: (String) -> Unit,
    onRunMultiLlmPrompt: (String) -> Unit,
    onJumpToTab: (KarenNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    var projectTitle by remember { mutableStateOf("") }
    var projectObjective by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf<UniverseDomain?>(null) }
    var useRag by remember { mutableStateOf(true) }
    var useMultiLlm by remember { mutableStateOf(true) }
    var expandedProjectIds by remember { mutableStateOf(setOf<String>()) }
    var showAddModelDialog by remember { mutableStateOf(false) }
    var ensemblePrompt by remember { mutableStateOf("Cross-check You-N-I-Verse decentralized peer routing and suggest next architectural milestone.") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Unified Whole-System Atlas ("somewhere the whole thing is available")
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SteelElevated,
                border = BorderStroke(1.5.dp, BioCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("youniverse_atlas_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "YOU-N-I-VERSE // UNIFIED SYSTEM ATLAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = BioCyan,
                    )
                    Text(
                        text = "Single command hub linking No-Code Projects, Neural Memory, Drive Watchers, MCP Agents, Live RAG, and Multi-LLM Models.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AtlasStatBox("Projects", "${projects.size}", PhosphorLime, Modifier.weight(1f))
                        AtlasStatBox("Vault", "$artifactsCount", BioCyan, Modifier.weight(1f))
                        AtlasStatBox("Neural Acc", "${neuralSummary.accuracyPct}%", SarcasticAmber, Modifier.weight(1f))
                        AtlasStatBox("LLMs Active", "${llmModels.count { it.isActive }}", PhosphorLime, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onJumpToTab(KarenNavTab.INGEST) },
                            border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.55f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Drop / RAG / NN ($watchersCount Watchers)", style = MaterialTheme.typography.labelSmall, color = PhosphorLime)
                        }
                        OutlinedButton(
                            onClick = { onJumpToTab(KarenNavTab.SWARM) },
                            border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Swarm & Primitives", style = MaterialTheme.typography.labelSmall, color = BioCyan)
                        }
                        OutlinedButton(
                            onClick = { onJumpToTab(KarenNavTab.LAB) },
                            border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("MCP / Linux / Emu ($compiledAppsCount)", style = MaterialTheme.typography.labelSmall, color = SarcasticAmber)
                        }
                    }
                }
            }
        }

        // 1b. Proactive Project Monitor & OS Notifications
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(
                    1.dp,
                    if (proactiveBriefingsEnabled) PhosphorLime.copy(alpha = 0.5f) else BorderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proactive_project_monitor_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROACTIVE PROJECT ALERTS",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhosphorLime,
                            )
                            Text(
                                text = if (hasNotificationPermission) {
                                    "Karen checks her projects every ${proactiveIntervalMinutes}m and notifies you on milestones, blockers & next steps."
                                } else {
                                    "Enable Android notifications so Karen can proactively alert you on her current projects."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = proactiveBriefingsEnabled,
                            onCheckedChange = onToggleProactiveBriefings,
                            modifier = Modifier.testTag("proactive_briefings_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(5, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = proactiveIntervalMinutes == mins,
                                onClick = { onIntervalChange(mins) },
                                label = { Text("${mins}m", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("proactive_interval_${mins}m"),
                            )
                        }
                        Button(
                            onClick = onTriggerBriefingNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BioCyan,
                                contentColor = OceanicVoid,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("notify_projects_now_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Brief & Notify", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (latestBriefing != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SteelElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = latestBriefing.headline,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BioCyan,
                                )
                                Text(
                                    text = latestBriefing.summaryBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. No-Code Project Page Builder
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "ADD PROJECT PAGE (NO CODING REQUIRED)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorLime,
                    )
                    OutlinedTextField(
                        value = projectTitle,
                        onValueChange = { projectTitle = it },
                        label = { Text("Project Page Title") },
                        placeholder = { Text("e.g. Decentralized Bodygraph Feed") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CrtGlass,
                            unfocusedContainerColor = CrtGlass,
                            focusedBorderColor = PhosphorLime,
                            unfocusedBorderColor = BorderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_title_input"),
                    )
                    OutlinedTextField(
                        value = projectObjective,
                        onValueChange = { projectObjective = it },
                        label = { Text("Goal / What Agents Should Build") },
                        placeholder = { Text("Describe in plain language...") },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CrtGlass,
                            unfocusedContainerColor = CrtGlass,
                            focusedBorderColor = PhosphorLime,
                            unfocusedBorderColor = BorderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_objective_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedDomain == null,
                            onClick = { selectedDomain = null },
                            label = { Text("Auto Domain") },
                            modifier = Modifier.height(48.dp),
                        )
                        UniverseDomain.entries.forEach { dom ->
                            FilterChip(
                                selected = selectedDomain == dom,
                                onClick = { selectedDomain = dom },
                                label = { Text(dom.title) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = useRag,
                            onClick = { useRag = !useRag },
                            label = { Text("Use Live RAG") },
                            modifier = Modifier.height(48.dp),
                        )
                        FilterChip(
                            selected = useMultiLlm,
                            onClick = { useMultiLlm = !useMultiLlm },
                            label = { Text("Allow Multi-LLM") },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                    Button(
                        onClick = {
                            if (projectTitle.isNotBlank() || projectObjective.isNotBlank()) {
                                onAddProject(
                                    projectTitle.ifBlank { projectObjective.take(32) },
                                    projectObjective.ifBlank { projectTitle },
                                    selectedDomain,
                                    useRag,
                                    useMultiLlm,
                                )
                                projectTitle = ""
                                projectObjective = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("add_project_page_button"),
                    ) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Create Project Page", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // 3. Project Pages List & Live Execution Progress
        item {
            Text(
                text = "PROJECT PAGES & EXECUTION ENGINE (${projects.size})",
                style = MaterialTheme.typography.labelMedium,
                color = BioCyan,
            )
        }

        items(projects, key = { it.id }) { proj ->
            val isRunning = proj.status == ProjectExecutionStatus.RUNNING
            val isExpanded = proj.id in expandedProjectIds || isRunning
            val statusColor = when (proj.status) {
                ProjectExecutionStatus.RUNNING -> BioCyan
                ProjectExecutionStatus.COMPLETED -> PhosphorLime
                ProjectExecutionStatus.PAUSED -> SarcasticAmber
                ProjectExecutionStatus.FAILED -> CriticalCoral
                ProjectExecutionStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                onClick = {
                    expandedProjectIds = if (proj.id in expandedProjectIds) {
                        expandedProjectIds - proj.id
                    } else {
                        expandedProjectIds + proj.id
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("project_card_${proj.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "${proj.domain.title} • ${proj.status.name} (${(proj.progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                            )
                        }
                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Text(
                        text = proj.objective,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    LinearProgressIndicator(
                        progress = { proj.progress.coerceIn(0f, 1f) },
                        color = statusColor,
                        trackColor = CrtGlass,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isRunning) {
                            OutlinedButton(
                                onClick = { onStopProject(proj.id) },
                                border = BorderStroke(1.dp, CriticalCoral),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("stop_project_button"),
                            ) {
                                Icon(Icons.Outlined.Stop, null, Modifier.size(18.dp), tint = CriticalCoral)
                                Spacer(Modifier.size(6.dp))
                                Text("Stop Project", color = CriticalCoral)
                            }
                        } else {
                            Button(
                                onClick = { onStartProject(proj.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("start_project_button"),
                            ) {
                                Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (proj.progress > 0f) "Run Again" else "Start Project")
                            }
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            proj.steps.forEach { step ->
                                val stepColor = when (step.status) {
                                    TaskStepStatus.SUCCEEDED -> PhosphorLime
                                    TaskStepStatus.RUNNING -> BioCyan
                                    TaskStepStatus.FAILED -> CriticalCoral
                                    TaskStepStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CrtGlass,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(step.title, style = MaterialTheme.typography.labelSmall, color = stepColor)
                                            Text(step.status.name, style = MaterialTheme.typography.labelSmall, color = stepColor)
                                        }
                                        if (step.outputSummary.isNotBlank()) {
                                            Text(
                                                text = step.outputSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            if (proj.generatedDeliverables.isNotEmpty()) {
                                Text(
                                    text = "Deliverables: ${proj.generatedDeliverables.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhosphorLime,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Multi-LLM Collaboration & Custom Model Registry ("Jim" + Add Custom Model)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("multi_llm_hub_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MULTI-LLM ENSEMBLE (JIM / GEMINI + CUSTOM)",
                                style = MaterialTheme.typography.labelMedium,
                                color = SarcasticAmber,
                            )
                            Text(
                                text = "Say 'Ask Jim...' by voice or toggle multiple models to collaborate simultaneously.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { showAddModelDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SarcasticAmber, contentColor = OceanicVoid),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_custom_llm_button"),
                        ) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Add LLM", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    llmModels.forEach { cfg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrtGlass,
                            border = BorderStroke(1.dp, if (cfg.isActive) BioCyan.copy(alpha = 0.55f) else BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cfg.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "${cfg.modelId} • ${cfg.providerType.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BioCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (cfg.id != "gemini_primary") {
                                    IconButton(onClick = { onRemoveModel(cfg.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete model", tint = CriticalCoral)
                                    }
                                }
                                Switch(
                                    checked = cfg.isActive,
                                    onCheckedChange = { onToggleModel(cfg.id) },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = ensemblePrompt,
                        onValueChange = { ensemblePrompt = it },
                        label = { Text("Collaborate Across Active LLMs") },
                        minLines = 2,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CrtGlass,
                            unfocusedContainerColor = CrtGlass,
                            focusedBorderColor = SarcasticAmber,
                            unfocusedBorderColor = BorderSubtle,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = { onRunMultiLlmPrompt(ensemblePrompt) },
                        enabled = !isMultiLlmRunning && ensemblePrompt.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_multi_llm_button"),
                    ) {
                        Icon(Icons.Outlined.Psychology, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isMultiLlmRunning) "Collaborating…" else "Run Multi-LLM Collaboration")
                    }

                    multiLlmResults.forEach { res ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrtGlass,
                            border = BorderStroke(1.dp, if (res.succeeded) PhosphorLime.copy(alpha = 0.45f) else CriticalCoral.copy(alpha = 0.5f)),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${res.modelName} (${res.modelId})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (res.succeeded) PhosphorLime else CriticalCoral,
                                )
                                Text(
                                    text = res.outputText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddModelDialog) {
        AddCustomLlmDialog(
            onDismiss = { showAddModelDialog = false },
            onAdd = { name, type, modelId, endpoint, apiKey ->
                onAddCustomModel(name, type, modelId, endpoint, apiKey)
                showAddModelDialog = false
            },
        )
    }
}

@Composable
private fun AtlasStatBox(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CrtGlass,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun AddCustomLlmDialog(
    onDismiss: () -> Unit,
    onAdd: (String, LlmProviderType, String, String, String) -> Unit,
) {
    var displayName by remember { mutableStateOf("") }
    var providerType by remember { mutableStateOf(LlmProviderType.OPENAI_COMPATIBLE) }
    var modelId by remember { mutableStateOf("") }
    var endpointUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SteelChassis,
        title = {
            Text("Add Custom LLM Model", style = MaterialTheme.typography.titleMedium, color = PhosphorLime)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Select Provider Type", style = MaterialTheme.typography.labelSmall, color = BioCyan)
                LlmProviderType.entries.forEach { pt ->
                    FilterChip(
                        selected = providerType == pt,
                        onClick = { providerType = pt },
                        label = { Text(pt.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    )
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    placeholder = { Text("e.g. Local Llama / Jim Pro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model ID") },
                    placeholder = { Text(if (providerType == LlmProviderType.FIREBASE_GEMINI) "gemini-2.5-pro" else "llama-3.1-70b") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (providerType != LlmProviderType.FIREBASE_GEMINI) {
                    OutlinedTextField(
                        value = endpointUrl,
                        onValueChange = { endpointUrl = it },
                        label = { Text("HTTPS Endpoint URL") },
                        placeholder = { Text("https://api.example.com/v1/chat/completions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key (Stored Locally)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (modelId.isNotBlank()) {
                        onAdd(displayName.ifBlank { modelId }, providerType, modelId, endpointUrl, apiKey)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
            ) {
                Text("Add Model")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = BioCyan)
            }
        },
    )
}
