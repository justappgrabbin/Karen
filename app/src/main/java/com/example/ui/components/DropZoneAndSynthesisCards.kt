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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LearnedKnowledgeConcept
import com.example.model.MountedProjectSource
import com.example.model.SynthesizedPieceProposal
import com.example.model.WatchedDriveLocation
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrtGlass
import com.example.ui.theme.OceanicVoid
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated

@Composable
fun CentralDropZoneCard(
    watchedLocations: List<WatchedDriveLocation>,
    mountedSources: List<MountedProjectSource>,
    onDropMultipleFiles: () -> Unit,
    onArmDriveWatcher: () -> Unit,
    onScanWatchersNow: () -> Unit,
    onRemoveWatcher: (String) -> Unit,
    onGrabClipboard: () -> Unit,
    onIngestMountedSource: (MountedProjectSource) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SteelElevated,
        border = BorderStroke(1.5.dp, PhosphorLime.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("central_drop_zone_card"),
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
                    text = "CENTRAL DROP ZONE & DRIVE WATCHER",
                    style = MaterialTheme.typography.labelMedium,
                    color = PhosphorLime,
                )
                Text(
                    text = "${watchedLocations.size} Active Watcher(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = BioCyan,
                )
            }
            Text(
                text = "Drop files, share directly from any app via Android Share Sheet, or bind persistent Drive/device folders for automatic background capture.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onDropMultipleFiles,
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("drop_files_button"),
                ) {
                    Icon(Icons.Outlined.DriveFolderUpload, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Drop Files", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onGrabClipboard,
                    border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("drop_clipboard_button"),
                ) {
                    Icon(Icons.Outlined.ContentPaste, null, Modifier.size(18.dp), tint = SarcasticAmber)
                    Spacer(Modifier.size(4.dp))
                    Text("Clipboard", style = MaterialTheme.typography.labelMedium, color = SarcasticAmber)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onArmDriveWatcher,
                    border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("arm_drive_watcher_button"),
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, null, Modifier.size(18.dp), tint = BioCyan)
                    Spacer(Modifier.size(4.dp))
                    Text("Watch Drive / Folder", style = MaterialTheme.typography.labelMedium, color = BioCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (watchedLocations.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onScanWatchersNow,
                        border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("scan_watchers_button"),
                    ) {
                        Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp), tint = PhosphorLime)
                        Spacer(Modifier.size(4.dp))
                        Text("Scan", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                    }
                }
            }

            if (watchedLocations.isNotEmpty()) {
                watchedLocations.forEach { watcher ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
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
                                Text(
                                    text = "${watcher.displayName} (${watcher.sourceKind})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BioCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Captured: ${watcher.filesCaptured} • Last scan: ${watcher.lastScanAt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onRemoveWatcher(watcher.uriString) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove watcher",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (mountedSources.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    mountedSources.forEach { src ->
                        OutlinedButton(
                            onClick = { onIngestMountedSource(src) },
                            border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Outlined.FolderZip, null, Modifier.size(16.dp), tint = SarcasticAmber)
                            Spacer(Modifier.size(4.dp))
                            Text("Pull ${src.name}", style = MaterialTheme.typography.labelSmall, color = SarcasticAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KnowledgeSynthesisSection(
    learnedConcepts: List<LearnedKnowledgeConcept>,
    proposals: List<SynthesizedPieceProposal>,
    onSynthesizePiece: (String) -> Unit,
    onSynthesizeAll: () -> Unit,
) {
    val pending = proposals.filter { !it.alreadyCreated }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SteelChassis,
        border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.45f)),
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
                    text = "SOURCE LEARNING & SYNTHESIS (${learnedConcepts.size} CONCEPTS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                    modifier = Modifier.weight(1f),
                )
                if (pending.isNotEmpty()) {
                    Button(
                        onClick = onSynthesizeAll,
                        colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("synthesize_all_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Build ${pending.size} Missing", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (pending.isEmpty()) {
                Text(
                    text = "All learned interface contracts and cross-domain bridges exist in the vault.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PhosphorLime,
                )
            } else {
                pending.forEach { prop ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CrtGlass,
                        border = BorderStroke(1.dp, BorderSubtle),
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
                                Text(prop.fileName, style = MaterialTheme.typography.titleSmall, color = SarcasticAmber)
                                Text(prop.primitive.title, style = MaterialTheme.typography.labelSmall, color = BioCyan)
                            }
                            Text(prop.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                OutlinedButton(
                                    onClick = { onSynthesizePiece(prop.id) },
                                    border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Build Piece", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
