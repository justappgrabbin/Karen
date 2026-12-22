package com.example.model

enum class KarenMood(val label: String) {
    IDLE("STANDBY // AUTOMATA"),
    LISTENING("AUDIO INPUT // MONITORING"),
    THINKING("NEURAL CO-PROCESSOR"),
    EXECUTING("AUTONOMOUS EXECUTION"),
    SPEAKING("TRANSMITTING ROAST"),
    ANNOYED("FAULT DETECTED // JUDGING"),
}

enum class BrainMode(val title: String, val subtitle: String) {
    AUTOMATA_ONLY("Automata Core (No LLM)", "100% standalone deterministic state machine"),
    HYBRID_LLM("Hybrid (Automata + Gemini)", "Automata core with optional Gemini boost"),
}

enum class KarenNavTab(val label: String) {
    TERMINAL("Karen"),
    PROJECTS("Projects"),
    SWARM("Swarm"),
    INGEST("Drop"),
    LAB("Lab"),
}

enum class ModulePackId(
    val title: String,
    val sizeLabel: String,
    val description: String,
    val isExtraOnRequest: Boolean,
) {
    LINUX_RUNTIME(
        title = "Linux Background Runtime",
        sizeLabel = "4.2 MB Pack",
        description = "Sandboxed POSIX shell, rootfs scripts & autonomous background job daemon",
        isExtraOnRequest = false,
    ),
    MCP_BRIDGE(
        title = "MCP Server (JSON-RPC 2.0)",
        sizeLabel = "1.8 MB Pack",
        description = "Model Context Protocol server exposing tools & resources locally",
        isExtraOnRequest = false,
    ),
    ANDROID_HANDS(
        title = "Android Hands (Intent & Hardware)",
        sizeLabel = "2.4 MB Extra",
        description = "On-request action actuators: alarms, timers, torch, audio, comms, search",
        isExtraOnRequest = true,
    ),
    KAREN_EYES(
        title = "Karen Eyes (Vision Telemetry)",
        sizeLabel = "3.1 MB Extra",
        description = "On-request optical inspection via Photo Picker, camera & color/luminance analysis",
        isExtraOnRequest = true,
    ),
}

sealed interface ModuleInstallState {
    data object NotInstalled : ModuleInstallState
    data class Downloading(val progress: Float, val statusText: String) : ModuleInstallState
    data object Installed : ModuleInstallState
}

enum class SarcasmLevel(val displayName: String, val tagline: String) {
    MILD("Mildly Judgmental", "Polite sighs, faint superiority"),
    CLASSIC("Classic Karen", "Deadpan CRT lab wife energy"),
    RUTHLESS("Maximum Snark", "Zero mercy for biological operators"),
}

enum class TaskStepStatus {
    PENDING,
    RUNNING,
    SUCCEEDED,
    FAILED,
}

enum class AutonomousActionType(val label: String) {
    TORCH_ON("Hardware Flashlight ON"),
    TORCH_OFF("Hardware Flashlight OFF"),
    TORCH_TOGGLE("Hardware Flashlight Toggle"),
    SET_ALARM("System Alarm"),
    SET_TIMER("Countdown Timer"),
    CREATE_EVENT("Calendar Event"),
    WEB_SEARCH("Web Query"),
    OPEN_URL("Launch URL"),
    MAPS_SEARCH("Navigation / Maps"),
    VOLUME_SET("Media Volume Level"),
    VOLUME_ADJUST("Media Volume Step"),
    VOLUME_MUTE("Mute Media Audio"),
    DRAFT_SMS("Draft Text Message"),
    DRAFT_EMAIL("Draft Email"),
    DIAL_NUMBER("Open Phone Dialer"),
    COPY_CLIPBOARD("Write Clipboard"),
    READ_CLIPBOARD("Read Clipboard"),
    SYSTEM_DIAGNOSTICS("Device Telemetry Scan"),
    CALCULATE("Autonomous Compute"),
    LINUX_BACKGROUND_TASK("Linux Automata Daemon"),
    MCP_TOOL_CALL("MCP JSON-RPC Dispatch"),
    SWARM_AUDIT("Swarm Cross-Check Audit"),
    ASSEMBLE_UNIVERSE("You-N-I-Verse Assembly"),
    SYNTHESIZE_MISSING("Synthesize Missing Pieces"),
    OPTIMIZE_AUTOMATA("Optimize All Automata"),
    RAG_SEARCH("Live Internet RAG Search"),
    TRAIN_NEURAL_NET("Train Experience Neural Net"),
    RUN_PROJECT("Execute Active Project"),
    PROACTIVE_BRIEFING("Proactive Project Briefing"),
}

