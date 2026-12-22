package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BrainMode
import com.example.model.KarenSettings
import com.example.model.ModuleInstallState
import com.example.model.ModulePackId
import com.example.model.SarcasmLevel
import com.example.model.VoiceProfileOption
import com.example.model.VoiceStylePreset
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CriticalCoral
import com.example.ui.theme.OceanicVoid
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarenSettingsSheet(
    settings: KarenSettings,
    moduleStates: Map<ModulePackId, ModuleInstallState>,
    availableVoices: List<VoiceProfileOption>,
    onDismiss: () -> Unit,
    onBrainModeChange: (BrainMode) -> Unit,
    onAutoDownloadChange: (Boolean) -> Unit,
    onDownloadModule: (ModulePackId) -> Unit,
    onRemoveModule: (ModulePackId) -> Unit,
    onSarcasmChange: (SarcasmLevel) -> Unit,
    onVoiceEnabledChange: (Boolean) -> Unit,
    onHandsFreeChange: (Boolean) -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onSelectVoiceId: (String) -> Unit,
    onTestVoice: () -> Unit,
    onProactiveBriefingsChange: (Boolean) -> Unit,
    onProactiveIntervalChange: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SteelChassis,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "KAREN OS // AUTOMATA & MODULES",
                style = MaterialTheme.typography.headlineSmall,
                color = PhosphorLime,
            )

            // Brain Mode Selector (Standalone Automata vs Hybrid with Gemini)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "COMPUTE ARCHITECTURE",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                )
                BrainMode.entries.forEach { mode ->
                    val selected = settings.brainMode == mode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) SteelElevated else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, if (selected) BioCyan else BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBrainModeChange(mode) }
                            .testTag("brain_mode_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = BioCyan),
                            )
                            Column {
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) BioCyan else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // Downloadable Modules Manager (Linux, MCP, Hands, Eyes)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "DOWNLOADABLE RUNTIME PACKS",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Download on Task Request", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Download Linux, MCP, Hands, or Eyes automatically when a command needs them",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.autoDownloadOnRequest,
                        onCheckedChange = onAutoDownloadChange,
                        modifier = Modifier.testTag("auto_download_switch"),
                    )
                }

                ModulePackId.entries.forEach { pack ->
                    val installState = moduleStates[pack] ?: ModuleInstallState.NotInstalled
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (installState is ModuleInstallState.Installed) PhosphorLime.copy(alpha = 0.5f) else BorderSubtle,
                        ),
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
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                ) {
                                    Text(
                                        text = pack.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (installState is ModuleInstallState.Installed) PhosphorLime else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${pack.sizeLabel} • ${pack.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                when (installState) {
                                    is ModuleInstallState.NotInstalled -> {
                                        Button(
                                            onClick = { onDownloadModule(pack) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (pack.isExtraOnRequest) SarcasticAmber else BioCyan,
                                                contentColor = OceanicVoid,
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("download_${pack.name.lowercase()}"),
                                        ) {
                                            Icon(Icons.Outlined.CloudDownload, null, Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Get", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    is ModuleInstallState.Downloading -> {
                                        Text(
                                            text = "${(installState.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BioCyan,
                                        )
                                    }
                                    is ModuleInstallState.Installed -> {
                                        OutlinedButton(
                                            onClick = { onRemoveModule(pack) },
                                            border = BorderStroke(1.dp, CriticalCoral.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("remove_${pack.name.lowercase()}"),
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(16.dp), tint = CriticalCoral)
                                            Spacer(Modifier.size(4.dp))
                                            Text("Remove", style = MaterialTheme.typography.labelMedium, color = CriticalCoral)
                                        }
                                    }
                                }
                            }

                            if (installState is ModuleInstallState.Downloading) {
                                LinearProgressIndicator(
                                    progress = { installState.progress },
                                    color = PhosphorLime,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = installState.statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BioCyan,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // Sarcasm Intensity Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SARCASM CALIBRATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                )
                SarcasmLevel.entries.forEach { level ->
                    val selected = settings.sarcasmLevel == level
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) SteelElevated else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, if (selected) PhosphorLime else BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSarcasmChange(level) }
                            .testTag("sarcasm_${level.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = PhosphorLime),
                            )
                            Column {
                                Text(
                                    text = level.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) PhosphorLime else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = level.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // Voice & Hands-Free Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Voice Output (TTS)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Karen speaks her sarcastic remarks aloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.voiceEnabled,
                    onCheckedChange = onVoiceEnabledChange,
                    modifier = Modifier.testTag("voice_enabled_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hands-Free Auto-Listen", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Re-arm microphone automatically after Karen finishes speaking",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.handsFreeLoop,
                    onCheckedChange = onHandsFreeChange,
                    modifier = Modifier.testTag("hands_free_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Proactive Project Alerts", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Notify you every ${settings.proactiveIntervalMinutes}m with project milestones & priorities",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.proactiveBriefingsEnabled,
                    onCheckedChange = onProactiveBriefingsChange,
                    modifier = Modifier.testTag("settings_proactive_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 15, 30).forEach { mins ->
                    FilterChip(
                        selected = settings.proactiveIntervalMinutes == mins,
                        onClick = { onProactiveIntervalChange(mins) },
                        label = { Text("Every ${mins}m", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            // Natural Voice Presets + Pitch & Rate Sliders
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "NATURAL VOICE PRESETS",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VoiceStylePreset.entries.forEach { preset ->
                        val active = kotlin.math.abs(settings.voicePitch - preset.pitch) < 0.03f &&
                            kotlin.math.abs(settings.speechRate - preset.rate) < 0.03f
                        FilterChip(
                            selected = active,
                            onClick = {
                                onPitchChange(preset.pitch)
                                onRateChange(preset.rate)
                            },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                if (availableVoices.isNotEmpty()) {
                    Text(
                        text = "SYSTEM VOICE ENGINE (${availableVoices.size} AVAILABLE)",
                        style = MaterialTheme.typography.labelMedium,
                        color = BioCyan,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = settings.selectedVoiceId.isBlank(),
                            onClick = { onSelectVoiceId("") },
                            label = { Text("Auto HD Neural", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(48.dp),
                        )
                        availableVoices.forEach { vp ->
                            FilterChip(
                                selected = settings.selectedVoiceId == vp.id,
                                onClick = { onSelectVoiceId(vp.id) },
                                label = { Text(vp.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "VOCAL PITCH (${"%.2f".format(settings.voicePitch)}x)",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                )
                Slider(
                    value = settings.voicePitch,
                    onValueChange = onPitchChange,
                    valueRange = 0.65f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = PhosphorLime, activeTrackColor = PhosphorLime),
                )
                Text(
                    text = "SPEECH CADENCE (${"%.2f".format(settings.speechRate)}x)",
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                )
                Slider(
                    value = settings.speechRate,
                    onValueChange = onRateChange,
                    valueRange = 0.7f..1.45f,
                    colors = SliderDefaults.colors(thumbColor = BioCyan, activeTrackColor = BioCyan),
                )
                Button(
                    onClick = onTestVoice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhosphorLime,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_voice_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Test Karen's Voice")
                }
            }
        }
    }
}
