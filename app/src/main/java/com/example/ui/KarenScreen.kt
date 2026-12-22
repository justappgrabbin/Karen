package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Input
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.BrainMode
import com.example.model.KarenNavTab
import com.example.ui.components.IngestorAssemblerScreen
import com.example.ui.components.KarenCrtMonitor
import com.example.ui.components.KarenSettingsSheet
import com.example.ui.components.LabWorkspaceScreen
import com.example.ui.components.ProjectsHubScreen
import com.example.ui.components.SwarmDashboardScreen
import com.example.ui.components.TerminalFeed
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CriticalCoral
import com.example.ui.theme.OceanicVoid
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated

@Composable
fun KarenScreen(
    viewModel: KarenViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var showPermissionNotice by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingProjectToStart by remember { mutableStateOf<String?>(null) }
    var pendingProactiveBriefing by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted || Build.VERSION.SDK_INT < 33
        pendingProjectToStart?.let { id ->
            pendingProjectToStart = null
            viewModel.startProject(id)
        }
        if (pendingProactiveBriefing) {
            pendingProactiveBriefing = false
            viewModel.setProactiveBriefingsEnabled(true)
            viewModel.checkProjectsAndNotifyNow()
        }
    }

    val startProjectWithNotifications: (String) -> Unit = { projectId ->
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingProjectToStart = projectId
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startProject(projectId)
        }
    }

    val triggerBriefingWithNotifications = {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingProactiveBriefing = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.checkProjectsAndNotifyNow()
        }
    }

    val toggleProactiveWithNotifications: (Boolean) -> Unit = { enabled ->
        if (enabled && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingProactiveBriefing = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setProactiveBriefingsEnabled(enabled)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            showPermissionNotice = false
            viewModel.startVoiceCapture()
        } else {
            showPermissionNotice = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.inspectImageFromUri(uri)
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.inspectImageBitmap(bitmap, "Karen Eyes Camera")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            cameraPreviewLauncher.launch(null)
        }
    }

    val onTalkClick = {
        when {
            state.isListening -> viewModel.stopVoiceCapture()
            state.isSpeaking -> viewModel.stopSpeaking()
            hasAudioPermission -> viewModel.startVoiceCapture()
            else -> micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val onEyesCameraClick = {
        if (hasCameraPermission) {
            cameraPreviewLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val onEyesGalleryClick = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        Scaffold(
            containerColor = OceanicVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isWide) {
                    KarenBottomNavigation(
                        selectedTab = state.selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            ) {
                if (isWide) {
                    KarenSideNavigationRail(
                        selectedTab = state.selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    KarenTopBar(
                        brainMode = state.settings.brainMode,
                        sarcasmTag = state.settings.sarcasmLevel.name,
                        voiceEnabled = state.settings.voiceEnabled,
                        hasMessages = state.messages.isNotEmpty(),
                        onToggleBrainMode = {
                            val next = if (state.settings.brainMode == BrainMode.AUTOMATA_ONLY) {
                                BrainMode.HYBRID_LLM
                            } else {
                                BrainMode.AUTOMATA_ONLY
                            }
                            viewModel.setBrainMode(next)
                        },
                        onToggleVoice = { viewModel.setVoiceEnabled(!state.settings.voiceEnabled) },
                        onClear = viewModel::clearTerminal,
                        onOpenSettings = { showSettings = true },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )

                    when (state.selectedTab) {
                        KarenNavTab.TERMINAL -> {
                            KarenTerminalBody(
                                isWide = isWide,
                                state = state,
                                hasAudioPermission = hasAudioPermission,
                                showPermissionNotice = showPermissionNotice,
                                onRequestPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onTalkClick = onTalkClick,
                                onHandsFreeToggle = { viewModel.setHandsFreeLoop(!state.settings.handsFreeLoop) },
                                onInputChange = viewModel::onCommandInputChanged,
                                onSubmitText = viewModel::submitTypedCommand,
                                onQuickProtocol = viewModel::submitQuickProtocol,
                                onSpeakMessage = viewModel::speakMessage,
                                onDismissVoiceError = viewModel::dismissVoiceError,
                                onEyesGalleryClick = onEyesGalleryClick,
                                onEyesCameraClick = onEyesCameraClick,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        KarenNavTab.PROJECTS -> {
                            ProjectsHubScreen(
                                projects = state.projects,
                                llmModels = state.llmModels,
                                multiLlmResults = state.multiLlmResults,
                                isMultiLlmRunning = state.isMultiLlmRunning,
                                artifactsCount = state.artifacts.size,
                                watchersCount = state.watchedLocations.size,
                                compiledAppsCount = state.compiledApps.size,
                                neuralSummary = state.neuralSummary,
                                proactiveBriefingsEnabled = state.settings.proactiveBriefingsEnabled,
                                proactiveIntervalMinutes = state.settings.proactiveIntervalMinutes,
                                latestBriefing = state.latestProactiveBriefing,
                                hasNotificationPermission = hasNotificationPermission,
                                onToggleProactiveBriefings = toggleProactiveWithNotifications,
                                onIntervalChange = viewModel::setProactiveIntervalMinutes,
                                onTriggerBriefingNow = triggerBriefingWithNotifications,
                                onAddProject = viewModel::addProjectPage,
                                onStartProject = startProjectWithNotifications,
                                onStopProject = viewModel::stopProject,
                                onDeleteProject = viewModel::deleteProjectPage,
                                onAddCustomModel = viewModel::addCustomLlmModel,
                                onToggleModel = viewModel::toggleLlmModel,
                                onRemoveModel = viewModel::removeLlmModel,
                                onRunMultiLlmPrompt = viewModel::runMultiLlmPromptNow,
                                onJumpToTab = viewModel::selectTab,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        KarenNavTab.SWARM -> {
                            SwarmDashboardScreen(
                                constituents = state.constituents,
                                collaborationEvents = state.collaborationEvents,
                                artifacts = state.artifacts,
                                departmentTasks = state.departmentTasks,
                                milestones = state.milestones,
                                crossScalePatterns = state.crossScalePatterns,
                                goals = state.goals,
                                automataProfiles = state.automataProfiles,
                                onRunSwarmAudit = viewModel::runSwarmAudit,
                                onRepairArtifact = viewModel::repairArtifact,
                                onAssembleUniverse = {
                                    viewModel.runActiveAssembly()
                                    viewModel.selectTab(KarenNavTab.INGEST)
                                },
                                onSolveWithPrimitives = viewModel::solveSystemIssuesWithPrimitives,
                                onOptimizeAutomata = viewModel::optimizeAllAutomata,
                                onAddGoal = viewModel::addGoal,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        KarenNavTab.INGEST -> {
                            IngestorAssemblerScreen(
                                artifacts = state.artifacts,
                                mountedSources = state.mountedSources,
                                watchedLocations = state.watchedLocations,
                                learnedConcepts = state.learnedConcepts,
                                synthesizedProposals = state.synthesizedProposals,
                                latestAssembly = state.latestAssembly,
                                lastDropBanner = state.lastDropBanner,
                                neuralSummary = state.neuralSummary,
                                neuralRecallMatches = state.neuralRecallMatches,
                                ragResults = state.ragResults,
                                isRagSearching = state.isRagSearching,
                                onDismissBanner = viewModel::dismissDropBanner,
                                onIngestDocument = viewModel::ingestDocument,
                                onDropMultipleFiles = viewModel::ingestDroppedFiles,
                                onRegisterSafWatcher = viewModel::registerSafWatcher,
                                onScanWatchersNow = viewModel::scanAllWatchersNow,
                                onRemoveWatcher = viewModel::removeSafWatcher,
                                onGrabClipboard = viewModel::ingestClipboardToDropZone,
                                onIngestMountedSource = viewModel::ingestMountedSource,
                                onTrainNeuralNet = viewModel::trainNeuralNetNow,
                                onRecallNeural = viewModel::recallNeuralMemory,
                                onSearchRag = viewModel::searchRag,
                                onIngestRagResult = viewModel::ingestRagResult,
                                onSynthesizePiece = viewModel::synthesizeMissingPiece,
                                onSynthesizeAll = viewModel::synthesizeAllMissingPieces,
                                onRepairArtifact = viewModel::repairArtifact,
                                onRunActiveAssembly = viewModel::runActiveAssembly,
                                onExportAssemblyToUri = viewModel::exportAssemblyToUri,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        KarenNavTab.LAB -> {
                            LabWorkspaceScreen(
                                shellHistory = state.linuxShellHistory,
                                cwd = state.linuxCwd,
                                backgroundJobs = state.backgroundJobs,
                                mcpTools = state.mcpTools,
                                mcpCallLogs = state.mcpCallLogs,
                                moduleStates = state.moduleStates,
                                onDownloadModule = viewModel::downloadModule,
                                onRunShellCommand = viewModel::runLinuxCommand,
                                onQueueBackgroundJob = viewModel::queueLinuxBackgroundJob,
                                onInvokeMcpTool = viewModel::invokeMcpTool,
                                onSendRawMcp = viewModel::sendRawMcpJson,
                                mountedSources = state.mountedSources,
                                compiledApps = state.compiledApps,
                                compilerLogs = state.compilerLogs,
                                activeEmulatorApp = state.activeEmulatorApp,
                                emulatorLogs = state.emulatorLogs,
                                onMountSafTree = viewModel::mountSafTree,
                                onMountSafFile = viewModel::mountSafFile,
                                onCompileAndMount = viewModel::compileAndMountApp,
                                onBootApp = viewModel::bootEmulatorApp,
                                onExecuteEmulatorCommand = viewModel::executeEmulatorCommand,
                                onReadHostMetric = viewModel::readHostMetric,
                                chatScriptFiles = state.chatScriptFiles,
                                chatScriptFacts = state.chatScriptFacts,
                                chatScriptTraces = state.chatScriptTraces,
                                chatScriptVariables = state.chatScriptVariables,
                                chatScriptRepoEntries = state.chatScriptRepoEntries,
                                chatScriptRepoPath = state.chatScriptRepoPath,
                                isFetchingChatScriptRepo = state.isFetchingChatScriptRepo,
                                onEvaluateChatScript = viewModel::evaluateChatScriptSandbox,
                                onSaveChatScript = viewModel::saveChatScriptFile,
                                onDeleteChatScript = viewModel::deleteChatScriptFile,
                                onResetChatScript = viewModel::resetChatScriptSession,
                                onBrowseChatScriptRepo = viewModel::browseChatScriptGitHubRepo,
                                onImportChatScriptRepoFile = viewModel::importChatScriptRepoFile,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (state.selectedTab != KarenNavTab.TERMINAL) {
                        AlwaysAvailableKarenBar(
                            state = state,
                            onTalkClick = onTalkClick,
                            onInputChange = viewModel::onCommandInputChanged,
                            onSubmitText = viewModel::submitTypedCommand,
                            onOpenFullChat = { viewModel.selectTab(KarenNavTab.TERMINAL) },
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        KarenSettingsSheet(
            settings = state.settings,
            moduleStates = state.moduleStates,
            availableVoices = state.availableVoices,
            onDismiss = { showSettings = false },
            onBrainModeChange = viewModel::setBrainMode,
            onAutoDownloadChange = viewModel::setAutoDownloadOnRequest,
            onDownloadModule = viewModel::downloadModule,
            onRemoveModule = viewModel::removeModule,
            onSarcasmChange = viewModel::setSarcasmLevel,
            onVoiceEnabledChange = viewModel::setVoiceEnabled,
            onHandsFreeChange = viewModel::setHandsFreeLoop,
            onPitchChange = viewModel::setVoicePitch,
            onRateChange = viewModel::setSpeechRate,
            onSelectVoiceId = viewModel::setSelectedVoiceId,
            onTestVoice = viewModel::testVoice,
            onProactiveBriefingsChange = toggleProactiveWithNotifications,
            onProactiveIntervalChange = viewModel::setProactiveIntervalMinutes,
        )
    }
}

@Composable
private fun KarenTerminalBody(
    isWide: Boolean,
    state: KarenUiState,
    hasAudioPermission: Boolean,
    showPermissionNotice: Boolean,
    onRequestPermission: () -> Unit,
    onTalkClick: () -> Unit,
    onHandsFreeToggle: () -> Unit,
    onInputChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onQuickProtocol: (String) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onDismissVoiceError: () -> Unit,
    onEyesGalleryClick: () -> Unit,
    onEyesCameraClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var monitorExpanded by remember { mutableStateOf(true) }

    if (isWide) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KarenCrtMonitor(
                    mood = state.mood,
                    audioLevel = state.audioLevel,
                    partialTranscript = state.partialTranscript,
                    activeSteps = state.activeSteps,
                    modifier = Modifier.weight(1f),
                )
                QuickProtocolRow(
                    onProtocolClick = onQuickProtocol,
                    onEyesGalleryClick = onEyesGalleryClick,
                    onEyesCameraClick = onEyesCameraClick,
                )
                CommandAndVoiceDock(
                    state = state,
                    hasAudioPermission = hasAudioPermission,
                    showPermissionNotice = showPermissionNotice,
                    onRequestPermission = onRequestPermission,
                    onTalkClick = onTalkClick,
                    onHandsFreeToggle = onHandsFreeToggle,
                    onInputChange = onInputChange,
                    onSubmitText = onSubmitText,
                    onDismissVoiceError = onDismissVoiceError,
                )
            }

            Surface(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                color = SteelChassis.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                TerminalFeed(
                    messages = state.messages,
                    activeSteps = state.activeSteps,
                    onExampleClick = onQuickProtocol,
                    onSpeakMessage = onSpeakMessage,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (monitorExpanded) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    KarenCrtMonitor(
                        mood = state.mood,
                        audioLevel = state.audioLevel,
                        partialTranscript = state.partialTranscript,
                        activeSteps = state.activeSteps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                    )
                    IconButton(
                        onClick = { monitorExpanded = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .testTag("collapse_crt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowUp,
                            contentDescription = "Minimize CRT avatar",
                            tint = PhosphorLime,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Surface(
                    onClick = { monitorExpanded = true },
                    shape = RoundedCornerShape(12.dp),
                    color = SteelChassis,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expand_crt_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "CRT: ${state.mood.label} • ChatScript + Neural Ready",
                            style = MaterialTheme.typography.labelMedium,
                            color = PhosphorLime,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Expand CRT avatar",
                            tint = PhosphorLime,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SteelChassis.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                TerminalFeed(
                    messages = state.messages,
                    activeSteps = state.activeSteps,
                    onExampleClick = onQuickProtocol,
                    onSpeakMessage = onSpeakMessage,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }
            QuickProtocolRow(
                onProtocolClick = onQuickProtocol,
                onEyesGalleryClick = onEyesGalleryClick,
                onEyesCameraClick = onEyesCameraClick,
            )
            CommandAndVoiceDock(
                state = state,
                hasAudioPermission = hasAudioPermission,
                showPermissionNotice = showPermissionNotice,
                onRequestPermission = onRequestPermission,
                onTalkClick = onTalkClick,
                onHandsFreeToggle = onHandsFreeToggle,
                onInputChange = onInputChange,
                onSubmitText = onSubmitText,
                onDismissVoiceError = onDismissVoiceError,
            )
        }
    }
}

@Composable
private fun KarenTopBar(
    brainMode: BrainMode,
    sarcasmTag: String,
    voiceEnabled: Boolean,
    hasMessages: Boolean,
    onToggleBrainMode: () -> Unit,
    onToggleVoice: () -> Unit,
    onClear: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHybrid = brainMode == BrainMode.HYBRID_LLM
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.unit_header_title),
                style = MaterialTheme.typography.headlineSmall,
                color = PhosphorLime,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                onClick = onToggleBrainMode,
                shape = RoundedCornerShape(8.dp),
                color = if (isHybrid) BioCyan.copy(alpha = 0.14f) else PhosphorLime.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, if (isHybrid) BioCyan.copy(alpha = 0.45f) else PhosphorLime.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("brain_mode_pill"),
            ) {
                Text(
                    text = if (isHybrid) "HYBRID (AUTOMATA + GEMINI) • $sarcasmTag" else "CHATSCRIPT + AUTOMATA (NO LLM) • $sarcasmTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHybrid) BioCyan else PhosphorLime,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleVoice,
                modifier = Modifier.testTag("voice_output_toggle_button"),
            ) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                    contentDescription = stringResource(R.string.voice_output_cd),
                    tint = if (voiceEnabled) PhosphorLime else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (hasMessages) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("clear_log_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.clear_log_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.settings_cd),
                    tint = PhosphorLime,
                )
            }
        }
    }
}

@Composable
private fun KarenBottomNavigation(
    selectedTab: KarenNavTab,
    onSelectTab: (KarenNavTab) -> Unit,
) {
    NavigationBar(
        containerColor = SteelChassis,
        windowInsets = WindowInsets.navigationBars,
    ) {
        KarenNavTab.entries.forEach { tab ->
            val icon = when (tab) {
                KarenNavTab.TERMINAL -> Icons.Outlined.MonitorHeart
                KarenNavTab.PROJECTS -> Icons.Outlined.RocketLaunch
                KarenNavTab.SWARM -> Icons.Outlined.Hub
                KarenNavTab.INGEST -> Icons.Outlined.Input
                KarenNavTab.LAB -> Icons.Outlined.Terminal
            }
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = OceanicVoid,
                    selectedTextColor = PhosphorLime,
                    indicatorColor = PhosphorLime,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun KarenSideNavigationRail(
    selectedTab: KarenNavTab,
    onSelectTab: (KarenNavTab) -> Unit,
) {
    NavigationRail(containerColor = SteelChassis) {
        KarenNavTab.entries.forEach { tab ->
            val icon = when (tab) {
                KarenNavTab.TERMINAL -> Icons.Outlined.MonitorHeart
                KarenNavTab.PROJECTS -> Icons.Outlined.RocketLaunch
                KarenNavTab.SWARM -> Icons.Outlined.Hub
                KarenNavTab.INGEST -> Icons.Outlined.Input
                KarenNavTab.LAB -> Icons.Outlined.Terminal
            }
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = OceanicVoid,
                    selectedTextColor = PhosphorLime,
                    indicatorColor = PhosphorLime,
                ),
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun QuickProtocolRow(
    onProtocolClick: (String) -> Unit,
    onEyesGalleryClick: () -> Unit,
    onEyesCameraClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = false,
            onClick = onEyesCameraClick,
            label = { Text("Eyes: Camera", style = MaterialTheme.typography.labelMedium) },
            leadingIcon = { Icon(Icons.Outlined.CameraAlt, null, tint = SarcasticAmber, modifier = Modifier.size(16.dp)) },
            colors = FilterChipDefaults.filterChipColors(containerColor = SteelElevated),
            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = false, borderColor = BorderSubtle),
            modifier = Modifier.testTag("eyes_camera_chip"),
        )
        FilterChip(
            selected = false,
            onClick = onEyesGalleryClick,
            label = { Text("Eyes: Photo", style = MaterialTheme.typography.labelMedium) },
            leadingIcon = { Icon(Icons.Outlined.ImageSearch, null, tint = SarcasticAmber, modifier = Modifier.size(16.dp)) },
            colors = FilterChipDefaults.filterChipColors(containerColor = SteelElevated),
            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = false, borderColor = BorderSubtle),
            modifier = Modifier.testTag("eyes_photo_chip"),
        )
        val protocols = listOf(
            Triple("Hey Karen", Icons.Outlined.ChatBubbleOutline, "Hey Karen, how are you?"),
            Triple("Project Alert", Icons.Outlined.RocketLaunch, "Check my projects"),
            Triple("What Remember?", Icons.Outlined.Psychology, "What do you remember?"),
            Triple("Roast Me", Icons.Outlined.Bolt, "Roast me"),
            Triple("Live RAG", Icons.Outlined.Public, "Live rag decentralized multi-agent ontology"),
            Triple("Train NN", Icons.Outlined.Psychology, "Train neural net"),
            Triple("Run Project", Icons.Outlined.RocketLaunch, "Run project"),
            Triple("Swarm Audit", Icons.Outlined.Hub, "Run swarm audit"),
            Triple("Synthesize", Icons.Outlined.AutoAwesome, "Synthesize missing pieces"),
            Triple("Optimize", Icons.Outlined.Speed, "Optimize all automata"),
            Triple("Assemble", Icons.Outlined.Build, "Assemble You-N-I-Verse"),
            Triple(stringResource(R.string.diagnostics_chip), Icons.Outlined.MonitorHeart, "Run system diagnostics"),
            Triple("Linux Audit", Icons.Outlined.Terminal, "Linux sh /home/karen/sys_audit.sh"),
            Triple(stringResource(R.string.flashlight_chip), Icons.Outlined.FlashlightOn, "Toggle flashlight"),
            Triple(stringResource(R.string.timer_chip), Icons.Outlined.Timer, "Set a timer for 5 minutes"),
            Triple(stringResource(R.string.night_protocol_chip), Icons.Outlined.Nightlight, "Night Protocol"),
            Triple("MCP Check", Icons.Outlined.Bolt, "MCP diagnostics"),
        )
        protocols.forEach { (label, icon, command) ->
            FilterChip(
                selected = false,
                onClick = { onProtocolClick(command) },
                label = { Text(text = label, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(icon, null, tint = BioCyan, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SteelElevated,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = BorderSubtle,
                ),
                modifier = Modifier.testTag("protocol_chip_${label.lowercase().replace(' ', '_')}"),
            )
        }
    }
}

@Composable
private fun CommandAndVoiceDock(
    state: KarenUiState,
    hasAudioPermission: Boolean,
    showPermissionNotice: Boolean,
    onRequestPermission: () -> Unit,
    onTalkClick: () -> Unit,
    onHandsFreeToggle: () -> Unit,
    onInputChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onDismissVoiceError: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.isListening) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mic_scale",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = showPermissionNotice && !hasAudioPermission) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CriticalCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CriticalCoral.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.mic_permission_needed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRequestPermission) {
                        Text(stringResource(R.string.grant_mic_permission), color = PhosphorLime)
                    }
                }
            }
        }

        AnimatedVisibility(visible = state.voiceError != null) {
            state.voiceError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SarcasticAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = SarcasticAmber,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissVoiceError) {
                            Text("OK", color = SarcasticAmber)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onTalkClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        state.isListening -> BioCyan
                        state.isSpeaking -> CriticalCoral
                        else -> PhosphorLime
                    },
                    contentColor = OceanicVoid,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .scale(micScale)
                    .testTag("talk_to_karen_button"),
            ) {
                Icon(
                    imageVector = when {
                        state.isListening -> Icons.Filled.GraphicEq
                        state.isSpeaking -> Icons.Filled.Stop
                        else -> Icons.Filled.Mic
                    },
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        state.isListening -> stringResource(R.string.mic_button_listening)
                        state.isSpeaking -> "Mute Karen"
                        else -> stringResource(R.string.mic_button_talk)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Surface(
                onClick = onHandsFreeToggle,
                shape = RoundedCornerShape(16.dp),
                color = if (state.settings.handsFreeLoop) BioCyan.copy(alpha = 0.2f) else SteelElevated,
                border = BorderStroke(
                    1.dp,
                    if (state.settings.handsFreeLoop) BioCyan else BorderSubtle,
                ),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("hands_free_toggle_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Hearing,
                        contentDescription = stringResource(R.string.hands_free_label),
                        tint = if (state.settings.handsFreeLoop) BioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.hands_free_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.settings.handsFreeLoop) BioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.commandInput,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.command_input_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSubmitText() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SteelChassis,
                    unfocusedContainerColor = SteelChassis,
                    focusedBorderColor = PhosphorLime,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = PhosphorLime,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_text_input"),
            )

            Surface(
                onClick = onSubmitText,
                enabled = state.commandInput.isNotBlank(),
                shape = CircleShape,
                color = if (state.commandInput.isNotBlank()) PhosphorLime else SteelElevated,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("send_command_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.send_command_cd),
                        tint = if (state.commandInput.isNotBlank()) OceanicVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlwaysAvailableKarenBar(
    state: KarenUiState,
    onTalkClick: () -> Unit,
    onInputChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onOpenFullChat: () -> Unit,
) {
    val latestKarenReply = state.messages.lastOrNull { it.sender == com.example.model.MessageSender.KAREN }?.text
    Surface(
        color = SteelChassis,
        border = BorderStroke(1.dp, PhosphorLime.copy(alpha = 0.35f)),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("persistent_karen_chat_bar"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!latestKarenReply.isNullOrBlank()) {
                Surface(
                    onClick = onOpenFullChat,
                    shape = RoundedCornerShape(10.dp),
                    color = SteelElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_full_chat_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Open full Karen chat log",
                            tint = PhosphorLime,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "KAREN: $latestKarenReply",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onTalkClick,
                    shape = CircleShape,
                    color = when {
                        state.isListening -> BioCyan
                        state.isSpeaking -> CriticalCoral
                        else -> PhosphorLime
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_talk_karen_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                state.isListening -> Icons.Filled.GraphicEq
                                state.isSpeaking -> Icons.Filled.Stop
                                else -> Icons.Filled.Mic
                            },
                            contentDescription = stringResource(R.string.mic_button_talk),
                            tint = OceanicVoid,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = state.commandInput,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = "Chat with Karen anywhere…",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmitText() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SteelElevated,
                        unfocusedContainerColor = SteelElevated,
                        focusedBorderColor = PhosphorLime,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = PhosphorLime,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mini_chat_text_input"),
                )

                Surface(
                    onClick = onSubmitText,
                    enabled = state.commandInput.isNotBlank(),
                    shape = CircleShape,
                    color = if (state.commandInput.isNotBlank()) PhosphorLime else SteelElevated,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_chat_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.send_command_cd),
                            tint = if (state.commandInput.isNotBlank()) OceanicVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