data class PlannedAction(
    val id: String,
    val type: AutonomousActionType,
    val summary: String,
    val params: Map<String, String> = emptyMap(),
)

data class ExecutedStep(
    val id: String,
    val actionType: AutonomousActionType,
    val summary: String,
    val status: TaskStepStatus,
    val detail: String,
)

enum class MessageSender {
    USER,
    KAREN,
}

data class TerminalMessage(
    val id: String,
    val sender: MessageSender,
    val text: String,
    val timestampLabel: String,
    val executedSteps: List<ExecutedStep> = emptyList(),
    val engineLabel: String = "AUTOMATA",
)

enum class BackgroundJobStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
}

data class BackgroundJob(
    val id: String,
    val name: String,
    val command: String,
    val status: BackgroundJobStatus,
    val outputLines: List<String>,
    val timestamp: String,
)

data class McpToolDefinition(
    val name: String,
    val description: String,
    val requiredModule: ModulePackId,
    val sampleArgsJson: String,
)

data class McpCallLog(
    val id: String,
    val requestJson: String,
    val responseJson: String,
    val succeeded: Boolean,
    val timestamp: String,
)

enum class MountKind(val label: String) {
    BUILT_IN("Built-In Template"),
    PHONE_OR_DRIVE_SAF("Phone / Drive Mount"),
}

data class MountedProjectSource(
    val id: String,
    val name: String,
    val mountPath: String,
    val uriString: String?,
    val kind: MountKind,
    val files: List<MountedSourceFile>,
)

data class MountedSourceFile(
    val name: String,
    val uriString: String?,
    val contentPreview: String,
)

sealed interface EmulatorWidget {
    data class Banner(val title: String, val subtitle: String) : EmulatorWidget
    data class Metric(val label: String, val valueKey: String) : EmulatorWidget
    data class ActionButton(val id: String, val label: String, val command: String) : EmulatorWidget
    data class CounterWidget(val id: String, val label: String, val initialValue: Int) : EmulatorWidget
}

data class CompiledVirtualApp(
    val id: String,
    val name: String,
    val packageId: String,
    val version: String,
    val mountPath: String,
    val widgets: List<EmulatorWidget>,
    val compiledAt: String,
    val sourceCode: String,
)

// --- You-N-I-Verse Multi-Constituent Automata, Ontology & Departments ---

enum class UniverseDomain(val slug: String, val title: String, val subtitle: String) {
    HUMAN_DESIGN(
        slug = "human_design",
        title = "Social + Human Design",
        subtitle = "Bodygraph gates, channels, authority routing & decentralized social identity",
    ),
    SWARM_AUTOMATA(
        slug = "swarm_automata",
        title = "Swarm & Automata",
        subtitle = "Decentralized peer nodes, finite-state machines & multi-constituent consensus",
    ),
    YOUNIVERSE_CORE(
        slug = "youniverse_core",
        title = "You-N-I-Verse Whole",
        subtitle = "Unified ontology bus, cross-domain telemetry & production assembly graph",
    ),
}

