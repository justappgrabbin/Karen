package com.example.ui.components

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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AutomatonServiceProfile
import com.example.model.ConstituentAgentState
import com.example.model.ConstituentStatus
import com.example.model.CrossScalePattern
import com.example.model.DepartmentMilestone
import com.example.model.DepartmentTask
import com.example.model.DepartmentTaskStatus
import com.example.model.DiscrepancyFlag
import com.example.model.DiscrepancySeverity
import com.example.model.OntologicalArtifact
import com.example.model.SwarmCollaborationEvent
import com.example.model.SystemGoalNode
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
fun SwarmDashboardScreen(
    constituents: List<ConstituentAgentState>,
    collaborationEvents: List<SwarmCollaborationEvent>,
    artifacts: List<OntologicalArtifact>,
    departmentTasks: List<DepartmentTask>,
    milestones: List<DepartmentMilestone>,
    crossScalePatterns: List<CrossScalePattern>,
    goals: List<SystemGoalNode>,
    automataProfiles: List<AutomatonServiceProfile>,
    onRunSwarmAudit: () -> Unit,
    onRepairArtifact: (String) -> Unit,
    onAssembleUniverse: () -> Unit,
    onSolveWithPrimitives: () -> Unit,
    onOptimizeAutomata: () -> Unit,
    onAddGoal: (String, UniverseDomain?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var subSection by remember { mutableIntStateOf(0) } // 0 = Collab, 1 = Primitives & Goals, 2 = Departments, 3 = You-N-I-Verse
    var inspectingArtifact by remember { mutableStateOf<OntologicalArtifact?>(null) }

    val allActiveFlags = remember(artifacts) {
        artifacts.flatMap { it.flags }.filter { !it.resolved }
    }
    val criticalFlags = remember(allActiveFlags) {
        allActiveFlags.filter { it.severity == DiscrepancySeverity.CRITICAL }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Section Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = subSection == 0,
                onClick = { subSection = 0 },
                label = { Text("Collab Swarm (${allActiveFlags.size} flags)") },
                leadingIcon = { Icon(Icons.Outlined.Hub, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PhosphorLime.copy(alpha = 0.2f),
                    selectedLabelColor = PhosphorLime,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("swarm_sub_collab"),
            )
            FilterChip(
                selected = subSection == 1,
                onClick = { subSection = 1 },
                label = { Text("Primitives & Goals (${goals.size})") },
                leadingIcon = { Icon(Icons.Outlined.Psychology, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BioCyan.copy(alpha = 0.2f),
                    selectedLabelColor = BioCyan,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("swarm_sub_primitives"),
            )
            FilterChip(
                selected = subSection == 2,
                onClick = { subSection = 2 },
                label = { Text("Departments (${milestones.size})") },
                leadingIcon = { Icon(Icons.Outlined.AccountTree, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BioCyan.copy(alpha = 0.2f),
                    selectedLabelColor = BioCyan,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("swarm_sub_departments"),
            )
            FilterChip(
                selected = subSection == 3,
                onClick = { subSection = 3 },
                label = { Text("You-N-I-Verse (${artifacts.size})") },
                leadingIcon = { Icon(Icons.Outlined.Layers, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SarcasticAmber.copy(alpha = 0.2f),
                    selectedLabelColor = SarcasticAmber,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("swarm_sub_youniverse"),
            )
        }

        when (subSection) {
            0 -> CollabSwarmTab(
                constituents = constituents,
                collaborationEvents = collaborationEvents,
                activeFlags = allActiveFlags,
                criticalCount = criticalFlags.size,
                artifactsCount = artifacts.size,
                onRunSwarmAudit = onRunSwarmAudit,
                onRepairArtifact = onRepairArtifact,
                onAssembleUniverse = onAssembleUniverse,
                modifier = Modifier.weight(1f),
            )
            1 -> PrimitivesAndGoalsTab(
                crossScalePatterns = crossScalePatterns,
                goals = goals,
                automataProfiles = automataProfiles,
                onSolveWithPrimitives = onSolveWithPrimitives,
                onOptimizeAutomata = onOptimizeAutomata,
                onAddGoal = onAddGoal,
                modifier = Modifier.weight(1f),
            )
            2 -> DepartmentsTab(
                departmentTasks = departmentTasks,
                milestones = milestones,
                onRepairArtifact = onRepairArtifact,
                modifier = Modifier.weight(1f),
            )
            else -> YouNiverseDomainsTab(
                artifacts = artifacts,
                onInspectArtifact = { inspectingArtifact = it },
                onRepairArtifact = onRepairArtifact,
                modifier = Modifier.weight(1f),
            )
        }
    }

    inspectingArtifact?.let { artifact ->
        ArtifactInspectorDialog(
            artifact = artifact,
            onDismiss = { inspectingArtifact = null },
            onRepair = {
                onRepairArtifact(artifact.id)
                inspectingArtifact = null
            },
        )
    }
}

@Composable
private fun CollabSwarmTab(
    constituents: List<ConstituentAgentState>,
    collaborationEvents: List<SwarmCollaborationEvent>,
    activeFlags: List<DiscrepancyFlag>,
    criticalCount: Int,
    artifactsCount: Int,
    onRunSwarmAudit: () -> Unit,
    onRepairArtifact: (String) -> Unit,
    onAssembleUniverse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRunSwarmAudit,
                    colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("run_swarm_audit_button"),
                ) {
                    Icon(Icons.Outlined.Security, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Cross-Check ($artifactsCount)", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onAssembleUniverse,
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("swarm_assemble_button"),
                ) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Repair & Assemble", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Text(
                text = "CONSTITUENT AGENTS (ZERO-LLM VERIFICATION SWARM)",
                style = MaterialTheme.typography.labelMedium,
                color = BioCyan,
            )
        }

        items(constituents, key = { it.role.name }) { agent ->
            val tint = when (agent.status) {
                ConstituentStatus.FLAGGED_DISCREPANCY -> CriticalCoral
                ConstituentStatus.CROSS_CHECKING, ConstituentStatus.REPAIRING -> PhosphorLime
                else -> BioCyan
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("constituent_card_${agent.role.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = agent.role.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = tint,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tint.copy(alpha = 0.15f),
                        ) {
                            Text(
                                text = agent.status.name.replace('_', ' '),
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = agent.role.specialty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${agent.currentTask} • Checked: ${agent.artifactsChecked} • Flags: ${agent.flagsRaised}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (activeFlags.isNotEmpty()) {
            item {
                Text(
                    text = "DISCREPANCY FLAGS ($criticalCount CRITICAL / ${activeFlags.size} TOTAL)",
                    style = MaterialTheme.typography.labelMedium,
                    color = CriticalCoral,
                )
            }
            items(activeFlags, key = { it.id }) { flag ->
                val sevColor = when (flag.severity) {
                    DiscrepancySeverity.CRITICAL -> CriticalCoral
                    DiscrepancySeverity.WARNING -> SarcasticAmber
                    DiscrepancySeverity.INFO -> BioCyan
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = sevColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, sevColor.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${flag.severity.name} • ${flag.raisedBy.title.substringAfter("• ").trim()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = sevColor,
                            )
                            flag.lineNumber?.let { ln ->
                                Text(
                                    text = "Line $ln",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = flag.ontologicalAddress,
                            style = MaterialTheme.typography.labelSmall,
                            color = BioCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = flag.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Fix: ${flag.suggestedFix}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(
                                onClick = { onRepairArtifact(flag.artifactId) },
                                border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("repair_flag_${flag.artifactId.take(8)}"),
                            ) {
                                Icon(Icons.Outlined.AutoFixHigh, null, Modifier.size(16.dp), tint = PhosphorLime)
                                Spacer(Modifier.size(6.dp))
                                Text("Auto-Repair Artifact", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "REAL-TIME COLLABORATION STREAM",
                style = MaterialTheme.typography.labelMedium,
                color = PhosphorLime,
            )
        }
        items(collaborationEvents.take(15), key = { it.id }) { ev ->
            val tint = if (ev.isDiscrepancyAlert) CriticalCoral else BioCyan
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CrtGlass,
                border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val arrow = ev.toConstituent?.let { " -> ${it.title.substringAfter("• ").trim()}" }.orEmpty()
                    Text(
                        text = "${ev.timestamp} • ${ev.fromConstituent.title.substringAfter("• ").trim()}$arrow",
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                    )
                    Text(
                        text = ev.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun DepartmentsTab(
    departmentTasks: List<DepartmentTask>,
    milestones: List<DepartmentMilestone>,
    onRepairArtifact: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val escalatedOrBlocked = remember(departmentTasks) {
        departmentTasks.filter {
            it.status == DepartmentTaskStatus.ESCALATED || it.status == DepartmentTaskStatus.BLOCKED
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (escalatedOrBlocked.isNotEmpty()) {
            item {
                Text(
                    text = "AUTO-ESCALATED & BLOCKED QUEUE (${escalatedOrBlocked.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CriticalCoral,
                )
            }
            items(escalatedOrBlocked, key = { it.id }) { task ->
                val isEsc = task.status == DepartmentTaskStatus.ESCALATED
                val tint = if (isEsc) CriticalCoral else SarcasticAmber
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tint.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.ReportProblem, null, tint = tint, modifier = Modifier.size(18.dp))
                                Text(task.title, style = MaterialTheme.typography.titleSmall, color = tint)
                            }
                            Text(task.status.name, style = MaterialTheme.typography.labelSmall, color = tint)
                        }
                        Text(
                            text = "${task.department.title} • Stage: ${task.workflowStage} • Assignee: ${task.assignedConstituent.title.substringAfter("• ").trim()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        task.escalationReason?.let { reason ->
                            Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        task.artifactId?.let { artId ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                OutlinedButton(
                                    onClick = { onRepairArtifact(artId) },
                                    border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Repair & Re-Verify", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "DEPARTMENT WORKFLOWS & MILESTONES",
                style = MaterialTheme.typography.labelMedium,
                color = BioCyan,
            )
        }

        items(milestones, key = { it.id }) { ms ->
            val deptTasks = departmentTasks.filter { it.department == ms.department }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.testTag("department_card_${ms.department.slug}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = ms.department.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PhosphorLime,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${ms.completedCount}/${ms.targetCount} Verified",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ms.escalatedCount > 0) SarcasticAmber else BioCyan,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { ms.progress },
                        color = if (ms.escalatedCount > 0) SarcasticAmber else PhosphorLime,
                        trackColor = SteelElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )

                    Text(
                        text = "Workflow: ${ms.department.workflowStages.joinToString(" -> ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    deptTasks.forEach { t ->
                        val tColor = when (t.status) {
                            DepartmentTaskStatus.VERIFIED -> PhosphorLime
                            DepartmentTaskStatus.ESCALATED -> CriticalCoral
                            DepartmentTaskStatus.BLOCKED -> SarcasticAmber
                            else -> BioCyan
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SteelElevated,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(t.ontologicalAddress, style = MaterialTheme.typography.labelSmall, color = BioCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(t.status.name, style = MaterialTheme.typography.labelSmall, color = tColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouNiverseDomainsTab(
    artifacts: List<OntologicalArtifact>,
    onInspectArtifact: (OntologicalArtifact) -> Unit,
    onRepairArtifact: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        UniverseDomain.entries.forEach { domain ->
            val domainArtifacts = artifacts.filter { it.domain == domain }
            val domainColor = when (domain) {
                UniverseDomain.HUMAN_DESIGN -> SarcasticAmber
                UniverseDomain.SWARM_AUTOMATA -> BioCyan
                UniverseDomain.YOUNIVERSE_CORE -> PhosphorLime
            }

            item(key = "domain_header_${domain.slug}") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SteelChassis,
                    border = BorderStroke(1.dp, domainColor.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("domain_section_${domain.slug}"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = domain.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = domainColor,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = domainColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "${domainArtifacts.size} artifact(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = domainColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = domain.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (domainArtifacts.isEmpty()) {
                            Text(
                                text = "No artifacts indexed yet in this domain. Use the Ingest tab to route pieces here.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            domainArtifacts.forEach { art ->
                                val clean = art.flags.isEmpty()
                                Surface(
                                    onClick = { onInspectArtifact(art) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrtGlass,
                                    border = BorderStroke(
                                        1.dp,
                                        if (clean) PhosphorLime.copy(alpha = 0.4f) else CriticalCoral.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(art.fileName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text(art.ontologicalAddress, style = MaterialTheme.typography.labelSmall, color = BioCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "Integrity ${art.integrityScore}% • ${art.lineCount} lines • ${art.flags.size} flag(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (clean) PhosphorLime else CriticalCoral,
                                            )
                                        }
                                        if (clean) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Verified", tint = PhosphorLime)
                                        } else {
                                            OutlinedButton(
                                                onClick = { onRepairArtifact(art.id) },
                                                border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.5f)),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("Fix", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArtifactInspectorDialog(
    artifact: OntologicalArtifact,
    onDismiss: () -> Unit,
    onRepair: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SteelChassis,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(artifact.fileName, style = MaterialTheme.typography.titleMedium, color = PhosphorLime)
                Text(artifact.ontologicalAddress, style = MaterialTheme.typography.labelSmall, color = BioCyan)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Vault Path: youniverse_vault/${artifact.vaultRelativePath}\nSHA: ${artifact.sha256Short} • Integrity: ${artifact.integrityScore}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrtGlass,
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Text(
                        text = artifact.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            if (artifact.flags.isNotEmpty()) {
                Button(
                    onClick = onRepair,
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                ) {
                    Text("Auto-Repair")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = BioCyan)
            }
        },
    )
}
