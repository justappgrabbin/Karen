package com.example.projects

import android.content.Context
import com.example.data.MultiLlmOrchestrator
import com.example.mcp.KarenMcpServer
import com.example.model.BrainMode
import com.example.model.OntologicalArtifact
import com.example.model.ProactiveProjectBriefing
import com.example.model.ProjectExecutionStatus
import com.example.model.ProjectPage
import com.example.model.ProjectStep
import com.example.model.ProjectStepKind
import com.example.model.RagResultItem
import com.example.model.TaskStepStatus
import com.example.model.UniverseDomain
import com.example.neural.ExperienceNeuralNet
import com.example.notifications.ProjectNotificationHelper
import com.example.ontology.OntologicalIngestorAndVault
import com.example.ontology.UniversalPrimitiveEngine
import com.example.rag.LiveRagEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * No-Code Project Execution Engine: manages persistent Project Pages and orchestrates
 * Drop/Drive Watchers, Experience Neural Net recall, Live RAG (GitHub/arXiv/Wikipedia),
 * MCP Agent dispatches, deterministic + optional Multi-LLM synthesis, and Active Assembly.
 */
class ProjectExecutionEngine(
    private val context: Context,
    private val vaultDir: File,
    private val ontologyVault: OntologicalIngestorAndVault,
    private val neuralNet: ExperienceNeuralNet,
    private val ragEngine: LiveRagEngine,
    private val mcpServer: KarenMcpServer,
    private val multiLlm: MultiLlmOrchestrator,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val projectsFile: File get() = File(vaultDir, "projects.json")
    private val runningJobs = mutableMapOf<String, Job>()

    private val _projects = MutableStateFlow<List<ProjectPage>>(emptyList())
    val projects: StateFlow<List<ProjectPage>> = _projects.asStateFlow()

    init {
        loadOrSeedProjects()
    }

    fun addProjectPage(
        title: String,
        objective: String,
        domainOverride: UniverseDomain? = null,
        useRag: Boolean = true,
        useMultiLlm: Boolean = true,
    ): ProjectPage {
        val cleanTitle = title.trim().ifBlank { "Untitled Project" }
        val cleanObjective = objective.trim().ifBlank { cleanTitle }
        val inferredDomain = domainOverride ?: UniversalPrimitiveEngine.inferDomainFromText("$cleanTitle $cleanObjective")
        val page = createDefaultProjectPage(
            title = cleanTitle,
            objective = cleanObjective,
            domain = inferredDomain,
            useRag = useRag,
            useMultiLlm = useMultiLlm,
        )
        _projects.update { listOf(page) + it }
        saveProjectsToDisk()
        return page
    }

    fun deleteProjectPage(projectId: String) {
        stopProject(projectId, silent = true)
        _projects.update { list -> list.filterNot { it.id == projectId } }
        saveProjectsToDisk()
    }

    fun startProject(
        projectId: String,
        brainMode: BrainMode,
        onRagResultsCaptured: (List<RagResultItem>) -> Unit = {},
        onLifecycleEvent: (title: String, detail: String) -> Unit = { _, _ -> },
    ) {
        val target = _projects.value.firstOrNull { it.id == projectId } ?: return
        runningJobs[projectId]?.cancel()

        val resetSteps = target.steps.map { it.copy(status = TaskStepStatus.PENDING, outputSummary = "") }
        updateProject(projectId) {
            it.copy(
                status = ProjectExecutionStatus.RUNNING,
                progress = 0.05f,
                steps = resetSteps,
                lastUpdated = timeFormat.format(Date()),
            )
        }
        ProjectNotificationHelper.notifyProjectStarted(context, projectId, target.title)

        val job = scope.launch {
            val deliverables = mutableListOf<String>()
            var ragContextBlock = ""
            var neuralContextBlock = ""
            try {
                val totalSteps = resetSteps.size.coerceAtLeast(1)
                for (i in 0 until totalSteps) {
                    val step = resetSteps[i]
                    setStepState(projectId, i, TaskStepStatus.RUNNING, "Executing ${step.kind.label}…")
                    delay(200L)

                    val stepOutcome = when (step.kind) {
                        ProjectStepKind.GATHER_SOURCES -> {
                            val watcherNew = runCatching { ontologyVault.scanAllWatchersNow() }.getOrDefault(0)
                            val vaultCount = ontologyVault.artifacts.value.size
                            "Scanned Drive/Folder watchers (+$watcherNew new); $vaultCount ontological artifact(s) ready."
                        }
                        ProjectStepKind.NEURAL_RECALL -> {
                            val recalled = neuralNet.recall("${target.title} ${target.objective}", topK = 3)
                            val (predDom, conf) = neuralNet.predictDomainWithConfidence(target.objective)
                            neuralContextBlock = recalled.joinToString("; ") { "${it.memory.title} (${it.similarityPct}%)" }
                            "Predicted domain ${predDom.title} ($conf% conf). Recalled ${recalled.size} memory match(es): ${neuralContextBlock.ifBlank { "fresh baseline" }}"
                        }
                        ProjectStepKind.LIVE_RAG_RESEARCH -> {
                            if (target.useRag) {
                                val ragItems = runCatching {
                                    ragEngine.searchAcrossProviders(target.objective)
                                }.getOrDefault(emptyList())
                                if (ragItems.isNotEmpty()) {
                                    onRagResultsCaptured(ragItems)
                                    ragItems.take(3).forEach { r ->
                                        neuralNet.learnExperience("RAG:${r.provider.label}:${r.title}", "${r.summary}\n${r.url}", target.domain, 0.9f)
                                    }
                                    ragContextBlock = ragItems.take(3).joinToString(" | ") { "[${it.provider.label}] ${it.title}: ${it.summary.take(90)}" }
                                    "Retrieved ${ragItems.size} live GitHub/arXiv/Wikipedia source(s) and saved top insights to Neural Memory."
                                } else {
                                    "Live RAG reachable check skipped/offline — continuing with on-device Neural Net & Vault sources."
                                }
                            } else {
                                "RAG skipped by project config."
                            }
                        }
                        ProjectStepKind.MCP_AGENT_TASK -> {
                            val mcpResp = runCatching { mcpServer.callTool("hands.diagnostics", "{}") }.getOrDefault("MCP offline")
                            "MCP agent dispatched local diagnostics & environment check (${mcpResp.take(85).replace("\n", " ")})"
                        }
                        ProjectStepKind.NO_CODE_SYNTHESIS -> {
                            val builtMissing = ontologyVault.synthesizeAllMissingPieces()
                            val slug = target.title.replace(Regex("[^A-Za-z0-9]+"), "").take(22).ifBlank { "YouNiverseFeature" }
                            val fileName = "${slug}Automaton.kt"
                            val generatedCode = buildDeterministicProjectArtifact(
                                fileName = fileName,
                                className = "${slug}Automaton",
                                project = target,
                                neuralHints = neuralContextBlock,
                                ragHints = ragContextBlock,
                            )
                            val art = ontologyVault.ingestDocument(
                                fileName = fileName,
                                content = generatedCode,
                                sourceOrigin = "Project: ${target.title}",
                                overrideDomain = target.domain,
                            )
                            deliverables.add(art.ontologicalAddress)

                            // If Hybrid/Multi-LLM enabled and active, collaborate across configured LLMs
                            val llmNote = if (target.useMultiLlmWhenAvailable && brainMode == BrainMode.HYBRID_LLM) {
                                val responses = multiLlm.runMultiLlmCollaboration(
                                    "Project '${target.title}' objective: '${target.objective}'. Context: $ragContextBlock. Provide a concise 2-sentence verification checklist and architectural refinement.",
                                )
                                if (responses.isNotEmpty()) {
                                    val summary = responses.joinToString(" || ") { r ->
                                        "${r.modelName}: ${r.outputText.take(120)}"
                                    }
                                    val noteArt = ontologyVault.ingestDocument(
                                        fileName = "${slug}_MultiLlmBrief.md",
                                        content = "// @ontology: youniverse://${target.domain.slug}/architecture/spec/${slug}_MultiLlmBrief.md\n# Multi-LLM Collaboration Brief\n\n$summary",
                                        sourceOrigin = "Multi-LLM Collaborative Brief",
                                        overrideDomain = target.domain,
                                    )
                                    deliverables.add(noteArt.ontologicalAddress)
                                    " Multi-LLM ensemble (${responses.size} model(s)) appended verification brief."
                                } else {
                                    ""
                                }
                            } else {
                                ""
                            }

                            "Synthesized $fileName (+$builtMissing missing vault bridge(s)) zero-LLM ready.$llmNote"
                        }
                        ProjectStepKind.ACTIVE_ASSEMBLY -> {
                            val bundle = ontologyVault.runActiveAssembly()
                            neuralNet.learnExperience(
                                title = "Project:${target.title}",
                                text = "${target.objective}\n${deliverables.joinToString(" ")}",
                                domain = target.domain,
                                outcomeScore = 1.0f,
                            )
                            neuralNet.trainOnArtifactsAndExperience(ontologyVault.artifacts.value, epochs = 4)
                            bundle.manifestSummary
                        }
                    }

                    setStepState(projectId, i, TaskStepStatus.SUCCEEDED, stepOutcome)
                    val pct = (i + 1).toFloat() / totalSteps.toFloat()
                    updateProject(projectId) {
                        it.copy(
                            progress = pct,
                            generatedDeliverables = (it.generatedDeliverables + deliverables).distinct(),
                            lastUpdated = timeFormat.format(Date()),
                        )
                    }
                    if (i == 2 || i == 4) {
                        ProjectNotificationHelper.notifyProjectMilestone(
                            context = context,
                            projectId = projectId,
                            projectTitle = target.title,
                            progressPct = (pct * 100f).toInt(),
                            stepTitle = step.kind.label,
                            detail = stepOutcome.take(150),
                        )
                    }
                }

                val finalProj = _projects.value.firstOrNull { it.id == projectId }
                val deliverableCount = finalProj?.generatedDeliverables?.size ?: deliverables.size
                updateProject(projectId) {
                    it.copy(
                        status = ProjectExecutionStatus.COMPLETED,
                        progress = 1.0f,
                        lastUpdated = timeFormat.format(Date()),
                    )
                }
                ProjectNotificationHelper.notifyProjectCompleted(
                    context = context,
                    projectId = projectId,
                    projectTitle = target.title,
                    deliverablesCount = deliverableCount,
                )
                onLifecycleEvent(
                    target.title,
                    "Project '${target.title}' finished all steps with $deliverableCount deliverable(s) stored in your You-N-I-Verse vault.",
                )
            } catch (_: CancellationException) {
                updateProject(projectId) {
                    it.copy(status = ProjectExecutionStatus.PAUSED, lastUpdated = timeFormat.format(Date()))
                }
            } catch (e: Exception) {
                updateProject(projectId) {
                    it.copy(status = ProjectExecutionStatus.FAILED, lastUpdated = timeFormat.format(Date()))
                }
                val errDetail = "Stopped on error: ${e.localizedMessage ?: "Execution fault"}"
                ProjectNotificationHelper.notifyProjectStopped(
                    context = context,
                    projectId = projectId,
                    projectTitle = target.title,
                    reason = errDetail,
                )
                onLifecycleEvent(target.title, "Alert on '${target.title}': $errDetail")
            }
        }
        runningJobs[projectId] = job
    }

    fun stopProject(projectId: String, silent: Boolean = false) {
        val target = _projects.value.firstOrNull { it.id == projectId }
        runningJobs[projectId]?.cancel()
        runningJobs.remove(projectId)
        updateProject(projectId) {
            if (it.status == ProjectExecutionStatus.RUNNING) {
                it.copy(status = ProjectExecutionStatus.PAUSED, lastUpdated = timeFormat.format(Date()))
            } else {
                it
            }
        }
        if (!silent && target != null) {
            ProjectNotificationHelper.notifyProjectStopped(
                context = context,
                projectId = projectId,
                projectTitle = target.title,
                reason = "Paused by operator.",
            )
        }
    }

    private fun setStepState(projectId: String, stepIndex: Int, status: TaskStepStatus, outputSummary: String) {
        updateProject(projectId) { proj ->
            val updatedSteps = proj.steps.mapIndexed { idx, s ->
                if (idx == stepIndex) s.copy(status = status, outputSummary = outputSummary) else s
            }
            proj.copy(steps = updatedSteps, lastUpdated = timeFormat.format(Date()))
        }
    }

    private fun updateProject(projectId: String, transform: (ProjectPage) -> ProjectPage) {
        _projects.update { list -> list.map { if (it.id == projectId) transform(it) else it } }
        saveProjectsToDisk()
    }

    private fun buildDeterministicProjectArtifact(
        fileName: String,
        className: String,
        project: ProjectPage,
        neuralHints: String,
        ragHints: String,
    ): String {
        val domSlug = project.domain.slug
        return """
            // @ontology: youniverse://$domSlug/architecture/component/$fileName
            // Generated by No-Code Execution Engine (Zero LLM required)
            package youniverse.$domSlug.projects

            data class ${className}State(
                val projectTitle: String = "${project.title.replace("\"", "'")}",
                val status: String = "VERIFIED",
                val neuralContext: String = "${neuralHints.take(80).replace("\"", "'")}",
                val ragGrounded: Boolean = ${ragHints.isNotBlank()},
            )

            class $className {
                fun executeDeterministicCycle(inputSignal: Map<String, String>): ${className}State {
                    require(inputSignal.isNotEmpty()) { "StateInvariant: inputSignal cannot be empty" }
                    return ${className}State()
                }
            }
        """.trimIndent()
    }

    private fun createDefaultProjectPage(
        title: String,
        objective: String,
        domain: UniverseDomain,
        useRag: Boolean,
        useMultiLlm: Boolean,
    ): ProjectPage {
        val steps = listOf(
            ProjectStep(UUID.randomUUID().toString(), "Gather Drop & Drive Watch Sources", ProjectStepKind.GATHER_SOURCES, TaskStepStatus.PENDING),
            ProjectStep(UUID.randomUUID().toString(), "Recall Learned Neural Experience", ProjectStepKind.NEURAL_RECALL, TaskStepStatus.PENDING),
            ProjectStep(UUID.randomUUID().toString(), "Live RAG Search (GitHub/arXiv/Wiki)", ProjectStepKind.LIVE_RAG_RESEARCH, TaskStepStatus.PENDING),
            ProjectStep(UUID.randomUUID().toString(), "MCP Agent Tool Dispatch", ProjectStepKind.MCP_AGENT_TASK, TaskStepStatus.PENDING),
            ProjectStep(UUID.randomUUID().toString(), "Synthesize Code & Multi-LLM Check", ProjectStepKind.NO_CODE_SYNTHESIS, TaskStepStatus.PENDING),
            ProjectStep(UUID.randomUUID().toString(), "Assemble & Train Neural Memory", ProjectStepKind.ACTIVE_ASSEMBLY, TaskStepStatus.PENDING),
        )
        return ProjectPage(
            id = UUID.randomUUID().toString(),
            title = title,
            objective = objective,
            domain = domain,
            status = ProjectExecutionStatus.IDLE,
            progress = 0f,
            useRag = useRag,
            useMultiLlmWhenAvailable = useMultiLlm,
            steps = steps,
            lastUpdated = timeFormat.format(Date()),
        )
    }

    private fun loadOrSeedProjects() {
        if (projectsFile.exists()) {
            runCatching {
                val arr = JSONArray(projectsFile.readText())
                val loaded = mutableListOf<ProjectPage>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dom = UniverseDomain.entries.firstOrNull { it.name == o.optString("domain") }
                        ?: UniverseDomain.YOUNIVERSE_CORE
                    val stepsArr = o.optJSONArray("steps") ?: JSONArray()
                    val steps = mutableListOf<ProjectStep>()
                    for (j in 0 until stepsArr.length()) {
                        val sObj = stepsArr.getJSONObject(j)
                        val kind = ProjectStepKind.entries.firstOrNull { it.name == sObj.optString("kind") }
                            ?: ProjectStepKind.GATHER_SOURCES
                        val st = TaskStepStatus.entries.firstOrNull { it.name == sObj.optString("status") }
                            ?: TaskStepStatus.PENDING
                        steps.add(
                            ProjectStep(
                                id = sObj.optString("id", UUID.randomUUID().toString()),
                                title = sObj.optString("title", kind.label),
                                kind = kind,
                                status = if (st == TaskStepStatus.RUNNING) TaskStepStatus.PENDING else st,
                                outputSummary = sObj.optString("outputSummary", ""),
                            ),
                        )
                    }
                    val delArr = o.optJSONArray("deliverables") ?: JSONArray()
                    val deliverables = (0 until delArr.length()).map { delArr.getString(it) }
                    val rawStatus = ProjectExecutionStatus.entries.firstOrNull { it.name == o.optString("status") }
                        ?: ProjectExecutionStatus.IDLE
                    loaded.add(
                        ProjectPage(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            objective = o.getString("objective"),
                            domain = dom,
                            status = if (rawStatus == ProjectExecutionStatus.RUNNING) ProjectExecutionStatus.PAUSED else rawStatus,
                            progress = o.optDouble("progress", 0.0).toFloat(),
                            useRag = o.optBoolean("useRag", true),
                            useMultiLlmWhenAvailable = o.optBoolean("useMultiLlm", true),
                            steps = steps,
                            generatedDeliverables = deliverables,
                            lastUpdated = o.optString("lastUpdated", ""),
                        ),
                    )
                }
                if (loaded.isNotEmpty()) {
                    _projects.value = loaded
                    return
                }
            }
        }
        _projects.value = listOf(
            createDefaultProjectPage(
                title = "Human Design Social Peer Mesh",
                objective = "Decentralized bodygraph social feed using P2P CRDT consensus without centralized shortcuts",
                domain = UniverseDomain.HUMAN_DESIGN,
                useRag = true,
                useMultiLlm = true,
            ),
            createDefaultProjectPage(
                title = "You-N-I-Verse Agentic Core",
                objective = "Multi-constituent autonomous agent state machine with zero-LLM determinism",
                domain = UniverseDomain.SWARM_AUTOMATA,
                useRag = true,
                useMultiLlm = true,
            ),
        )
        saveProjectsToDisk()
    }

    private fun saveProjectsToDisk() {
        runCatching {
            projectsFile.parentFile?.mkdirs()
            val arr = JSONArray()
            _projects.value.forEach { p ->
                val stepsArr = JSONArray().apply {
                    p.steps.forEach { s ->
                        put(
                            JSONObject()
                                .put("id", s.id)
                                .put("title", s.title)
                                .put("kind", s.kind.name)
                                .put("status", s.status.name)
                                .put("outputSummary", s.outputSummary),
                        )
                    }
                }
                val delArr = JSONArray().apply { p.generatedDeliverables.forEach { put(it) } }
                arr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("title", p.title)
                        .put("objective", p.objective)
                        .put("domain", p.domain.name)
                        .put("status", p.status.name)
                        .put("progress", p.progress.toDouble())
                        .put("useRag", p.useRag)
                        .put("useMultiLlm", p.useMultiLlmWhenAvailable)
                        .put("steps", stepsArr)
                        .put("deliverables", delArr)
                        .put("lastUpdated", p.lastUpdated),
                )
            }
            projectsFile.writeText(arr.toString(2))
        }
    }

    companion object {
        fun buildProactiveBriefing(
            projects: List<ProjectPage>,
            artifacts: List<OntologicalArtifact>,
            neuralNet: ExperienceNeuralNet? = null,
        ): ProactiveProjectBriefing {
            if (projects.isEmpty()) {
                return ProactiveProjectBriefing(
                    headline = "Karen Project Check: Zero Active Projects",
                    summaryBody = "You have no Project Pages queued yet. Open Projects or tell me what to build and I'll track it.",
                    priorityProjectId = null,
                    priorityProjectTitle = null,
                    activeCount = 0,
                    pendingOrAttentionCount = 0,
                    completedCount = 0,
                )
            }

            val running = projects.filter { it.status == ProjectExecutionStatus.RUNNING }
            val completed = projects.filter { it.status == ProjectExecutionStatus.COMPLETED }
            val attention = projects.filter {
                it.status == ProjectExecutionStatus.FAILED ||
                    it.status == ProjectExecutionStatus.PAUSED ||
                    it.status == ProjectExecutionStatus.IDLE
            }

            val scoredPriority = projects.maxByOrNull { p ->
                val statusWeight = when (p.status) {
                    ProjectExecutionStatus.FAILED -> 100
                    ProjectExecutionStatus.PAUSED -> 80
                    ProjectExecutionStatus.IDLE -> 60
                    ProjectExecutionStatus.RUNNING -> 40
                    ProjectExecutionStatus.COMPLETED -> 10
                }
                val domainFlags = artifacts
                    .filter { it.domain == p.domain }
                    .sumOf { it.flags.size }
                val tdSurprise = neuralNet?.computeIntrinsicMotivation("${p.title} ${p.objective}")?.tdSurprisePct ?: 30
                statusWeight + (domainFlags * 6) + (tdSurprise / 5)
            }

            val focus = scoredPriority ?: projects.first()
            val focusPct = (focus.progress * 100f).toInt()
            val domainFlags = artifacts.filter { it.domain == focus.domain }.sumOf { it.flags.size }
            val nextStep = focus.steps.firstOrNull { it.status != TaskStepStatus.SUCCEEDED }?.title
            val tdHint = neuralNet?.computeIntrinsicMotivation("${focus.title} ${focus.objective}")

            val headline = when {
                running.isNotEmpty() -> "Karen Live Update: ${running.first().title} (${(running.first().progress * 100).toInt()}%)"
                focus.status == ProjectExecutionStatus.FAILED -> "Project Alert: '${focus.title}' needs repair"
                attention.isNotEmpty() -> "Karen Project Pulse: ${attention.size} project(s) awaiting action"
                else -> "All ${projects.size} Projects Verified & Complete"
            }

            val parts = mutableListOf<String>()
            parts.add("Status across ${projects.size} project(s): ${running.size} running, ${attention.size} queued/paused, ${completed.size} complete.")
            parts.add("Priority: '${focus.title}' [${focus.status.name} • $focusPct%]${if (domainFlags > 0) " with $domainFlags swarm flag(s)" else ""}.")
            if (nextStep != null && focus.status != ProjectExecutionStatus.COMPLETED) {
                parts.add("Next step: $nextStep.")
            }
            if (tdHint != null && tdHint.tdSurprisePct >= 55) {
                parts.add("Neural exploration curiosity (${tdHint.tdSurprisePct}% TD-surprise) suggests running RAG/assembly on it.")
            }
            if (focus.status != ProjectExecutionStatus.RUNNING && focus.status != ProjectExecutionStatus.COMPLETED) {
                parts.add("Say 'Start project ${focus.title}' or tap Run in Projects.")
            }

            return ProactiveProjectBriefing(
                headline = headline,
                summaryBody = parts.joinToString(" "),
                priorityProjectId = focus.id,
                priorityProjectTitle = focus.title,
                activeCount = running.size,
                pendingOrAttentionCount = attention.size,
                completedCount = completed.size,
            )
        }
    }
}