enum class EngineeringDepartment(
    val slug: String,
    val title: String,
    val domain: UniverseDomain,
    val workflowStages: List<String>,
) {
    ONTOLOGY_ARCH(
        slug = "architecture",
        title = "Ontology & Core Architecture",
        domain = UniverseDomain.YOUNIVERSE_CORE,
        workflowStages = listOf("INGEST", "ADDRESS_BIND", "BOUNDARY_CHECK", "MERGE_READY"),
    ),
    SOCIAL_HD(
        slug = "social_hd",
        title = "Human Design & Social Graph",
        domain = UniverseDomain.HUMAN_DESIGN,
        workflowStages = listOf("INGEST", "GATE_VERIFY", "PEER_SCHEMA", "GRAPH_READY"),
    ),
    SWARM_NET(
        slug = "swarm_net",
        title = "Swarm & Automata Mesh",
        domain = UniverseDomain.SWARM_AUTOMATA,
        workflowStages = listOf("INGEST", "FSM_VERIFY", "CONSENSUS_CHECK", "MESH_READY"),
    ),
    INTEGRITY_QA(
        slug = "integrity_qa",
        title = "Code Quality & Logic Sentinel",
        domain = UniverseDomain.YOUNIVERSE_CORE,
        workflowStages = listOf("STATIC_SCAN", "SHORTCUT_PURGE", "CROSS_CHECK", "SIGNED_OFF"),
    ),
    ASSEMBLY_OPS(
        slug = "assembly_ops",
        title = "Active Assembly & Release",
        domain = UniverseDomain.YOUNIVERSE_CORE,
        workflowStages = listOf("GATHER_PIECES", "AUTO_REPAIR", "LINK_VALIDATE", "ASSEMBLED"),
    ),
}

enum class ConstituentRole(val title: String, val specialty: String) {
    ONTOLOGIST("Constituent Alpha • Ontologist", "Ontological addressing, domain placement & symbol uniqueness"),
    ARCHITECT("Constituent Beta • Architect", "Decentralized constraints, interface boundaries & anti-monolith rules"),
    LOGIC_SENTINEL("Constituent Gamma • Logic Sentinel", "Detects LLM shortcuts, stubs, TODOs, empty catches & secrets"),
    ASSEMBLER("Constituent Delta • Assembler", "Gathers cross-domain pieces, repairs gaps & builds final output"),
}

enum class ConstituentStatus {
    IDLE,
    SCANNING,
    CROSS_CHECKING,
    REPAIRING,
    FLAGGED_DISCREPANCY,
}

data class ConstituentAgentState(
    val role: ConstituentRole,
    val status: ConstituentStatus,
    val currentTask: String,
    val artifactsChecked: Int,
    val flagsRaised: Int,
)

enum class DiscrepancySeverity {
    CRITICAL,
    WARNING,
    INFO,
}

data class DiscrepancyFlag(
    val id: String,
    val artifactId: String,
    val ontologicalAddress: String,
    val raisedBy: ConstituentRole,
    val disagreedWith: ConstituentRole?,
    val severity: DiscrepancySeverity,
    val lineNumber: Int?,
    val message: String,
    val suggestedFix: String,
    val resolved: Boolean = false,
)

data class OntologicalArtifact(
    val id: String,
    val fileName: String,
    val ontologicalAddress: String,
    val domain: UniverseDomain,
    val department: EngineeringDepartment,
    val layer: String,
    val sourceOrigin: String,
    val vaultRelativePath: String,
    val sha256Short: String,
    val lineCount: Int,
    val integrityScore: Int,
    val content: String,
    val ingestedAt: String,
    val flags: List<DiscrepancyFlag>,
    val repairedByAssembler: Boolean = false,
)

enum class DepartmentTaskStatus {
    PENDING,
    IN_PROGRESS,
    BLOCKED,
    ESCALATED,
    VERIFIED,
}

data class DepartmentTask(
    val id: String,
    val title: String,
    val department: EngineeringDepartment,
    val artifactId: String?,
    val ontologicalAddress: String,
    val workflowStage: String,
    val assignedConstituent: ConstituentRole,
    val status: DepartmentTaskStatus,
    val escalationReason: String? = null,
    val cycleCount: Int = 1,
    val updatedAt: String,
)

