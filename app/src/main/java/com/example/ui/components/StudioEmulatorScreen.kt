package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CompiledVirtualApp
import com.example.model.EmulatorWidget
import com.example.model.MountedProjectSource
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrtGlass
import com.example.ui.theme.OceanicVoid
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelBezel
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated

@Composable
fun StudioEmulatorScreen(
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
    modifier: Modifier = Modifier,
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Mount & Compile, 1 = Sandbox Emulator
    var selectedSource by remember(mountedSources) { mutableStateOf(mountedSources.firstOrNull()) }
    var selectedFileName by remember { mutableStateOf("watchdog.kapp") }
    var editorText by remember { mutableStateOf("") }

    LaunchedEffect(selectedSource) {
        val firstFile = selectedSource?.files?.firstOrNull()
        if (firstFile != null) {
            selectedFileName = firstFile.name
            editorText = firstFile.contentPreview
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) onMountSafTree(uri)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onMountSafFile(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Mount & Compile") },
                leadingIcon = { Icon(Icons.Outlined.Build, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PhosphorLime.copy(alpha = 0.2f),
                    selectedLabelColor = PhosphorLime,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("studio_compile_tab"),
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("Emulator (${compiledApps.size})") },
                leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, null, Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BioCyan.copy(alpha = 0.2f),
                    selectedLabelColor = BioCyan,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("studio_emulator_tab"),
            )
        }

        if (subTab == 0) {
            // SAF Phone & Google Drive Mount Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { folderPicker.launch(null) },
                    border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mount_folder_button"),
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, null, Modifier.size(18.dp), tint = BioCyan)
                    Spacer(Modifier.size(6.dp))
                    Text("Mount Folder / Drive", style = MaterialTheme.typography.labelMedium, color = BioCyan)
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("text/*", "application/json", "*/*")) },
                    border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mount_file_button"),
                ) {
                    Icon(Icons.Outlined.FileOpen, null, Modifier.size(18.dp), tint = PhosphorLime)
                    Spacer(Modifier.size(6.dp))
                    Text("Mount File", style = MaterialTheme.typography.labelMedium, color = PhosphorLime)
                }
            }

            // Mounted Sources Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                mountedSources.forEach { src ->
                    val isSel = selectedSource?.id == src.id
                    FilterChip(
                        selected = isSel,
                        onClick = { selectedSource = src },
                        label = { Text("${src.name} (${src.files.size})") },
                        leadingIcon = { Icon(Icons.Outlined.Folder, null, Modifier.size(16.dp)) },
                    )
                }
            }

            // Files inside selected mounted source
            selectedSource?.let { src ->
                if (src.files.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        src.files.forEach { f ->
                            FilterChip(
                                selected = selectedFileName == f.name,
                                onClick = {
                                    selectedFileName = f.name
                                    editorText = f.contentPreview
                                },
                                label = { Text(f.name, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }

            // Source Editor
            OutlinedTextField(
                value = editorText,
                onValueChange = { editorText = it },
                label = { Text("${selectedSource?.mountPath ?: "/mnt"}/$selectedFileName") },
                textStyle = MaterialTheme.typography.bodySmall,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CrtGlass,
                    unfocusedContainerColor = CrtGlass,
                    focusedBorderColor = PhosphorLime,
                    unfocusedBorderColor = BorderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("compiler_source_editor"),
            )

            Button(
                onClick = {
                    val mount = selectedSource?.mountPath ?: "/mnt/custom"
                    onCompileAndMount(selectedFileName, editorText, mount)
                    subTab = 1
                },
                colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("compile_and_mount_button"),
            ) {
                Icon(Icons.Outlined.PlayArrow, null, Modifier.size(20.dp))
                Spacer(Modifier.size(6.dp))
                Text("Compile, Mount & Boot in Emulator", style = MaterialTheme.typography.titleMedium)
            }

            // Compiler Logs
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SteelChassis,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 110.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(compilerLogs.takeLast(8)) { log ->
                        Text(
                            text = log,
                            style = MaterialTheme.typography.labelSmall,
                            color = if ("[ERROR]" in log) SarcasticAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            // Built-in Virtual Sandbox Emulator View
            if (compiledApps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    compiledApps.forEach { app ->
                        FilterChip(
                            selected = activeEmulatorApp?.id == app.id,
                            onClick = { onBootApp(app) },
                            label = { Text("${app.name} v${app.version}") },
                        )
                    }
                }
            }

            // Virtual Android Device Bezel
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SteelChassis,
                border = BorderStroke(2.dp, SteelBezel),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Virtual Phone Status Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SANDBOX VM // ${activeEmulatorApp?.packageId ?: "NO APP MOUNTED"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BioCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeEmulatorApp?.mountPath ?: "/mnt/empty",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Virtual Screen
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrtGlass,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        val emuApp = activeEmulatorApp
                        if (emuApp == null) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "No virtual app booted. Compile one in Mount & Compile.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            val counterValues = remember(emuApp.id) { mutableStateMapOf<String, Int>() }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                emuApp.widgets.forEach { widget ->
                                    when (widget) {
                                        is EmulatorWidget.Banner -> {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = PhosphorLime.copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.5f)),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(Modifier.padding(12.dp)) {
                                                    Text(widget.title, style = MaterialTheme.typography.titleMedium, color = PhosphorLime)
                                                    if (widget.subtitle.isNotBlank()) {
                                                        Text(widget.subtitle, style = MaterialTheme.typography.bodySmall, color = BioCyan)
                                                    }
                                                }
                                            }
                                        }
                                        is EmulatorWidget.Metric -> {
                                            val liveVal = remember(widget.valueKey, emuApp.id) {
                                                onReadHostMetric(widget.valueKey)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SteelElevated,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(widget.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(liveVal, style = MaterialTheme.typography.labelMedium, color = BioCyan)
                                                }
                                            }
                                        }
                                        is EmulatorWidget.CounterWidget -> {
                                            val cur = counterValues[widget.id] ?: widget.initialValue
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SteelElevated,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text("${widget.label}: $cur", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                                    Button(
                                                        onClick = { counterValues[widget.id] = cur + 1 },
                                                        colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = OceanicVoid),
                                                        modifier = Modifier.height(48.dp),
                                                    ) {
                                                        Text("+1")
                                                    }
                                                }
                                            }
                                        }
                                        is EmulatorWidget.ActionButton -> {
                                            Button(
                                                onClick = { onExecuteEmulatorCommand(widget.command) },
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorLime, contentColor = OceanicVoid),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp),
                                            ) {
                                                Text(widget.label)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Emulator Logcat Strip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OceanicVoid,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 90.dp),
                    ) {
                        LazyColumn(modifier = Modifier.padding(8.dp)) {
                            items(emulatorLogs.takeLast(5)) { log ->
                                Text(log, style = MaterialTheme.typography.labelSmall, color = BioCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}
