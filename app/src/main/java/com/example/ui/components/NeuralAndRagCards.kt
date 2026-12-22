package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.NeuralNetStateSummary
import com.example.model.NeuralRecallMatch
import com.example.model.RagResultItem
import com.example.model.RagSourceProvider
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrtGlass
import com.example.ui.theme.OceanicVoid
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated

@Composable
fun ExperienceNeuralNetCard(
    summary: NeuralNetStateSummary,
    recallMatches: List<NeuralRecallMatch>,
    onTrainNow: () -> Unit,
    onRecallQuery: (String) -> Unit,
) {
    var recallQuery by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SteelChassis,
        border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("experience_neural_net_card"),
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
                        text = "ON-DEVICE EXPERIENCE NEURAL NET (MLP)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorLime,
                    )
                    Text(
                        text = "${summary.parameterCount} weights • ${summary.memoryCount} memories • ${summary.trainedEpochs} epochs",
                        style = MaterialTheme.typography.labelSmall,
                        color = BioCyan,
                    )
                }
                Button(
                    onClick = onTrainNow,
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("train_neural_net_button"),
                ) {
                    Icon(Icons.Outlined.Psychology, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Train", style = MaterialTheme.typography.labelSmall)
                }
            }

            Text(
                text = "Accuracy: ${summary.accuracyPct}% | Loss: ${"%.3f".format(summary.averageLoss)} | Last Trained: ${summary.lastTrainedAt}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = recallQuery,
                    onValueChange = { recallQuery = it },
                    label = { Text("Recall Experience Memory") },
                    placeholder = { Text("e.g. bodygraph consensus or relay") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CrtGlass,
                        unfocusedContainerColor = CrtGlass,
                        focusedBorderColor = BioCyan,
                        unfocusedBorderColor = BorderSubtle,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("neural_recall_input"),
                )
                OutlinedButton(
                    onClick = { onRecallQuery(recallQuery) },
                    border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("neural_recall_button"),
                ) {
                    Text("Recall", color = BioCyan)
                }
            }

            recallMatches.forEach { match ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrtGlass,
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = match.memory.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = PhosphorLime,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${match.similarityPct}% match",
                                style = MaterialTheme.typography.labelSmall,
                                color = SarcasticAmber,
                            )
                        }
                        Text(
                            text = "${match.memory.domain.title} • ${match.memory.summary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveRagSearchCard(
    results: List<RagResultItem>,
    isSearching: Boolean,
    onSearch: (String, Set<RagSourceProvider>) -> Unit,
    onIngestResult: (RagResultItem) -> Unit,
) {
    var query by remember { mutableStateOf("decentralized multi-agent ontology") }
    var selectedProviders by remember { mutableStateOf(RagSourceProvider.entries.toSet()) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SteelElevated,
        border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_rag_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "LIVE INTERNET RAG (GITHUB • ARXIV • WIKIPEDIA)",
                style = MaterialTheme.typography.labelMedium,
                color = BioCyan,
            )
            Text(
                text = "Search open-source repos, research papers, and knowledge articles directly without needing an LLM, then save to Vault & Neural Net.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RagSourceProvider.entries.forEach { prov ->
                    val selected = prov in selectedProviders
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) selectedProviders - prov else selectedProviders + prov
                            if (next.isNotEmpty()) selectedProviders = next
                        },
                        label = { Text(prov.label) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("RAG Topic Query") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CrtGlass,
                        unfocusedContainerColor = CrtGlass,
                        focusedBorderColor = BioCyan,
                        unfocusedBorderColor = BorderSubtle,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rag_query_input"),
                )
                Button(
                    onClick = { onSearch(query, selectedProviders) },
                    enabled = !isSearching && query.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("rag_search_button"),
                ) {
                    Icon(Icons.Outlined.Search, null, Modifier.size(18.dp))
                }
            }

            if (isSearching) {
                LinearProgressIndicator(color = BioCyan, modifier = Modifier.fillMaxWidth())
            }

            results.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrtGlass,
                    border = BorderStroke(1.dp, if (item.ingestedToMemory) PhosphorLime.copy(alpha = 0.55f) else BorderSubtle),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.Public, null, Modifier.size(15.dp), tint = BioCyan)
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(item.provider.label, style = MaterialTheme.typography.labelSmall, color = SarcasticAmber)
                        }
                        Text(item.metadata, style = MaterialTheme.typography.labelSmall, color = BioCyan)
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.url.isNotBlank()) {
                            Text(
                                text = item.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(
                                onClick = { if (!item.ingestedToMemory) onIngestResult(item) },
                                border = BorderStroke(
                                    1.dp,
                                    if (item.ingestedToMemory) PhosphorLime else BioCyan.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (item.ingestedToMemory) Icons.Outlined.CheckCircle else Icons.Outlined.BookmarkAdd,
                                    contentDescription = null,
                                    tint = if (item.ingestedToMemory) PhosphorLime else BioCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = if (item.ingestedToMemory) "Learned in Vault" else "Learn & Save",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.ingestedToMemory) PhosphorLime else BioCyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