data class DepartmentMilestone(
    val id: String,
    val department: EngineeringDepartment,
    val title: String,
    val targetCount: Int,
    val completedCount: Int,
    val escalatedCount: Int,
) {
    val progress: Float
        get() = if (targetCount <= 0) 0f else (completedCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
}

data class SwarmCollaborationEvent(
    val id: String,
    val timestamp: String,
    val fromConstituent: ConstituentRole,
    val toConstituent: ConstituentRole?,
    val summary: String,
    val isDiscrepancyAlert: Boolean = false,
)

data class AssembledFileOutput(
    val relativePath: String,
    val ontologicalAddress: String,
    val domain: UniverseDomain,
    val content: String,
    val repairedNotes: List<String>,
)

data class UniverseAssemblyBundle(
    val id: String,
    val assembledAt: String,
    val totalInputArtifacts: Int,
    val repairedCount: Int,
    val unresolvedCriticalCount: Int,
    val averageIntegrityScore: Int,
    val outputFiles: List<AssembledFileOutput>,
    val manifestSummary: String,
)

// --- Cross-Scale Universal Primitives, Watchers, Knowledge Synthesis, Goals & Automata Optimization ---

enum class UniversalPrimitive(val title: String, val invariantRule: String) {
    IDENTITY_BOUNDARY("Identity Boundary", "Canonical ontological addressing & sovereign entity isolation"),
    STATE_INVARIANT("State Invariant", "Deterministic finite transitions with zero silent catches or crash stubs"),
    SYMMETRY_CONSERVATION("Symmetry Conservation", "Every declared contract/interface has an explicit implementation & consumer"),
    DECENTRALIZED_FEEDBACK("Decentralized Feedback", "Peer-to-peer mesh propagation with zero localhost/central bottlenecks"),
    RESONANCE_HARMONIC("Harmonic Resonance", "Gate, channel, and social authority alignment across agents"),
    COMPOSITION_CLOSURE("Composition Closure", "Bounded modular files and acyclic cross-domain dependency bridges"),
}

enum class ArchitectureScale(val label: String) {
    MICRO("Micro (Line / Function)"),
    MESO("Meso (Module / Contract)"),
    MACRO("Macro (Department / Domain)"),
    META("Meta (You-N-I-Verse Equilibrium)"),
}

data class CrossScalePattern(
    val id: String,
    val primitive: UniversalPrimitive,
    val detectedScales: List<ArchitectureScale>,
    val affectedAddresses: List<String>,
    val resonanceScore: Int,
    val diagnosis: String,
    val selfHealingAction: String,
    val isResolved: Boolean,
)

data class WatchedDriveLocation(
    val uriString: String,
    val displayName: String,
    val sourceKind: String,
    val lastScanAt: String,
    val filesCaptured: Int,
    val isActive: Boolean = true,
)

enum class GoalStatus {
    INFERRED,
    ACTIVE,
    SYNTHESIZING,
    ACHIEVED,
}

data class SystemGoalNode(
    val id: String,
    val title: String,
    val domain: UniverseDomain,
    val primaryPrimitive: UniversalPrimitive,
    val priority: Int,
    val readinessPct: Int,
    val linkedAddresses: List<String>,
    val missingPieceHints: List<String>,
    val status: GoalStatus,
    val origin: String,
)

data class LearnedKnowledgeConcept(
    val symbolName: String,
    val kind: String,
    val domain: UniverseDomain,
    val primitive: UniversalPrimitive,
    val sourceAddress: String,
    val hasConcreteImplementation: Boolean,
)

data class SynthesizedPieceProposal(
    val id: String,
    val fileName: String,
    val targetDomain: UniverseDomain,
    val primitive: UniversalPrimitive,
    val reason: String,
    val generatedCode: String,
    val alreadyCreated: Boolean = false,
)

enum class OptimizationLevel {
    OPTIMAL,
    TUNING,
    NEEDS_ATTENTION,
}

data class AutomatonServiceProfile(
    val id: String,
    val name: String,
    val domainFocus: String,
    val qualityScore: Int,
    val accuracyPct: Int,
    val avgLatencyMs: Int,
    val itemsProcessed: Int,
    val bottleneckNote: String?,
    val level: OptimizationLevel,
)

// --- Execution Engine, Project Pages, Experience Neural Net, Live RAG & Multi-LLM ---

enum class ProjectExecutionStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
}

