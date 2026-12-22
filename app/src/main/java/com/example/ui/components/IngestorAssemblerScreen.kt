package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Input
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.model.AssembledFileOutput
import com.example.model.LearnedKnowledgeConcept
import com.example.model.MountedProjectSource
import com.example.model.NeuralNetStateSummary
import com.example.model.NeuralRecallMatch
import com.example.model.OntologicalArtifact
import com.example.model.RagResultItem
import com.example.model.RagSourceProvider
import com.example.model.SynthesizedPieceProposal
import com.example.model.UniverseAssemblyBundle
import com.example.model.UniverseDomain
import com.example.model.WatchedDriveLocation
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
fun IngestorAssemblerScreen(
    artifacts: List<OntologicalArtifact>,
    mountedSources: List<MountedProjectSource>,
    watchedLocations: List<WatchedDriveLocation>,
    learnedConcepts: List<LearnedKnowledgeConcept>,
    synthesizedProposals: List<SynthesizedPieceProposal>,
    latestAssembly: UniverseAssemblyBundle?,
    lastDropBanner: String?,
    neuralSummary: NeuralNetStateSummary,
    neuralRecallMatches: List<NeuralRecallMatch>,
    ragResults: List<RagResultItem>,
    isRagSearching: Boolean,
    onDismissBanner: () -> Unit,
    onIngestDocument: (String, String, String, UniverseDomain?) -> Unit,
    onDropMultipleFiles: (List<Uri>) -> Unit,
    onRegisterSafWatcher: (Uri) -> Unit,
    onScanWatchersNow: () -> Unit,
    onRemoveWatcher: (String) -> Unit,
    onGrabClipboard: () -> Unit,
    onIngestMountedSource: (MountedProjectSource) -> Unit,
    onTrainNeuralNet: () -> Unit,
    onRecallNeural: (String) -> Unit,
    onSearchRag: (String, Set<RagSourceProvider>) -> Unit,
    onIngestRagResult: (RagResultItem) -> Unit,
    onSynthesizePiece: (String) -> Unit,
    onSynthesizeAll: () -> Unit,
    onRepairArtifact: (String) -> Unit,
    onRunActiveAssembly: () -> Unit,
    onExportAssemblyToUri: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Drop, Watch & Synthesize, 1 = Active Assembler
    var fileName by remember { mutableStateOf("DecentralizedProfileRelay.kt") }
    var codeInput by remember {
        mutableStateOf(
            """
            package youniverse.humandesign.relay

            class DecentralizedProfileRelay {
                fun publishGateSignal(peerId: String, gate: Int): Boolean {
                    return peerId.isNotBlank() && gate in 1..64
                }
            }
            """.trimIndent(),
        )
    }
    var overrideDomain by remember { mutableStateOf<UniverseDomain?>(null) }
    var inspectingArtifact by remember { mutableStateOf<OntologicalArtifact?>(null) }
    var inspectingAssembled by remember { mutableStateOf<AssembledFileOutput?>(null) }

    val multiFileDropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) onDropMultipleFiles(uris)
    }

    val watcherFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) onRegisterSafWatcher(uri)
    }

    val exportBundleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) onExportAssemblyToUri(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(visible = lastDropBanner != null) {
            lastDropBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BioCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(banner, style = MaterialTheme.typography.bodySmall, color = BioCyan, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissBanner) {
                            Text("OK", color = PhosphorLime)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Drop & Vault (${artifacts.size})") },
                leadingIcon = { Icon(Icons.Outlined.Input, null, Modifier.size(16.dp)) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ingest_sub_pipeline"),
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("Assembler (${latestAssembly?.outputFiles?.size ?: 0})") },
                leadingIcon = { Icon(Icons.Outlined.Build, null, Modifier.size(16.dp)) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ingest_sub_assembler"),
            )
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    CentralDropZoneCard(
                        watchedLocations = watchedLocations,
                        mountedSources = mountedSources,
                        onDropMultipleFiles = { multiFileDropLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                        onArmDriveWatcher = { watcherFolderLauncher.launch(null) },
                        onScanWatchersNow = onScanWatchersNow,
                        onRemoveWatcher = onRemoveWatcher,
                        onGrabClipboard = onGrabClipboard,
                        onIngestMountedSource = onIngestMountedSource,
                    )
                }

                item {
                    ExperienceNeuralNetCard(
                        summary = neuralSummary,
                        recallMatches = neuralRecallMatches,
                        onTrainNow = onTrainNeuralNet,
                        onRecallQuery = onRecallNeural,
                    )
                }

                item {
                    LiveRagSearchCard(
                        results = ragResults,
                        isSearching = isRagSearching,
                        onSearch = onSearchRag,
                        onIngestResult = onIngestRagResult,
                    )
                }

                item {
                    KnowledgeSynthesisSection(
                        learnedConcepts = learnedConcepts,
                        proposals = synthesizedProposals,
                        onSynthesizePiece = onSynthesizePiece,
                        onSynthesizeAll = onSynthesizeAll,
                    )
                }

                item {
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
                            Text(
                                text = "MANUAL PIECE DROP / EDITOR",
                                style = MaterialTheme.typography.labelMedium,
                                color = BioCyan,
                            )

                            OutlinedTextField(
                                value = fileName,
                                onValueChange = { fileName = it },
                                label = { Text("Artifact Filename") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CrtGlass,
                                    unfocusedContainerColor = CrtGlass,
                                    focusedBorderColor = PhosphorLime,
                                    unfocusedBorderColor = BorderSubtle,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ingest_filename_input"),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = overrideDomain == null,
                                    onClick = { overrideDomain = null },
                                    label = { Text("Auto-Route") },
                                    modifier = Modifier.height(48.dp),
                                )
                                UniverseDomain.entries.forEach { dom ->
                                    FilterChip(
                                        selected = overrideDomain == dom,
                                        onClick = { overrideDomain = dom },
                                        label = { Text(dom.title) },
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it },
                                label = { Text("Code / Spec Payload") },
                                minLines = 3,
                                maxLines = 7,
                                textStyle = MaterialTheme.typography.bodySmall,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CrtGlass,
                                    unfocusedContainerColor = CrtGlass,
                                    focusedBorderColor = PhosphorLime,
                                    unfocusedBorderColor = BorderSubtle,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ingest_code_input"),
                            )

                            Button(
                                onClick = {
                                    onIngestDocument(fileName, codeInput, "Central Drop Editor", overrideDomain)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ingest_route_button"),
                            ) {
                                Text("Drop, Address & Learn", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "PERSISTENT ONTOLOGICAL VAULT (${artifacts.size} FILES)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorLime,
                    )
                }

                items(artifacts, key = { it.id }) { art ->
                    val clean = art.flags.isEmpty()
                    val borderTint = if (clean) PhosphorLime.copy(alpha = 0.45f) else CriticalCoral.copy(alpha = 0.55f)
                    Surface(
                        onClick = { inspectingArtifact = art },
                        shape = RoundedCornerShape(12.dp),
                        color = SteelChassis,
                        border = BorderStroke(1.dp, borderTint),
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
                                Text(art.fileName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${art.integrityScore}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (clean) PhosphorLime else CriticalCoral,
                                )
                            }
                            Text(
                                text = art.ontologicalAddress,
                                style = MaterialTheme.typography.labelSmall,
                                color = BioCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${art.department.title} • ${art.sourceOrigin} • ${art.flags.size} flag(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!clean) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    OutlinedButton(
                                        onClick = { onRepairArtifact(art.id) },
                                        border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Outlined.AutoFixHigh, null, Modifier.size(16.dp), tint = PhosphorLime)
                                        Spacer(Modifier.size(6.dp))
                                        Text("Auto-Repair", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Active Assembly View
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onRunActiveAssembly,
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("run_active_assembly_button"),
                    ) {
                        Icon(Icons.Outlined.Build, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Assemble Universe", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { exportBundleLauncher.launch("youniverse_assembly_bundle.json") },
                        border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("export_assembly_button"),
                    ) {
                        Icon(Icons.Outlined.Download, null, Modifier.size(18.dp), tint = BioCyan)
                        Spacer(Modifier.size(6.dp))
                        Text("Export JSON", style = MaterialTheme.typography.labelMedium, color = BioCyan)
                    }
                }

                val bundle = latestAssembly
                if (bundle == null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SteelChassis,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("ACTIVE ASSEMBLY READY", style = MaterialTheme.typography.titleSmall, color = BioCyan)
                            Text(
                                text = "Tap 'Assemble Universe' to gather all ${artifacts.size} ontological files, deterministically repair shortcuts, generate OntologyBusRegistry.kt + manifest, and persist outputs locally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SteelElevated,
                        border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "ASSEMBLY COMPLETE @ ${bundle.assembledAt}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhosphorLime,
                            )
                            Text(
                                text = bundle.manifestSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(bundle.outputFiles, key = { it.relativePath }) { out ->
                            Surface(
                                onClick = { inspectingAssembled = out },
                                shape = RoundedCornerShape(12.dp),
                                color = SteelChassis,
                                border = BorderStroke(1.dp, BorderSubtle),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(out.relativePath, style = MaterialTheme.typography.titleSmall, color = PhosphorLime)
                                    Text(out.ontologicalAddress, style = MaterialTheme.typography.labelSmall, color = BioCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (out.repairedNotes.isNotEmpty()) {
                                        Text(
                                            text = out.repairedNotes.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SarcasticAmber,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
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

    inspectingAssembled?.let { file ->
        AlertDialog(
            onDismissRequest = { inspectingAssembled = null },
            containerColor = SteelChassis,
            title = {
                Column {
                    Text(file.relativePath, style = MaterialTheme.typography.titleSmall, color = PhosphorLime)
                    Text(file.ontologicalAddress, style = MaterialTheme.typography.labelSmall, color = BioCyan)
                }
            },
            text = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrtGlass,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = file.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingAssembled = null }) {
                    Text("Close", color = BioCyan)
                }
            },
        )
    }
}
