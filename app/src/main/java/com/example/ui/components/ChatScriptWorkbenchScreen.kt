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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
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
import com.example.model.ChatScriptFactTriple
import com.example.model.ChatScriptRepoEntry
import com.example.model.ChatScriptScriptFile
import com.example.model.ChatScriptTraceEntry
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
fun ChatScriptWorkbenchScreen(
    scripts: List<ChatScriptScriptFile>,
    facts: List<ChatScriptFactTriple>,
    traces: List<ChatScriptTraceEntry>,
    variables: Map<String, String>,
    repoEntries: List<ChatScriptRepoEntry>,
    repoPath: String,
    isFetchingRepo: Boolean,
    onEvaluateInput: (String) -> Unit,
    onSaveScript: (String, String) -> Unit,
    onDeleteScript: (String) -> Unit,
    onResetSession: () -> Unit,
    onBrowseRepo: (String) -> Unit,
    onImportRepoFile: (ChatScriptRepoEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var testInput by remember { mutableStateOf("I am building DecentralizedMesh") }
    var editorFileName by remember { mutableStateOf("custom_rules.top") }
    var editorContent by remember {
        mutableStateOf(
            """
            concept: ~mesh_tech (crdt dht gossip ipfs libp2p holochain)
            topic: ~mesh_architect keep repeat (~mesh_tech sync consensus)

            u: ( I use _~mesh_tech ) ^createfact(${'$'}user uses _0) ^set(${'$'}last_tech _0) Logged _0 in deterministic fact memory. Zero LLM required.
            ?: ( what tech *~2 ) Active protocol selection: ${'$'}last_tech.
            """.trimIndent(),
        )
    }

    val totalRules = scripts.sumOf { it.ruleCount }
    val totalTopics = scripts.sumOf { it.topicCount }
    val totalConcepts = scripts.sumOf { it.conceptCount }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Engine Status & Fact Triples
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelElevated,
                border = BorderStroke(1.5.dp, PhosphorLime.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("chatscript_status_card"),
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
                                text = "CHATSCRIPT AUTOMATA ENGINE (.TOP)",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhosphorLime,
                            )
                            Text(
                                text = "${scripts.size} scripts • $totalTopics topics • $totalConcepts concepts • $totalRules rules",
                                style = MaterialTheme.typography.labelSmall,
                                color = BioCyan,
                            )
                        }
                        OutlinedButton(
                            onClick = onResetSession,
                            border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp), tint = SarcasticAmber)
                            Spacer(Modifier.size(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelSmall, color = SarcasticAmber)
                        }
                    }

                    if (variables.isNotEmpty()) {
                        Text(
                            text = "Vars: " + variables.entries.joinToString(" | ") { "\$${it.key}=${it.value}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (facts.isNotEmpty()) {
                        Text("FACT TRIPLES (${facts.size})", style = MaterialTheme.typography.labelSmall, color = SarcasticAmber)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            facts.take(10).forEach { f ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CrtGlass,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                ) {
                                    Text(
                                        text = "(${f.subject} ${f.verb} ${f.obj})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhosphorLime,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Sandbox Pattern Matcher Tester
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("TEST CHATSCRIPT RULES (ZERO LLM)", style = MaterialTheme.typography.labelMedium, color = BioCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = testInput,
                            onValueChange = { testInput = it },
                            label = { Text("Test Utterance") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CrtGlass,
                                unfocusedContainerColor = CrtGlass,
                                focusedBorderColor = PhosphorLime,
                                unfocusedBorderColor = BorderSubtle,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chatscript_test_input"),
                        )
                        Button(
                            onClick = { onEvaluateInput(testInput) },
                            enabled = testInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("chatscript_run_test_button"),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                        }
                    }

                    traces.take(4).forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CrtGlass,
                            border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.4f)),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                                Text(
                                    text = "${t.topic} ${t.ruleKind} • captures: ${t.capturesSummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BioCyan,
                                )
                                Text("IN: ${t.userInput}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("OUT: ${t.replyText}", style = MaterialTheme.typography.bodySmall, color = PhosphorLime)
                            }
                        }
                    }
                }
            }
        }

        // 3. GitHub ChatScript/ChatScript Upstream Importer
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.5f)),
                modifier = Modifier.testTag("chatscript_github_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "GITHUB.COM/CHATSCRIPT/CHATSCRIPT IMPORTER",
                        style = MaterialTheme.typography.labelMedium,
                        color = BioCyan,
                    )
                    Text(
                        text = "Browse official RAWDATA folders from ChatScript on GitHub and import .top rules directly into Karen OS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if ('/' in repoPath) {
                            FilterChip(
                                selected = false,
                                onClick = { onBrowseRepo(repoPath.substringBeforeLast('/')) },
                                label = { Text(".. Up", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                        listOf("RAWDATA", "RAWDATA/HARRY", "RAWDATA/ONTOLOGY", "RAWDATA/QUIBBLE").forEach { path ->
                            FilterChip(
                                selected = repoPath == path && repoEntries.isNotEmpty(),
                                onClick = { onBrowseRepo(path) },
                                label = { Text(path.removePrefix("RAWDATA").ifBlank { "RAWDATA/" }, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }

                    if (isFetchingRepo) {
                        LinearProgressIndicator(color = BioCyan, modifier = Modifier.fillMaxWidth())
                    }

                    repoEntries.take(12).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CrtGlass,
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (entry.isDirectory) "Directory • ${entry.path}" else "${entry.sizeBytes} bytes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (entry.isDirectory) {
                                    OutlinedButton(
                                        onClick = { onBrowseRepo(entry.path) },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Outlined.FolderOpen, null, Modifier.size(16.dp), tint = BioCyan)
                                        Spacer(Modifier.size(4.dp))
                                        Text("Open", color = BioCyan, style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onImportRepoFile(entry) },
                                        border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Outlined.CloudDownload, null, Modifier.size(16.dp), tint = PhosphorLime)
                                        Spacer(Modifier.size(4.dp))
                                        Text("Import", color = PhosphorLime, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. .top Script Editor
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("AUTHOR / EDIT .TOP SCRIPT", style = MaterialTheme.typography.labelMedium, color = SarcasticAmber)
                    OutlinedTextField(
                        value = editorFileName,
                        onValueChange = { editorFileName = it },
                        label = { Text("Script Name (.top)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editorContent,
                        onValueChange = { editorContent = it },
                        label = { Text("ChatScript Rules") },
                        minLines = 4,
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSaveScript(editorFileName, editorContent) },
                        colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("chatscript_save_script_button"),
                    ) {
                        Icon(Icons.Outlined.Code, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Compile & Activate Script")
                    }
                }
            }
        }

        // 5. Active .top Scripts
        items(scripts, key = { it.name }) { s ->
            Surface(
                onClick = {
                    editorFileName = s.name
                    editorContent = s.content
                },
                shape = RoundedCornerShape(10.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleSmall, color = PhosphorLime)
                        Text(
                            text = "${s.topicCount} topics • ${s.conceptCount} concepts • ${s.ruleCount} rules • ${s.sourceOrigin}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (s.name != "karen_core.top") {
                        IconButton(onClick = { onDeleteScript(s.name) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete script", tint = CriticalCoral)
                        }
                    }
                }
            }
        }
    }
}
