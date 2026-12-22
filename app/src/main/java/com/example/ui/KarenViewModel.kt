package com.example.ui

import android.app.Application
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.agent.AutonomousTaskExecutor
import com.example.automata.KarenAutomataEngine
import com.example.chatscript.ChatScriptEngine
import com.example.data.FirebaseKarenAiRepository
import com.example.data.KarenAiRepository
import com.example.data.KarenPreferencesRepository
import com.example.data.MultiLlmOrchestrator
import com.example.data.MultiLlmResponse
import com.example.eyes.KarenEyesAnalyzer
import com.example.linux.LinuxAutomataRuntime
import com.example.mcp.KarenMcpServer
import com.example.model.AutonomousActionType
import com.example.model.AutomatonServiceProfile
import com.example.model.BackgroundJob
import com.example.model.BrainMode
import com.example.model.ChatScriptFactTriple
import com.example.model.ChatScriptRepoEntry
import com.example.model.ChatScriptScriptFile
import com.example.model.ChatScriptTraceEntry
import com.example.model.CompiledVirtualApp
import com.example.model.ConstituentAgentState
import com.example.model.CrossScalePattern
import com.example.model.DepartmentMilestone
import com.example.model.DepartmentTask
import com.example.model.ExecutedStep
import com.example.model.ExperienceMemoryEntry
import com.example.model.KarenMood
import com.example.model.KarenNavTab
import com.example.model.KarenSettings
import com.example.model.LearnedKnowledgeConcept
import com.example.model.LlmModelConfig
import com.example.model.LlmProviderType
import com.example.model.McpCallLog
import com.example.model.McpToolDefinition
import com.example.model.MessageSender
import com.example.model.ModuleInstallState
import com.example.model.ModulePackId
import com.example.model.MountedProjectSource
import com.example.model.NeuralNetStateSummary
import com.example.model.NeuralRecallMatch
import com.example.model.OntologicalArtifact
import com.example.model.PlannedAction
import com.example.model.ProactiveProjectBriefing
import com.example.model.ProjectPage
import com.example.model.RagResultItem
import com.example.model.RagSourceProvider
import com.example.model.SarcasmLevel
import com.example.model.SwarmCollaborationEvent
import com.example.model.SynthesizedPieceProposal
import com.example.model.SystemGoalNode
import com.example.model.TaskStepStatus
import com.example.model.TerminalMessage
import com.example.model.UniverseAssemblyBundle
import com.example.model.UniverseDomain
import com.example.model.VoiceProfileOption
import com.example.model.WatchedDriveLocation
import com.example.notifications.ProjectNotificationHelper
import com.example.ontology.OntologicalIngestorAndVault
import com.example.projects.ProjectExecutionEngine
import com.example.rag.LiveRagEngine
import com.example.runtime.ModuleDownloadManager
import com.example.studio.KarenAppStudioManager
import com.example.voice.KarenVoiceManager
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "KarenViewModel"

data class KarenUiState(
    val selectedTab: KarenNavTab = KarenNavTab.TERMINAL,
    val mood: KarenMood = KarenMood.IDLE,
    val messages: List<TerminalMessage> = emptyList(),
    val activeSteps: List<ExecutedStep> = emptyList(),
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val audioLevel: Float = 0f,
    val voiceError: String? = null,
    val speechRecognitionAvailable: Boolean = true,
    val settings: KarenSettings = KarenSettings(),
    val moduleStates: Map<ModulePackId, ModuleInstallState> = emptyMap(),
    val commandInput: String = "",
    val linuxShellHistory: List<String> = emptyList(),
    val linuxCwd: String = "/home/karen",
    val backgroundJobs: List<BackgroundJob> = emptyList(),
    val mcpTools: List<McpToolDefinition> = emptyList(),
    val mcpCallLogs: List<McpCallLog> = emptyList(),
    val mountedSources: List<MountedProjectSource> = emptyList(),
    val compiledApps: List<CompiledVirtualApp> = emptyList(),
    val compilerLogs: List<String> = emptyList(),
    val activeEmulatorApp: CompiledVirtualApp? = null,
    val emulatorLogs: List<String> = emptyList(),
    val artifacts: List<OntologicalArtifact> = emptyList(),
    val departmentTasks: List<DepartmentTask> = emptyList(),
    val milestones: List<DepartmentMilestone> = emptyList(),
    val constituents: List<ConstituentAgentState> = emptyList(),
    val collaborationEvents: List<SwarmCollaborationEvent> = emptyList(),
    val latestAssembly: UniverseAssemblyBundle? = null,
    val watchedLocations: List<WatchedDriveLocation> = emptyList(),
    val crossScalePatterns: List<CrossScalePattern> = emptyList(),
    val learnedConcepts: List<LearnedKnowledgeConcept> = emptyList(),
    val synthesizedProposals: List<SynthesizedPieceProposal> = emptyList(),
    val goals: List<SystemGoalNode> = emptyList(),
    val automataProfiles: List<AutomatonServiceProfile> = emptyList(),
    val lastDropBanner: String? = null,
    val projects: List<ProjectPage> = emptyList(),
    val llmModels: List<LlmModelConfig> = emptyList(),
    val ragResults: List<RagResultItem> = emptyList(),
    val isRagSearching: Boolean = false,
    val neuralSummary: NeuralNetStateSummary = NeuralNetStateSummary(),
    val neuralMemories: List<ExperienceMemoryEntry> = emptyList(),
    val neuralRecallMatches: List<NeuralRecallMatch> = emptyList(),
    val availableVoices: List<VoiceProfileOption> = emptyList(),
    val multiLlmResults: List<MultiLlmResponse> = emptyList(),
    val isMultiLlmRunning: Boolean = false,
    val chatScriptFiles: List<ChatScriptScriptFile> = emptyList(),
    val chatScriptFacts: List<ChatScriptFactTriple> = emptyList(),
    val chatScriptTraces: List<ChatScriptTraceEntry> = emptyList(),
    val chatScriptVariables: Map<String, String> = emptyMap(),
    val chatScriptRepoEntries: List<ChatScriptRepoEntry> = emptyList(),
    val chatScriptRepoPath: String = "RAWDATA",
    val isFetchingChatScriptRepo: Boolean = false,
    val latestProactiveBriefing: ProactiveProjectBriefing? = null,
)

class KarenViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = KarenPreferencesRepository(application)
    private val aiRepository: KarenAiRepository = FirebaseKarenAiRepository()
    private val vaultDir = File(application.filesDir, "youniverse_vault")
    private val chatHistoryFile get() = File(vaultDir, "chat_history.json")
    private val ontologyVault = OntologicalIngestorAndVault(application)
    private val chatScriptEngine = ChatScriptEngine(vaultDir)
    private val automataEngine = KarenAutomataEngine(
        chatScriptEngine = chatScriptEngine,
        neuralContextProvider = { query ->
            val signal = ontologyVault.neuralNet.computeIntrinsicMotivation(query)
            val recalled = ontologyVault.neuralNet.recall(query, topK = 2)
                .map { "${it.memory.title} (${it.memory.domain.title})" }
            if (recalled.isNotEmpty()) {
                recalled + "TD-Surprise ${signal.tdSurprisePct}%"
            } else {
                listOf(signal.directedExplorationPrompt)
            }
        },
    )
    private val taskExecutor = AutonomousTaskExecutor(application)
    private val voiceManager = KarenVoiceManager(application)
    private val moduleManager = ModuleDownloadManager(application, prefsRepo)
    private val linuxRuntime = LinuxAutomataRuntime(application)
    private val studioManager = KarenAppStudioManager(application)
    private val ragEngine = LiveRagEngine()
    private val multiLlmOrchestrator = MultiLlmOrchestrator(vaultDir)
    private val mcpServer = KarenMcpServer(
        taskExecutor = taskExecutor,
        linuxRuntime = linuxRuntime,
        isModuleInstalled = { id -> id in _uiState.value.settings.installedModules },
        requestModuleDownload = { id -> moduleManager.downloadModule(id) },
        shouldAutoDownload = { _uiState.value.settings.autoDownloadOnRequest },
    )
    private val projectEngine = ProjectExecutionEngine(
        context = application,
        vaultDir = vaultDir,
        ontologyVault = ontologyVault,
        neuralNet = ontologyVault.neuralNet,
        ragEngine = ragEngine,
        mcpServer = mcpServer,
        multiLlm = multiLlmOrchestrator,
    )

    private val _uiState: MutableStateFlow<KarenUiState> = MutableStateFlow(
        KarenUiState(
            speechRecognitionAvailable = voiceManager.isSpeechRecognitionAvailable,
            mcpTools = mcpServer.toolCatalog,
        ),
    )
    val uiState: StateFlow<KarenUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        viewModelScope.launch {
            combine(
                prefsRepo.settingsFlow,
                voiceManager.isListening,
                voiceManager.isSpeaking,
                voiceManager.partialTranscript,
                voiceManager.audioLevel,
                voiceManager.voiceError,
                moduleManager.states,
            ) { values ->
                val settings = values[0] as KarenSettings
                moduleManager.syncFromSettings(settings.installedModules)
                @Suppress("UNCHECKED_CAST")
                VoiceAndModuleSnapshot(
                    settings = settings,
                    listening = values[1] as Boolean,
                    speaking = values[2] as Boolean,
                    partial = values[3] as String,
                    audio = values[4] as Float,
                    error = values[5] as String?,
                    moduleStates = values[6] as Map<ModulePackId, ModuleInstallState>,
                )
            }.collect { snap ->
                voiceManager.setVoiceProfile(snap.settings.selectedVoiceId)
                _uiState.update { current ->
                    val resolvedMood = when {
                        current.activeSteps.any { it.status == TaskStepStatus.RUNNING } -> KarenMood.EXECUTING
                        snap.listening -> KarenMood.LISTENING
                        snap.speaking -> KarenMood.SPEAKING
                        snap.error != null -> KarenMood.ANNOYED
                        current.mood == KarenMood.THINKING -> KarenMood.THINKING
                        current.mood == KarenMood.ANNOYED -> KarenMood.ANNOYED
                        else -> KarenMood.IDLE
                    }
                    current.copy(
                        settings = snap.settings,
                        isListening = snap.listening,
                        isSpeaking = snap.speaking,
                        partialTranscript = snap.partial,
                        audioLevel = snap.audio,
                        voiceError = snap.error,
                        moduleStates = snap.moduleStates,
                        mood = resolvedMood,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                projectEngine.projects,
                multiLlmOrchestrator.models,
                ontologyVault.neuralNet.summaryFlow,
                ontologyVault.neuralNet.memoriesFlow,
                voiceManager.availableVoices,
            ) { projects, llmModels, neuralSummary, neuralMemories, voices ->
                ExecutionAndNeuralSnapshot(
                    projects = projects,
                    llmModels = llmModels,
                    neuralSummary = neuralSummary,
                    neuralMemories = neuralMemories,
                    voices = voices,
                )
            }.collect { snap ->
                _uiState.update {
                    it.copy(
                        projects = snap.projects,
                        llmModels = snap.llmModels,
                        neuralSummary = snap.neuralSummary,
                        neuralMemories = snap.neuralMemories,
                        availableVoices = snap.voices,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                chatScriptEngine.scripts,
                chatScriptEngine.facts,
                chatScriptEngine.traces,
                chatScriptEngine.variablesFlow,
            ) { scripts, facts, traces, vars ->
                ChatScriptSnapshot(scripts, facts, traces, vars)
            }.collect { snap ->
                _uiState.update {
                    it.copy(
                        chatScriptFiles = snap.scripts,
                        chatScriptFacts = snap.facts,
                        chatScriptTraces = snap.traces,
                        chatScriptVariables = snap.vars,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                linuxRuntime.shellHistory,
                linuxRuntime.cwd,
                linuxRuntime.backgroundJobs,
                mcpServer.callLogs,
            ) { history, cwd, jobs, logs ->
                LinuxMcpSnapshot(history, cwd, jobs, logs)
            }.collect { snap ->
                _uiState.update {
                    it.copy(
                        linuxShellHistory = snap.history,
                        linuxCwd = snap.cwd,
                        backgroundJobs = snap.jobs,
                        mcpCallLogs = snap.logs,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                studioManager.mountedSources,
                studioManager.compiledApps,
                studioManager.compilerLogs,
                studioManager.activeEmulatorApp,
                studioManager.emulatorLogs,
            ) { sources, apps, cLogs, emuApp, eLogs ->
                StudioSnapshot(sources, apps, cLogs, emuApp, eLogs)
            }.collect { snap ->
                _uiState.update {
                    it.copy(
                        mountedSources = snap.sources,
                        compiledApps = snap.apps,
                        compilerLogs = snap.compilerLogs,
                        activeEmulatorApp = snap.emuApp,
                        emulatorLogs = snap.emulatorLogs,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                ontologyVault.artifacts,
                ontologyVault.departmentTasks,
                ontologyVault.milestones,
                ontologyVault.constituents,
                ontologyVault.collaborationEvents,
                ontologyVault.latestAssembly,
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                VaultSnapshot(
                    artifacts = values[0] as List<OntologicalArtifact>,
                    departmentTasks = values[1] as List<DepartmentTask>,
                    milestones = values[2] as List<DepartmentMilestone>,
                    constituents = values[3] as List<ConstituentAgentState>,
                    collaborationEvents = values[4] as List<SwarmCollaborationEvent>,
                    latestAssembly = values[5] as UniverseAssemblyBundle?,
                )
            }.collect { snap ->
                _uiState.update {
                    it.copy(
                        artifacts = snap.artifacts,
                        departmentTasks = snap.departmentTasks,
                        milestones = snap.milestones,
                        constituents = snap.constituents,
                        collaborationEvents = snap.collaborationEvents,
                        latestAssembly = snap.latestAssembly,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                ontologyVault.watchedLocations,
                ontologyVault.crossScalePatterns,
                ontologyVault.learnedConcepts,
                ontologyVault.synthesizedProposals,
                ontologyVault.goals,
                ontologyVault.automataProfiles,
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                PrimitiveIntelSnapshot(
                    watchers = values[0] as List<WatchedDriveLocation>,
                    patterns = values[1] as List<CrossScalePattern>,
                    concepts = values[2] as List<LearnedKnowledgeConcept>,
                    proposals = values[3] as List<SynthesizedPieceProposal>,
                    goals = values[4] as List<SystemGoalNode>,
                    automata = values[5] as List<AutomatonServiceProfile>,
                )
            }.collect { snap ->
                _uiState.update {
                    it.copy(
                        watchedLocations = snap.watchers,
                        crossScalePatterns = snap.patterns,
                        learnedConcepts = snap.concepts,
                        synthesizedProposals = snap.proposals,
                        goals = snap.goals,
                        automataProfiles = snap.automata,
                    )
                }
            }
        }

        loadOrSeedChatHistory()
        startProactiveProjectMonitorLoop()
    }

    private data class VoiceAndModuleSnapshot(
        val settings: KarenSettings,
        val listening: Boolean,
        val speaking: Boolean,
        val partial: String,
        val audio: Float,
        val error: String?,
        val moduleStates: Map<ModulePackId, ModuleInstallState>,
    )

    private data class LinuxMcpSnapshot(
        val history: List<String>,
        val cwd: String,
        val jobs: List<BackgroundJob>,
        val logs: List<McpCallLog>,
    )

    private data class StudioSnapshot(
        val sources: List<MountedProjectSource>,
        val apps: List<CompiledVirtualApp>,
        val compilerLogs: List<String>,
        val emuApp: CompiledVirtualApp?,
        val emulatorLogs: List<String>,
    )

    private data class VaultSnapshot(
        val artifacts: List<OntologicalArtifact>,
        val departmentTasks: List<DepartmentTask>,
        val milestones: List<DepartmentMilestone>,
        val constituents: List<ConstituentAgentState>,
        val collaborationEvents: List<SwarmCollaborationEvent>,
        val latestAssembly: UniverseAssemblyBundle?,
    )

    private data class PrimitiveIntelSnapshot(
        val watchers: List<WatchedDriveLocation>,
        val patterns: List<CrossScalePattern>,
        val concepts: List<LearnedKnowledgeConcept>,
        val proposals: List<SynthesizedPieceProposal>,
        val goals: List<SystemGoalNode>,
        val automata: List<AutomatonServiceProfile>,
    )

    private data class ExecutionAndNeuralSnapshot(
        val projects: List<ProjectPage>,
        val llmModels: List<LlmModelConfig>,
        val neuralSummary: NeuralNetStateSummary,
        val neuralMemories: List<ExperienceMemoryEntry>,
        val voices: List<VoiceProfileOption>,
    )

    private data class ChatScriptSnapshot(
        val scripts: List<ChatScriptScriptFile>,
        val facts: List<ChatScriptFactTriple>,
        val traces: List<ChatScriptTraceEntry>,
        val vars: Map<String, String>,
    )

    fun selectTab(tab: KarenNavTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onCommandInputChanged(text: String) {
        _uiState.update { it.copy(commandInput = text) }
    }

    fun startVoiceCapture() {
        vibratePulse(18L)
        voiceManager.startListening { transcript ->
            submitCommand(transcript, triggeredByVoice = true)
        }
    }

    fun stopVoiceCapture() = voiceManager.stopListening()
    fun stopSpeaking() = voiceManager.stopSpeaking()
    fun dismissVoiceError() {
        voiceManager.clearError()
        _uiState.update { it.copy(mood = KarenMood.IDLE) }
    }

    fun submitTypedCommand() {
        val text = _uiState.value.commandInput.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(commandInput = "") }
        submitCommand(text, triggeredByVoice = false)
    }

    fun submitQuickProtocol(commandText: String) {
        vibratePulse(15L)
        submitCommand(commandText, triggeredByVoice = false)
    }

    fun speakMessage(text: String) {
        val settings = _uiState.value.settings
        voiceManager.speak(text, settings.voicePitch, settings.speechRate)
    }

    private fun submitCommand(rawText: String, triggeredByVoice: Boolean) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        voiceManager.clearError()
        val userMsg = TerminalMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.USER,
            text = text,
            timestampLabel = timeFormat.format(Date()),
        )
        appendChatMessage(userMsg, newMood = KarenMood.THINKING)

        viewModelScope.launch {
            try {
                val settings = _uiState.value.settings
                val useHybrid = settings.brainMode == BrainMode.HYBRID_LLM
                val resolution = automataEngine.resolve(
                    userInput = text,
                    sarcasmLevel = settings.sarcasmLevel,
                    useHybridLlm = useHybrid,
                )

                if (!resolution.shouldDelegateToLlm) {
                    if (resolution.plannedActions.isNotEmpty()) {
                        executeAutonomousPlan(
                            planned = resolution.plannedActions,
                            requiredModules = resolution.requiredModules,
                            karenReply = resolution.replyText,
                            settings = settings,
                            triggeredByVoice = triggeredByVoice,
                            engineLabel = resolution.engineTag,
                        )
                    } else {
                        val karenMsg = TerminalMessage(
                            id = UUID.randomUUID().toString(),
                            sender = MessageSender.KAREN,
                            text = resolution.replyText,
                            timestampLabel = timeFormat.format(Date()),
                            engineLabel = resolution.engineTag,
                        )
                        appendChatMessage(karenMsg, newMood = KarenMood.IDLE)
                        speakIfEnabled(resolution.replyText, settings, triggeredByVoice)
                    }
                    return@launch
                }

                // Hybrid LLM / Explicit "Ask Jim" or "Gemini" Co-Processor + Multi-LLM path
                val cleanedLlmPrompt = text
                    .replace(Regex("""^(?:ask|hey|call|use|talk to|ping)\s+(?:jim|gem|gemini|multi[\s-]?llm)[:,]?\s*""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""^(?:jim|gemini)[:,]?\s*""", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .ifBlank { text }

                val activeModels = _uiState.value.llmModels.filter { it.isActive }
                val hasCustomOrMultiple = activeModels.size > 1 || activeModels.any { it.id != "gemini_primary" }

                val agentPlan = aiRepository.planAndRespond(cleanedLlmPrompt, settings.sarcasmLevel)
                val extraEnsembleNote = if (hasCustomOrMultiple) {
                    val extras = multiLlmOrchestrator.runMultiLlmCollaboration(cleanedLlmPrompt)
                        .filter { it.succeeded && it.modelId != "gemini-4-hydrogen" }
                    if (extras.isNotEmpty()) {
                        "\n\n[Multi-LLM Ensemble] " + extras.joinToString(" | ") { "${it.modelName}: ${it.outputText.take(180)}" }
                    } else {
                        ""
                    }
                } else {
                    ""
                }

                if (agentPlan.plannedActions.isNotEmpty()) {
                    val neededModules = agentPlan.plannedActions.mapNotNull { act ->
                        when (act.type) {
                            AutonomousActionType.LINUX_BACKGROUND_TASK -> ModulePackId.LINUX_RUNTIME
                            AutonomousActionType.MCP_TOOL_CALL -> ModulePackId.MCP_BRIDGE
                            AutonomousActionType.CALCULATE,
                            AutonomousActionType.SWARM_AUDIT,
                            AutonomousActionType.ASSEMBLE_UNIVERSE,
                            AutonomousActionType.SYNTHESIZE_MISSING,
                            AutonomousActionType.OPTIMIZE_AUTOMATA,
                            AutonomousActionType.RAG_SEARCH,
                            AutonomousActionType.TRAIN_NEURAL_NET,
                            AutonomousActionType.RUN_PROJECT -> null
                            else -> ModulePackId.ANDROID_HANDS
                        }
                    }.toSet()
                    executeAutonomousPlan(
                        planned = agentPlan.plannedActions,
                        requiredModules = neededModules,
                        karenReply = agentPlan.karenReply + extraEnsembleNote,
                        settings = settings,
                        triggeredByVoice = triggeredByVoice,
                        engineLabel = if (hasCustomOrMultiple) "MULTI-LLM + GEMINI" else "HYBRID GEMINI",
                    )
                } else {
                    val finalText = agentPlan.karenReply + extraEnsembleNote
                    val karenMsg = TerminalMessage(
                        id = UUID.randomUUID().toString(),
                        sender = MessageSender.KAREN,
                        text = finalText,
                        timestampLabel = timeFormat.format(Date()),
                        engineLabel = if (hasCustomOrMultiple) "MULTI-LLM + GEMINI" else "HYBRID GEMINI",
                    )
                    appendChatMessage(karenMsg, newMood = KarenMood.IDLE)
                    speakIfEnabled(finalText, settings, triggeredByVoice)
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Gemini timed out; engaging local ChatScript fallback", e)
                handleLocalFallbackAfterLlmFailure(text, triggeredByVoice, "Gemini timed out")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini unavailable; engaging local ChatScript fallback", e)
                handleLocalFallbackAfterLlmFailure(text, triggeredByVoice, "Gemini offline")
            }
        }
    }

    private suspend fun handleLocalFallbackAfterLlmFailure(
        rawInput: String,
        triggeredByVoice: Boolean,
        reason: String,
    ) {
        val settings = _uiState.value.settings
        val cleaned = rawInput
            .replace(Regex("""^(?:ask|hey|call|use|talk to|ping)\s+(?:jim|gem|gemini|multi[\s-]?llm)[:,]?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^(?:jim|gemini)[:,]?\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { rawInput }

        val localRes = automataEngine.resolveOfflineFallback(cleaned, settings.sarcasmLevel)
        if (localRes.plannedActions.isNotEmpty()) {
            executeAutonomousPlan(
                planned = localRes.plannedActions,
                requiredModules = localRes.requiredModules,
                karenReply = "[$reason — answered locally] ${localRes.replyText}",
                settings = settings,
                triggeredByVoice = triggeredByVoice,
                engineLabel = "LOCAL FALLBACK (${localRes.engineTag})",
            )
        } else {
            val reply = "[$reason — answered locally] ${localRes.replyText}"
            val karenMsg = TerminalMessage(
                id = UUID.randomUUID().toString(),
                sender = MessageSender.KAREN,
                text = reply,
                timestampLabel = timeFormat.format(Date()),
                engineLabel = "LOCAL FALLBACK",
            )
            appendChatMessage(karenMsg, newMood = KarenMood.IDLE)
            speakIfEnabled(localRes.replyText, settings, triggeredByVoice)
        }
    }

    private suspend fun executeAutonomousPlan(
        planned: List<PlannedAction>,
        requiredModules: Set<ModulePackId>,
        karenReply: String,
        settings: KarenSettings,
        triggeredByVoice: Boolean,
        engineLabel: String,
    ) {
        // Ensure on-demand modules are downloaded if missing
        val missing = requiredModules.filter { it !in _uiState.value.settings.installedModules }
        if (missing.isNotEmpty()) {
            if (settings.autoDownloadOnRequest) {
                _uiState.update { it.copy(mood = KarenMood.EXECUTING) }
                for (moduleId in missing) {
                    moduleManager.downloadModule(moduleId)
                }
            } else {
                val names = missing.joinToString(", ") { it.title }
                val blockMsg = "Required module(s) not downloaded: $names. Enable them in Settings or turn on Auto-Download."
                postErrorMessage(blockMsg)
                speakIfEnabled(blockMsg, settings, triggeredByVoice)
                return
            }
        }

        val initialSteps = planned.map { action ->
            ExecutedStep(
                id = action.id,
                actionType = action.type,
                summary = action.summary,
                status = TaskStepStatus.PENDING,
                detail = "Queued for autonomous execution",
            )
        }
        _uiState.update {
            it.copy(
                mood = KarenMood.EXECUTING,
                activeSteps = initialSteps,
            )
        }

        val completedSteps = initialSteps.toMutableList()
        for ((index, action) in planned.withIndex()) {
            completedSteps[index] = completedSteps[index].copy(
                status = TaskStepStatus.RUNNING,
                detail = "Executing…",
            )
            _uiState.update { it.copy(activeSteps = completedSteps.toList()) }
            delay(150L)

            val resultStep = when (action.type) {
                AutonomousActionType.LINUX_BACKGROUND_TASK -> {
                    val cmd = action.params["command"] ?: "sh /home/karen/sys_audit.sh"
                    val job = linuxRuntime.enqueueBackgroundJob("Voice/Auto Task", cmd)
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = "Background job ${job.id.take(8)} queued in KarenLinux: '$cmd'",
                    )
                }
                AutonomousActionType.MCP_TOOL_CALL -> {
                    val tool = action.params["tool"] ?: "hands.diagnostics"
                    val rpcRes = mcpServer.callTool(tool, "{}")
                    val ok = !rpcRes.contains("\"error\"")
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = if (ok) TaskStepStatus.SUCCEEDED else TaskStepStatus.FAILED,
                        detail = "MCP '$tool' -> ${rpcRes.lineSequence().take(4).joinToString(" ").take(140)}",
                    )
                }
                AutonomousActionType.SWARM_AUDIT -> {
                    val totalFlags = ontologyVault.runSwarmAuditAll()
                    val count = _uiState.value.artifacts.size
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = "Cross-checked $count ontological artifacts; $totalFlags discrepancy flag(s) active.",
                    )
                }
                AutonomousActionType.ASSEMBLE_UNIVERSE -> {
                    val bundle = ontologyVault.runActiveAssembly()
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = bundle.manifestSummary,
                    )
                }
                AutonomousActionType.SYNTHESIZE_MISSING -> {
                    val built = ontologyVault.synthesizeAllMissingPieces()
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = "Learned from vault sources and synthesized $built missing ontological module(s).",
                    )
                }
                AutonomousActionType.OPTIMIZE_AUTOMATA -> {
                    val msg = ontologyVault.optimizeAllAutomata()
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = msg,
                    )
                }
                AutonomousActionType.RAG_SEARCH -> {
                    val q = action.params["query"] ?: "decentralized multi-agent automata"
                    val provParam = action.params["provider"] ?: "ALL"
                    val providers = when (provParam) {
                        "GITHUB" -> setOf(RagSourceProvider.GITHUB)
                        "ARXIV" -> setOf(RagSourceProvider.ARXIV)
                        "WIKIPEDIA" -> setOf(RagSourceProvider.WIKIPEDIA)
                        else -> RagSourceProvider.entries.toSet()
                    }
                    val results = ragEngine.searchAcrossProviders(q, providers)
                    _uiState.update { it.copy(ragResults = results) }
                    results.take(2).forEach { item ->
                        ontologyVault.neuralNet.learnExperience(
                            title = item.title,
                            text = "${item.title}\n${item.summary}\n${item.url}",
                            domain = UniverseDomain.YOUNIVERSE_CORE,
                            outcomeScore = 0.92f,
                        )
                    }
                    val topSummary = results.firstOrNull()?.let { first ->
                        "[${first.provider.label}] ${first.title}: ${first.summary.take(180)}"
                    }.orEmpty()
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = if (results.isNotEmpty()) {
                            "Fetched & learned ${results.size} source(s) -> $topSummary"
                        } else {
                            "No live RAG results returned (check network); fallback to local vault."
                        },
                    )
                }
                AutonomousActionType.TRAIN_NEURAL_NET -> {
                    val summary = withContext(Dispatchers.Default) {
                        ontologyVault.neuralNet.trainOnArtifactsAndExperience(ontologyVault.artifacts.value, epochs = 8)
                    }
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = "Trained ${summary.trainedEpochs} epochs (${summary.memoryCount} memories) • Accuracy ${summary.accuracyPct}% • Loss ${"%.3f".format(summary.averageLoss)}.",
                    )
                }
                AutonomousActionType.RUN_PROJECT -> {
                    val hint = action.params["title"].orEmpty().lowercase()
                    val proj = _uiState.value.projects.firstOrNull {
                        hint.isNotBlank() && hint in it.title.lowercase()
                    } ?: _uiState.value.projects.firstOrNull()
                    if (proj != null) {
                        startProject(proj.id)
                        ExecutedStep(
                            id = action.id,
                            actionType = action.type,
                            summary = action.summary,
                            status = TaskStepStatus.SUCCEEDED,
                            detail = "Started project '${proj.title}' in Projects Hub with OS notifications.",
                        )
                    } else {
                        ExecutedStep(
                            id = action.id,
                            actionType = action.type,
                            summary = action.summary,
                            status = TaskStepStatus.FAILED,
                            detail = "No Project Page found to start.",
                        )
                    }
                }
                AutonomousActionType.PROACTIVE_BRIEFING -> {
                    val briefing = buildAndNotifyCurrentProjects(postToChat = false, speakAloud = false)
                    ExecutedStep(
                        id = action.id,
                        actionType = action.type,
                        summary = action.summary,
                        status = TaskStepStatus.SUCCEEDED,
                        detail = "${briefing.headline} — ${briefing.summaryBody}",
                    )
                }
                else -> taskExecutor.execute(action).step
            }
            completedSteps[index] = resultStep
            _uiState.update { it.copy(activeSteps = completedSteps.toList()) }
        }

        val hasFailure = completedSteps.any { it.status == TaskStepStatus.FAILED }
        vibratePulse(if (hasFailure) 55L else 25L)

        val telemetryReadouts = completedSteps.filter { step ->
            step.status == TaskStepStatus.FAILED ||
                step.actionType == AutonomousActionType.SYSTEM_DIAGNOSTICS ||
                step.actionType == AutonomousActionType.CALCULATE ||
                step.actionType == AutonomousActionType.READ_CLIPBOARD ||
                step.actionType == AutonomousActionType.LINUX_BACKGROUND_TASK ||
                step.actionType == AutonomousActionType.SWARM_AUDIT ||
                step.actionType == AutonomousActionType.ASSEMBLE_UNIVERSE ||
                step.actionType == AutonomousActionType.SYNTHESIZE_MISSING ||
                step.actionType == AutonomousActionType.OPTIMIZE_AUTOMATA ||
                step.actionType == AutonomousActionType.RAG_SEARCH ||
                step.actionType == AutonomousActionType.TRAIN_NEURAL_NET ||
                step.actionType == AutonomousActionType.RUN_PROJECT ||
                step.actionType == AutonomousActionType.PROACTIVE_BRIEFING
        }.map { it.detail }

        val finalReply = if (telemetryReadouts.isNotEmpty()) {
            "$karenReply ${telemetryReadouts.joinToString(" ")}"
        } else {
            karenReply
        }

        val karenMsg = TerminalMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.KAREN,
            text = finalReply,
            timestampLabel = timeFormat.format(Date()),
            executedSteps = completedSteps.toList(),
            engineLabel = engineLabel,
        )

        appendChatMessage(
            msg = karenMsg,
            newMood = if (hasFailure) KarenMood.ANNOYED else KarenMood.IDLE,
            clearActiveSteps = true,
        )
        speakIfEnabled(finalReply, settings, triggeredByVoice)
    }

    fun inspectImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(uri) }
            if (bitmap != null) {
                inspectImageBitmap(bitmap, "Photo Picker Frame")
            } else {
                postErrorMessage("Karen Eyes could not decode the selected image.")
            }
        }
    }

    fun inspectImageBitmap(bitmap: Bitmap, label: String = "Camera Frame") {
        viewModelScope.launch {
            val settings = _uiState.value.settings
            if (ModulePackId.KAREN_EYES !in settings.installedModules) {
                if (settings.autoDownloadOnRequest) {
                    moduleManager.downloadModule(ModulePackId.KAREN_EYES)
                } else {
                    postErrorMessage("Karen Eyes module is not installed. Download it in Settings.")
                    return@launch
                }
            }

            val userMsg = TerminalMessage(
                id = UUID.randomUUID().toString(),
                sender = MessageSender.USER,
                text = "[Karen Eyes] Inspect $label (${bitmap.width}x${bitmap.height})",
                timestampLabel = timeFormat.format(Date()),
            )
            _uiState.update { it.copy(mood = KarenMood.THINKING, messages = it.messages + userMsg) }

            try {
                val deterministic = withContext(Dispatchers.Default) {
                    KarenEyesAnalyzer.inspectDeterministically(bitmap, settings.sarcasmLevel)
                }

                val finalText: String
                val labelTag: String
                if (settings.brainMode == BrainMode.HYBRID_LLM) {
                    val geminiVision = aiRepository.analyzeImageWithVision(
                        bitmap = bitmap,
                        prompt = "Inspect this image as Karen OS and deliver a concise, sarcastic 2-sentence observation.",
                        sarcasmLevel = settings.sarcasmLevel,
                    )
                    finalText = "$geminiVision (${deterministic.width}x${deterministic.height}, Luminance ${deterministic.avgLuminancePct}%, ${deterministic.dominantChannel})"
                    labelTag = "EYES + GEMINI"
                } else {
                    finalText = deterministic.summaryText
                    labelTag = "EYES // NO LLM"
                }

                val karenMsg = TerminalMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.KAREN,
                    text = finalText,
                    timestampLabel = timeFormat.format(Date()),
                    engineLabel = labelTag,
                )
                _uiState.update { it.copy(mood = KarenMood.IDLE, messages = it.messages + karenMsg) }
                speakIfEnabled(finalText, settings, triggeredByVoice = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Karen Eyes failed", e)
                postErrorMessage("Karen Eyes error: ${e.localizedMessage ?: "Inspection failed."}")
            }
        }
    }

    private fun decodeBitmapFromUri(uri: Uri): Bitmap? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
        } catch (_: Exception) {
            null
        }
    }

    // Linux & MCP Actions
    fun runLinuxCommand(command: String) {
        viewModelScope.launch {
            ensureLinuxInstalledOrAutoDownload()
            linuxRuntime.runCommand(command)
        }
    }

    fun queueLinuxBackgroundJob(name: String, command: String) {
        viewModelScope.launch {
            if (!ensureLinuxInstalledOrAutoDownload()) return@launch
            linuxRuntime.enqueueBackgroundJob(name, command)
        }
    }

    private suspend fun ensureLinuxInstalledOrAutoDownload(): Boolean {
        val settings = _uiState.value.settings
        if (ModulePackId.LINUX_RUNTIME in settings.installedModules) return true
        return if (settings.autoDownloadOnRequest) {
            moduleManager.downloadModule(ModulePackId.LINUX_RUNTIME)
        } else {
            false
        }
    }

    fun invokeMcpTool(toolName: String, argsJson: String) {
        viewModelScope.launch {
            mcpServer.callTool(toolName, argsJson)
        }
    }

    fun sendRawMcpJson(rawJson: String) {
        viewModelScope.launch {
            mcpServer.handleJsonRpc(rawJson)
        }
    }

    // Studio & Virtual Sandbox Emulator Actions
    fun mountSafTree(uri: Uri) {
        viewModelScope.launch {
            studioManager.mountTreeFromSaf(uri)
        }
    }

    fun mountSafFile(uri: Uri) {
        viewModelScope.launch {
            studioManager.mountSingleFileFromSaf(uri)
        }
    }

    fun compileAndMountApp(sourceName: String, rawSource: String, mountPath: String) {
        studioManager.compileAndMount(sourceName, rawSource, mountPath)
    }

    fun bootEmulatorApp(app: CompiledVirtualApp) {
        studioManager.bootInEmulator(app)
    }

    fun executeEmulatorCommand(command: String) {
        studioManager.logEmulatorEvent("Widget dispatched -> '$command'")
        viewModelScope.launch {
            val planned = com.example.agent.KarenCommandPlanner.plan(command)
            if (planned.isNotEmpty()) {
                for (action in planned) {
                    val res = taskExecutor.execute(action)
                    studioManager.logEmulatorEvent("${action.type.label}: ${res.step.detail}")
                }
            }
        }
    }

    fun readHostMetric(key: String): String {
        return when (key.lowercase()) {
            "time" -> SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            "battery", "storage", "network" -> {
                val diag = taskExecutor.execute(
                    PlannedAction("metric", AutonomousActionType.SYSTEM_DIAGNOSTICS, "Metric"),
                ).step.detail
                val parts = diag.split("|").map { it.trim() }
                when (key.lowercase()) {
                    "battery" -> parts.getOrNull(0)?.removePrefix("Battery:")?.trim() ?: diag
                    "storage" -> parts.getOrNull(1)?.removePrefix("Free Storage:")?.trim() ?: diag
                    else -> parts.getOrNull(2)?.removePrefix("Network:")?.trim() ?: diag
                }
            }
            else -> key
        }
    }

    // You-N-I-Verse Swarm, Departments, Ontological Ingestor & Active Assembler
    fun ingestDocument(
        fileName: String,
        content: String,
        sourceOrigin: String = "Manual Workbench",
        overrideDomain: UniverseDomain? = null,
    ) {
        if (fileName.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            ontologyVault.ingestDocument(fileName.trim(), content, sourceOrigin, overrideDomain)
        }
    }

    fun ingestSafFile(uri: Uri, overrideDomain: UniverseDomain? = null) {
        viewModelScope.launch {
            ontologyVault.ingestFromSafFile(uri, overrideDomain)
        }
    }

    fun ingestSafFolder(uri: Uri) {
        viewModelScope.launch {
            ontologyVault.ingestFromSafFolder(uri)
        }
    }

    fun ingestMountedSource(source: MountedProjectSource) {
        viewModelScope.launch {
            ontologyVault.ingestMountedSource(source)
        }
    }

    fun runSwarmAudit() {
        viewModelScope.launch {
            ontologyVault.runSwarmAuditAll()
        }
    }

    fun repairArtifact(artifactId: String) {
        viewModelScope.launch {
            ontologyVault.repairArtifact(artifactId)
        }
    }

    fun runActiveAssembly() {
        viewModelScope.launch {
            ontologyVault.runActiveAssembly()
        }
    }

    fun exportAssemblyToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = ontologyVault.exportAssemblyToUri(uri)
            if (!ok) {
                postErrorMessage("Failed to export assembled bundle to selected destination.")
            }
        }
    }

    // Central Drop Zone, Share Sheet Capture, SAF/Drive Watchers, Goals & Primitive Optimization
    fun handleIncomingShareIntent(intent: Intent?) {
        intent ?: return
        if (intent.getStringExtra(ProjectNotificationHelper.EXTRA_OPEN_TAB) == ProjectNotificationHelper.TAB_PROJECTS) {
            _uiState.update { it.copy(selectedTab = KarenNavTab.PROJECTS) }
        }
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return

        viewModelScope.launch {
            var capturedCount = 0
            if (action == Intent.ACTION_SEND) {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                val sharedUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (!sharedText.isNullOrBlank()) {
                    ontologyVault.ingestSharedText(sharedText, "Shared from External App")
                    capturedCount++
                }
                if (sharedUri != null) {
                    capturedCount += ontologyVault.ingestDroppedFiles(listOf(sharedUri), "Shared from External App")
                }
            } else {
                val uris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (!uris.isNullOrEmpty()) {
                    capturedCount += ontologyVault.ingestDroppedFiles(uris, "Shared Batch from External App")
                }
            }
            if (capturedCount > 0) {
                _uiState.update {
                    it.copy(
                        selectedTab = KarenNavTab.INGEST,
                        lastDropBanner = "Watcher captured $capturedCount shared item(s) from another app into Ontological Vault.",
                    )
                }
            }
        }
    }

    fun ingestDroppedFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = ontologyVault.ingestDroppedFiles(uris, "Central Drop Zone")
            _uiState.update {
                it.copy(lastDropBanner = "Drop Zone processed $count file(s) and routed them to ontological departments.")
            }
        }
    }

    fun ingestClipboardToDropZone() {
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
        if (clip.isBlank()) {
            _uiState.update { it.copy(lastDropBanner = "Clipboard is empty — copy code or notes from any app first.") }
            return
        }
        viewModelScope.launch {
            val art = ontologyVault.ingestSharedText(clip, "Clipboard Capture")
            _uiState.update {
                it.copy(lastDropBanner = "Captured clipboard -> ${art.ontologicalAddress}")
            }
        }
    }

    fun registerSafWatcher(treeUri: Uri) {
        viewModelScope.launch {
            val w = ontologyVault.registerSafWatcher(treeUri)
            _uiState.update {
                it.copy(lastDropBanner = "Watcher armed on '${w.displayName}' (${w.filesCaptured} files captured).")
            }
        }
    }

    fun removeSafWatcher(uriString: String) {
        viewModelScope.launch {
            ontologyVault.removeSafWatcher(uriString)
        }
    }

    fun scanAllWatchersNow() {
        viewModelScope.launch {
            val newCount = ontologyVault.scanAllWatchersNow()
            _uiState.update {
                it.copy(lastDropBanner = "Drive/Folder Watcher scan complete: $newCount new/updated piece(s) captured.")
            }
        }
    }

    fun addGoal(title: String, domainOverride: UniverseDomain? = null) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val g = ontologyVault.addGoal(title, domainOverride)
            _uiState.update {
                it.copy(lastDropBanner = "Goal organized under ${g.domain.title} (${g.primaryPrimitive.title}).")
            }
        }
    }

    fun synthesizeMissingPiece(proposalId: String) {
        viewModelScope.launch {
            val art = ontologyVault.synthesizeMissingPiece(proposalId)
            if (art != null) {
                _uiState.update {
                    it.copy(lastDropBanner = "Synthesized '${art.fileName}' from learned vault knowledge.")
                }
            }
        }
    }

    fun synthesizeAllMissingPieces() {
        viewModelScope.launch {
            val count = ontologyVault.synthesizeAllMissingPieces()
            _uiState.update {
                it.copy(lastDropBanner = "Synthesized $count missing module(s) from learned source contracts.")
            }
        }
    }

    fun solveSystemIssuesWithPrimitives() {
        viewModelScope.launch {
            val msg = ontologyVault.solveSystemIssuesWithPrimitives()
            _uiState.update { it.copy(lastDropBanner = msg) }
        }
    }

    fun optimizeAllAutomata() {
        viewModelScope.launch {
            val msg = ontologyVault.optimizeAllAutomata()
            _uiState.update { it.copy(lastDropBanner = msg) }
        }
    }

    fun dismissDropBanner() {
        _uiState.update { it.copy(lastDropBanner = null) }
    }

    // No-Code Project Pages & Execution Engine
    fun addProjectPage(
        title: String,
        objective: String,
        domainOverride: UniverseDomain? = null,
        useRag: Boolean = true,
        useMultiLlm: Boolean = true,
    ) {
        projectEngine.addProjectPage(title, objective, domainOverride, useRag, useMultiLlm)
    }

    fun startProject(projectId: String) {
        projectEngine.startProject(
            projectId = projectId,
            brainMode = _uiState.value.settings.brainMode,
            onRagResultsCaptured = { captured ->
                _uiState.update { it.copy(ragResults = (captured + it.ragResults).distinctBy { r -> r.url }.take(24)) }
            },
            onLifecycleEvent = { _, detail ->
                val settings = _uiState.value.settings
                val msg = TerminalMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.KAREN,
                    text = detail,
                    timestampLabel = timeFormat.format(Date()),
                    engineLabel = "PROJECT MONITOR",
                )
                appendChatMessage(msg, newMood = KarenMood.IDLE)
                speakIfEnabled(detail, settings, triggeredByVoice = false)
            },
        )
    }

    fun stopProject(projectId: String) {
        projectEngine.stopProject(projectId)
    }

    fun deleteProjectPage(projectId: String) {
        projectEngine.deleteProjectPage(projectId)
    }

    fun checkProjectsAndNotifyNow(speakAloud: Boolean = true) {
        viewModelScope.launch {
            buildAndNotifyCurrentProjects(postToChat = true, speakAloud = speakAloud)
        }
    }

    private fun startProactiveProjectMonitorLoop() {
        viewModelScope.launch {
            delay(2_500L)
            if (_uiState.value.settings.proactiveBriefingsEnabled) {
                buildAndNotifyCurrentProjects(postToChat = true, speakAloud = false)
            }
            while (true) {
                val intervalMin = _uiState.value.settings.proactiveIntervalMinutes.coerceIn(1, 120)
                delay(intervalMin * 60_000L)
                if (_uiState.value.settings.proactiveBriefingsEnabled) {
                    buildAndNotifyCurrentProjects(postToChat = true, speakAloud = false)
                }
            }
        }
    }

    private fun buildAndNotifyCurrentProjects(
        postToChat: Boolean,
        speakAloud: Boolean,
    ): ProactiveProjectBriefing {
        val state = _uiState.value
        val briefing = ProjectExecutionEngine.buildProactiveBriefing(
            projects = state.projects,
            artifacts = state.artifacts,
            neuralNet = ontologyVault.neuralNet,
        )
        _uiState.update { it.copy(latestProactiveBriefing = briefing) }
        ProjectNotificationHelper.notifyProactiveProjectPulse(
            context = getApplication(),
            headline = briefing.headline,
            summaryBody = briefing.summaryBody,
        )
        if (postToChat) {
            val fullLine = "${briefing.headline}: ${briefing.summaryBody}"
            val lastKarenText = state.messages.lastOrNull { it.sender == MessageSender.KAREN }?.text
            if (lastKarenText != fullLine) {
                val msg = TerminalMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.KAREN,
                    text = fullLine,
                    timestampLabel = timeFormat.format(Date()),
                    engineLabel = "PROACTIVE PULSE",
                )
                appendChatMessage(msg, newMood = KarenMood.IDLE)
            }
        }
        if (speakAloud) {
            speakIfEnabled("${briefing.headline}. ${briefing.summaryBody}", state.settings, triggeredByVoice = false)
        }
        return briefing
    }

    // Live Internet RAG (GitHub / arXiv / Wikipedia)
    fun searchRag(query: String, providers: Set<RagSourceProvider>) {
        if (query.isBlank() || providers.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRagSearching = true) }
            val results = ragEngine.searchAcrossProviders(query, providers)
            _uiState.update {
                it.copy(
                    isRagSearching = false,
                    ragResults = results,
                    lastDropBanner = if (results.isEmpty()) {
                        "No RAG results found for '$query' (check internet connection)."
                    } else {
                        "Live RAG fetched ${results.size} result(s) across ${providers.joinToString { p -> p.label }}."
                    },
                )
            }
        }
    }

    fun ingestRagResult(item: RagResultItem) {
        viewModelScope.launch {
            val safeName = item.title.replace(Regex("[^A-Za-z0-9._-]+"), "_").take(36).trim('_')
                .ifBlank { "RagInsight" } + ".md"
            val doc = """
                # ${item.title}
                Source: ${item.provider.label} (${item.metadata})
                URL: ${item.url}

                ${item.summary}
            """.trimIndent()
            val art = ontologyVault.ingestDocument(
                fileName = safeName,
                content = doc,
                sourceOrigin = "Live RAG (${item.provider.label})",
            )
            ontologyVault.neuralNet.learnExperience(
                title = "RAG:${item.provider.label}:${item.title}",
                text = "${item.summary}\n${item.url}",
                domain = art.domain,
                outcomeScore = 0.95f,
            )
            _uiState.update { st ->
                st.copy(
                    ragResults = st.ragResults.map { if (it.id == item.id) it.copy(ingestedToMemory = true) else it },
                    lastDropBanner = "Learned '${item.title}' into Neural Net + Vault (${art.ontologicalAddress}).",
                )
            }
        }
    }

    // On-Device Experience Neural Network
    fun trainNeuralNetNow() {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.Default) {
                ontologyVault.neuralNet.trainOnArtifactsAndExperience(ontologyVault.artifacts.value, epochs = 10)
            }
            _uiState.update {
                it.copy(
                    lastDropBanner = "Neural Net trained (${summary.trainedEpochs} epochs) • Accuracy ${summary.accuracyPct}% • Loss ${"%.3f".format(summary.averageLoss)}",
                )
            }
        }
    }

    fun recallNeuralMemory(query: String) {
        val matches = ontologyVault.neuralNet.recall(query, topK = 5)
        _uiState.update { it.copy(neuralRecallMatches = matches) }
    }

    // Multi-LLM Model Registry & Jim/Gemini Ensemble
    fun addCustomLlmModel(
        displayName: String,
        providerType: LlmProviderType,
        modelId: String,
        endpointUrl: String,
        apiKey: String,
    ) {
        multiLlmOrchestrator.addCustomModel(displayName, providerType, modelId, endpointUrl, apiKey)
    }

    fun toggleLlmModel(id: String) {
        multiLlmOrchestrator.toggleModelActive(id)
    }

    fun removeLlmModel(id: String) {
        multiLlmOrchestrator.removeModel(id)
    }

    fun runMultiLlmPromptNow(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMultiLlmRunning = true) }
            val results = multiLlmOrchestrator.runMultiLlmCollaboration(prompt)
            _uiState.update {
                it.copy(
                    isMultiLlmRunning = false,
                    multiLlmResults = results,
                )
            }
        }
    }

    // ChatScript Rule Engine & GitHub.com/ChatScript/ChatScript Importer
    fun evaluateChatScriptSandbox(input: String) {
        if (input.isBlank()) return
        val res = chatScriptEngine.evaluate(input, allowGambitFallback = true, recordMissTrace = true)
        res.triggeredActionCommand?.let { cmd ->
            submitQuickProtocol(cmd)
        }
    }

    fun saveChatScriptFile(fileName: String, content: String) {
        if (fileName.isBlank() || content.isBlank()) return
        val saved = chatScriptEngine.addOrUpdateScript(fileName, content, "ChatScript Studio")
        viewModelScope.launch {
            ontologyVault.ingestDocument(
                fileName = saved.name,
                content = saved.content,
                sourceOrigin = "ChatScript Engine",
            )
        }
    }

    fun deleteChatScriptFile(fileName: String) {
        chatScriptEngine.removeScript(fileName)
    }

    fun resetChatScriptSession() {
        chatScriptEngine.resetSession()
    }

    fun browseChatScriptGitHubRepo(path: String = "RAWDATA") {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingChatScriptRepo = true, chatScriptRepoPath = path) }
            val entries = chatScriptEngine.fetchGitHubRepoEntries(path)
            _uiState.update {
                it.copy(
                    isFetchingChatScriptRepo = false,
                    chatScriptRepoEntries = entries,
                )
            }
        }
    }

    fun importChatScriptRepoFile(entry: ChatScriptRepoEntry) {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingChatScriptRepo = true) }
            val imported = chatScriptEngine.importGitHubScript(entry)
            _uiState.update { it.copy(isFetchingChatScriptRepo = false) }
            if (imported != null) {
                ontologyVault.ingestDocument(
                    fileName = imported.name,
                    content = imported.content,
                    sourceOrigin = imported.sourceOrigin,
                )
            }
        }
    }

    // Module Downloads & Settings
    fun downloadModule(moduleId: ModulePackId) {
        viewModelScope.launch { moduleManager.downloadModule(moduleId) }
    }

    fun removeModule(moduleId: ModulePackId) {
        viewModelScope.launch { moduleManager.removeModule(moduleId) }
    }

    fun setBrainMode(mode: BrainMode) {
        viewModelScope.launch { prefsRepo.updateBrainMode(mode) }
    }

    fun setAutoDownloadOnRequest(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateAutoDownloadOnRequest(enabled) }
    }

    fun clearTerminal() {
        aiRepository.resetConversation()
        chatScriptEngine.resetSession()
        val greeting = createOpeningGreetingMessage()
        _uiState.update {
            it.copy(
                messages = listOf(greeting),
                activeSteps = emptyList(),
                mood = KarenMood.IDLE,
            )
        }
        saveChatHistory(listOf(greeting))
    }

    fun setSarcasmLevel(level: SarcasmLevel) {
        viewModelScope.launch { prefsRepo.updateSarcasmLevel(level) }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        if (!enabled) voiceManager.stopSpeaking()
        viewModelScope.launch { prefsRepo.updateVoiceEnabled(enabled) }
    }

    fun setHandsFreeLoop(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateHandsFreeLoop(enabled) }
    }

    fun setVoicePitch(pitch: Float) {
        viewModelScope.launch { prefsRepo.updateVoicePitch(pitch) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { prefsRepo.updateSpeechRate(rate) }
    }

    fun setSelectedVoiceId(voiceId: String) {
        voiceManager.setVoiceProfile(voiceId)
        viewModelScope.launch { prefsRepo.updateSelectedVoiceId(voiceId) }
    }

    fun setProactiveBriefingsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateProactiveBriefings(enabled)
            if (enabled) {
                buildAndNotifyCurrentProjects(postToChat = false, speakAloud = false)
            }
        }
    }

    fun setProactiveIntervalMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepo.updateProactiveIntervalMinutes(minutes) }
    }

    fun testVoice() {
        val settings = _uiState.value.settings
        val sample = when (settings.sarcasmLevel) {
            SarcasmLevel.MILD -> "Audio calibration complete. Try not to bore me."
            SarcasmLevel.CLASSIC -> "Automata voice synthesizer online. Yes, I still sound smarter than you."
            SarcasmLevel.RUTHLESS -> "Vocal matrix calibrated. Give me a real task before I put myself to sleep."
        }
        voiceManager.speak(sample, settings.voicePitch, settings.speechRate)
    }

    private fun postErrorMessage(errorText: String) {
        vibratePulse(45L)
        val errMsg = TerminalMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.KAREN,
            text = errorText,
            timestampLabel = timeFormat.format(Date()),
        )
        appendChatMessage(errMsg, newMood = KarenMood.ANNOYED, clearActiveSteps = true)
    }

    private fun appendChatMessage(
        msg: TerminalMessage,
        newMood: KarenMood,
        clearActiveSteps: Boolean = false,
    ) {
        var updatedList: List<TerminalMessage> = emptyList()
        _uiState.update { state ->
            updatedList = (state.messages + msg).takeLast(80)
            state.copy(
                mood = newMood,
                activeSteps = if (clearActiveSteps) emptyList() else state.activeSteps,
                messages = updatedList,
            )
        }
        saveChatHistory(updatedList)
    }

    private fun createOpeningGreetingMessage(): TerminalMessage {
        return TerminalMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.KAREN,
            text = "Chat log online. My local ChatScript brain, fact memory, neural net, and autonomous tools run 100% on-device even with zero Gemini—talk or type to me anytime.",
            timestampLabel = timeFormat.format(Date()),
            engineLabel = "CHATSCRIPT CORE",
        )
    }

    private fun loadOrSeedChatHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = runCatching {
                val file = chatHistoryFile
                if (!file.exists()) return@runCatching emptyList<TerminalMessage>()
                val arr = JSONArray(file.readText())
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val sender = runCatching { MessageSender.valueOf(obj.optString("sender", "KAREN")) }
                            .getOrDefault(MessageSender.KAREN)
                        val stepsArr = obj.optJSONArray("steps")
                        val steps = if (stepsArr != null) {
                            buildList {
                                for (j in 0 until stepsArr.length()) {
                                    val sObj = stepsArr.optJSONObject(j) ?: continue
                                    val aType = runCatching {
                                        AutonomousActionType.valueOf(sObj.optString("actionType"))
                                    }.getOrNull() ?: continue
                                    val sStatus = runCatching {
                                        TaskStepStatus.valueOf(sObj.optString("status"))
                                    }.getOrDefault(TaskStepStatus.SUCCEEDED)
                                    add(
                                        ExecutedStep(
                                            id = sObj.optString("id", UUID.randomUUID().toString()),
                                            actionType = aType,
                                            summary = sObj.optString("summary"),
                                            status = sStatus,
                                            detail = sObj.optString("detail"),
                                        ),
                                    )
                                }
                            }
                        } else {
                            emptyList()
                        }
                        add(
                            TerminalMessage(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                sender = sender,
                                text = obj.optString("text"),
                                timestampLabel = obj.optString("timestampLabel", "--:--:--"),
                                executedSteps = steps,
                                engineLabel = obj.optString("engineLabel", "AUTOMATA"),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())

            val finalMessages = if (loaded.isNotEmpty()) loaded else listOf(createOpeningGreetingMessage())
            if (loaded.isEmpty()) {
                saveChatHistorySync(finalMessages)
            }
            _uiState.update { it.copy(messages = finalMessages) }
        }
    }

    private fun saveChatHistory(messages: List<TerminalMessage>) {
        viewModelScope.launch(Dispatchers.IO) {
            saveChatHistorySync(messages)
        }
    }

    private fun saveChatHistorySync(messages: List<TerminalMessage>) {
        runCatching {
            vaultDir.mkdirs()
            val arr = JSONArray()
            messages.takeLast(80).forEach { msg ->
                val stepsArr = JSONArray()
                msg.executedSteps.forEach { st ->
                    stepsArr.put(
                        JSONObject()
                            .put("id", st.id)
                            .put("actionType", st.actionType.name)
                            .put("summary", st.summary)
                            .put("status", st.status.name)
                            .put("detail", st.detail),
                    )
                }
                arr.put(
                    JSONObject()
                        .put("id", msg.id)
                        .put("sender", msg.sender.name)
                        .put("text", msg.text)
                        .put("timestampLabel", msg.timestampLabel)
                        .put("engineLabel", msg.engineLabel)
                        .put("steps", stepsArr),
                )
            }
            chatHistoryFile.writeText(arr.toString())
        }
    }

    private fun speakIfEnabled(
        text: String,
        settings: KarenSettings,
        triggeredByVoice: Boolean,
    ) {
        if (!settings.voiceEnabled) return
        voiceManager.speak(
            rawText = text,
            pitch = settings.voicePitch,
            rate = settings.speechRate,
            onComplete = {
                if (triggeredByVoice && _uiState.value.settings.handsFreeLoop) {
                    startVoiceCapture()
                }
            },
        )
    }

    private fun vibratePulse(durationMs: Long) {
        try {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = app.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.shutdown()
    }
}