enum class ProjectStepKind(val label: String) {
    GATHER_SOURCES("Gather Drop & Drive Sources"),
    NEURAL_RECALL("Neural Net Experience Recall"),
    LIVE_RAG_RESEARCH("Internet RAG (GitHub / arXiv / Wikipedia)"),
    MCP_AGENT_TASK("Autonomous MCP Agent Dispatch"),
    NO_CODE_SYNTHESIS("No-Code Synthesis (Automata + Optional LLM)"),
    ACTIVE_ASSEMBLY("Cross-Check & Assemble Deliverables"),
}

data class ProjectStep(
    val id: String,
    val title: String,
    val kind: ProjectStepKind,
    val status: TaskStepStatus,
    val outputSummary: String = "",
)

data class ProjectPage(
    val id: String,
    val title: String,
    val objective: String,
    val domain: UniverseDomain,
    val status: ProjectExecutionStatus,
    val progress: Float,
    val useRag: Boolean = true,
    val useMultiLlmWhenAvailable: Boolean = true,
    val steps: List<ProjectStep>,
    val generatedDeliverables: List<String> = emptyList(),
    val lastUpdated: String,
)

data class ExperienceMemoryEntry(
    val id: String,
    val title: String,
    val domain: UniverseDomain,
    val summary: String,
    val outcomeScore: Float,
    val learnedAt: String,
    val embedding: List<Float>,
)

data class NeuralRecallMatch(
    val memory: ExperienceMemoryEntry,
    val similarityPct: Int,
)

data class NeuralNetStateSummary(
    val trainedEpochs: Int = 0,
    val parameterCount: Int = 1680,
    val memoryCount: Int = 0,
    val averageLoss: Float = 0.42f,
    val accuracyPct: Int = 78,
    val lastTrainedAt: String = "Never",
)

enum class RagSourceProvider(val label: String) {
    WIKIPEDIA("Wikipedia"),
    ARXIV("arXiv"),
    GITHUB("GitHub"),
}

data class RagResultItem(
    val id: String,
    val provider: RagSourceProvider,
    val title: String,
    val summary: String,
    val url: String,
    val metadata: String,
    val ingestedToMemory: Boolean = false,
)

enum class LlmProviderType(val label: String) {
    FIREBASE_GEMINI("Built-in Gemini (Firebase AI Logic)"),
    OPENAI_COMPATIBLE("Custom OpenAI-Compatible Endpoint"),
    CUSTOM_REST("Custom REST Model Endpoint"),
}

data class LlmModelConfig(
    val id: String,
    val displayName: String,
    val providerType: LlmProviderType,
    val modelId: String,
    val endpointUrl: String = "",
    val apiKey: String = "",
    val isActive: Boolean = true,
)

enum class VoiceStylePreset(val label: String, val pitch: Float, val rate: Float) {
    NATURAL_HUMAN("Natural Human", 1.00f, 0.98f),
    WARM_STUDIO("Warm Studio", 0.96f, 0.95f),
    CRISP_ASSISTANT("Crisp Assistant", 1.05f, 1.02f),
    CLASSIC_LAB("Classic Sarcastic Lab", 0.90f, 1.04f),
}

data class VoiceProfileOption(
    val id: String,
    val label: String,
    val isNeuralOrHighQuality: Boolean,
)

data class ProactiveProjectBriefing(
    val headline: String,
    val summaryBody: String,
    val priorityProjectId: String?,
    val priorityProjectTitle: String?,
    val activeCount: Int,
    val pendingOrAttentionCount: Int,
    val completedCount: Int,
)

data class KarenSettings(
    val brainMode: BrainMode = BrainMode.AUTOMATA_ONLY,
    val autoDownloadOnRequest: Boolean = true,
    val sarcasmLevel: SarcasmLevel = SarcasmLevel.CLASSIC,
    val voiceEnabled: Boolean = true,
    val handsFreeLoop: Boolean = false,
    val voicePitch: Float = 1.00f,
    val speechRate: Float = 0.98f,
    val selectedVoiceId: String = "",
    val installedModules: Set<ModulePackId> = emptySet(),
    val proactiveBriefingsEnabled: Boolean = true,
    val proactiveIntervalMinutes: Int = 15,
)


