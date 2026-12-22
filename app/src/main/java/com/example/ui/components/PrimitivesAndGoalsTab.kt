package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AutomatonServiceProfile
import com.example.model.CrossScalePattern
import com.example.model.OptimizationLevel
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
fun PrimitivesAndGoalsTab(
    crossScalePatterns: List<CrossScalePattern>,
    goals: List<SystemGoalNode>,
    automataProfiles: List<AutomatonServiceProfile>,
    onSolveWithPrimitives: () -> Unit,
    onOptimizeAutomata: () -> Unit,
    onAddGoal: (String, UniverseDomain?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var goalInput by remember { mutableStateOf("") }
    var goalDomain by remember { mutableStateOf<UniverseDomain?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSolveWithPrimitives,
                    colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("solve_primitives_button"),
                ) {
                    Icon(Icons.Outlined.Psychology, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Solve via Primitives", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onOptimizeAutomata,
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("optimize_automata_button"),
                ) {
                    Icon(Icons.Outlined.Speed, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Optimize Automata", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Text(
                text = "CROSS-SCALE UNIVERSAL PRIMITIVES (MICRO -> META)",
                style = MaterialTheme.typography.labelMedium,
                color = BioCyan,
            )
        }

        items(crossScalePatterns, key = { it.id }) { pattern ->
            val tint = if (pattern.isResolved) PhosphorLime else SarcasticAmber
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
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
                        Text(pattern.primitive.title, style = MaterialTheme.typography.titleSmall, color = tint)
                        Text(
                            text = "Resonance ${pattern.resonanceScore}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                        )
                    }
                    Text(
                        text = "Scales: ${pattern.detectedScales.joinToString(" -> ") { it.name }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BioCyan,
                    )
                    Text(
                        text = pattern.diagnosis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!pattern.isResolved) {
                        Text(
                            text = "Resolution: ${pattern.selfHealingAction}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SarcasticAmber,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "GOAL ORGANIZER & INTENT GRAPH (${goals.size})",
                style = MaterialTheme.typography.labelMedium,
                color = PhosphorLime,
            )
            Spacer(Modifier.size(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        label = { Text("Add Engineering Goal (auto-mapped to Primitive & Domain)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CrtGlass,
                            unfocusedContainerColor = CrtGlass,
                            focusedBorderColor = PhosphorLime,
                            unfocusedBorderColor = BorderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_title_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = goalDomain == null,
                            onClick = { goalDomain = null },
                            label = { Text("Auto-Infer Domain") },
                            modifier = Modifier.height(48.dp),
                        )
                        UniverseDomain.entries.forEach { d ->
                            FilterChip(
                                selected = goalDomain == d,
                                onClick = { goalDomain = d },
                                label = { Text(d.title) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (goalInput.isNotBlank()) {
                                onAddGoal(goalInput, goalDomain)
                                goalInput = ""
                            }
                        },
                        enabled = goalInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_goal_button"),
                    ) {
                        Icon(Icons.Outlined.Flag, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Organize Goal into Ontology", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        items(goals, key = { it.id }) { goal ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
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
                            text = "P${goal.priority} • ${goal.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${goal.readinessPct}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = PhosphorLime,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (goal.readinessPct / 100f).coerceIn(0f, 1f) },
                        color = PhosphorLime,
                        trackColor = SteelElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp),
                    )
                    Text(
                        text = "${goal.domain.title} • Primitive: ${goal.primaryPrimitive.title} • ${goal.status.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BioCyan,
                    )
                    if (goal.missingPieceHints.isNotEmpty()) {
                        Text(
                            text = "Missing pieces to build: ${goal.missingPieceHints.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SarcasticAmber,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "INDIVIDUAL AUTOMATA SERVICE QUALITY (${automataProfiles.size})",
                style = MaterialTheme.typography.labelMedium,
                color = SarcasticAmber,
            )
        }

        items(automataProfiles, key = { it.id }) { profile ->
            val tint = when (profile.level) {
                OptimizationLevel.OPTIMAL -> PhosphorLime
                OptimizationLevel.TUNING -> BioCyan
                OptimizationLevel.NEEDS_ATTENTION -> CriticalCoral
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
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
                            Icon(Icons.Outlined.AutoAwesome, null, tint = tint, modifier = Modifier.size(16.dp))
                            Text(profile.name, style = MaterialTheme.typography.titleSmall, color = tint)
                        }
                        Text(
                            text = "${profile.qualityScore}% • ${profile.level.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                        )
                    }
                    Text(
                        text = profile.domainFocus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Accuracy: ${profile.accuracyPct}% • Latency: ${profile.avgLatencyMs}ms • Processed: ${profile.itemsProcessed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    profile.bottleneckNote?.let { note ->
                        Text(
                            text = "Optimization Target: $note",
                            style = MaterialTheme.typography.labelSmall,
                            color = SarcasticAmber,
                        )
                    }
                }
            }
        }
    }
}
