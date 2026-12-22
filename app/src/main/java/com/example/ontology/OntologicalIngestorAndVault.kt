package com.example.ontology

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.constituents.MultiConstituentEngine
import com.example.departments.DepartmentWorkflowEngine
import com.example.model.AutomatonServiceProfile
import com.example.model.ConstituentAgentState
import com.example.model.ConstituentRole
import com.example.model.ConstituentStatus
import com.example.model.CrossScalePattern
import com.example.model.DepartmentMilestone
import com.example.model.DepartmentTask
import com.example.model.DiscrepancySeverity
import com.example.model.EngineeringDepartment
import com.example.model.GoalStatus
import com.example.model.LearnedKnowledgeConcept
import com.example.model.MountedProjectSource
import com.example.model.OntologicalArtifact
import com.example.model.SwarmCollaborationEvent
import com.example.model.SynthesizedPieceProposal
import com.example.model.SystemGoalNode
import com.example.model.UniverseAssemblyBundle
import com.example.model.UniverseDomain
import com.example.model.WatchedDriveLocation
import com.example.neural.ExperienceNeuralNet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class OntologicalIngestorAndVault(private val context: Context) {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val vaultDir: File get() = File(context.filesDir, "youniverse_vault")
    private val indexFile: File get() = File(vaultDir, "ontology_index.json")
    private val watchersFile: File get() = File(vaultDir, "watchers.json")
    private val goalsFile: File get() = File(vaultDir, "goals.json")

    private val watcherScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seenWatcherFiles = mutableMapOf<String, Long>()
    private var optimizationBoost = 0

    val neuralNet = ExperienceNeuralNet(vaultDir)

    private val _artifacts = MutableStateFlow<List<OntologicalArtifact>>(emptyList())
    val artifacts: StateFlow<List<OntologicalArtifact>> = _artifacts.asStateFlow()

    private val _departmentTasks = MutableStateFlow<List<DepartmentTask>>(emptyList())
    val departmentTasks: StateFlow<List<DepartmentTask>> = _departmentTasks.asStateFlow()

    private val _milestones = MutableStateFlow<List<DepartmentMilestone>>(emptyList())
    val milestones: StateFlow<List<DepartmentMilestone>> = _milestones.asStateFlow()

    private val _constituents = MutableStateFlow(initialConstituents())
    val constituents: StateFlow<List<ConstituentAgentState>> = _constituents.asStateFlow()

    private val _collaborationEvents = MutableStateFlow<List<SwarmCollaborationEvent>>(emptyList())
    val collaborationEvents: StateFlow<List<SwarmCollaborationEvent>> = _collaborationEvents.asStateFlow()

    private val _latestAssembly = MutableStateFlow<UniverseAssemblyBundle?>(null)
    val latestAssembly: StateFlow<UniverseAssemblyBundle?> = _latestAssembly.asStateFlow()

    private val _watchedLocations = MutableStateFlow<List<WatchedDriveLocation>>(emptyList())
    val watchedLocations: StateFlow<List<WatchedDriveLocation>> = _watchedLocations.asStateFlow()

    private val _crossScalePatterns = MutableStateFlow<List<CrossScalePattern>>(emptyList())
    val crossScalePatterns: StateFlow<List<CrossScalePattern>> = _crossScalePatterns.asStateFlow()

    private val _learnedConcepts = MutableStateFlow<List<LearnedKnowledgeConcept>>(emptyList())
    val learnedConcepts: StateFlow<List<LearnedKnowledgeConcept>> = _learnedConcepts.asStateFlow()

    private val _synthesizedProposals = MutableStateFlow<List<SynthesizedPieceProposal>>(emptyList())
    val synthesizedProposals: StateFlow<List<SynthesizedPieceProposal>> = _synthesizedProposals.asStateFlow()

    private val _goals = MutableStateFlow<List<SystemGoalNode>>(emptyList())
    val goals: StateFlow<List<SystemGoalNode>> = _goals.asStateFlow()

    private val _automataProfiles = MutableStateFlow<List<AutomatonServiceProfile>>(emptyList())
    val automataProfiles: StateFlow<List<AutomatonServiceProfile>> = _automataProfiles.asStateFlow()

    private val explicitGoals = mutableListOf<SystemGoalNode>()

    init {
        loadWatchersFromDisk()
        loadGoalsFromDisk()
        loadOrSeedVault()
        startWatcherLoop()
    }

    private fun loadOrSeedVault() {
        vaultDir.mkdirs()
        if (indexFile.exists()) {
            runCatching {
                val loaded = readIndexFromDisk()
                if (loaded.isNotEmpty()) {
                    _artifacts.value = loaded
                    refreshDepartmentsAndConstituents()
                    recordEvent(
                        ConstituentRole.ONTOLOGIST,
                        null,
                        "Loaded ${loaded.size} persistent artifact(s) from vault.",
                    )
                    return
                }
            }
        }
        // Seed 3 domain starter files so every department & cross-check discrepancy is immediately visible
        val starters = listOf(
            Triple(
                "GateChannelResolver.kt",
                UniverseDomain.HUMAN_DESIGN,
                """
                package youniverse.humandesign.social

                data class BodygraphGate(val number: Int, val name: String, val center: String)

                class GateChannelResolver {
                    fun resolveAuthorityMatch(userGates: List<Int>, peerGates: List<Int>): List<Int> {
                        // TODO: implement harmonic channel bridge without shortcut
                        try {
                            return userGates.intersect(peerGates.toSet()).toList()
                        } catch (e: Exception) {}
                        return emptyList()
                    }
                }
                """.trimIndent(),
            ),
            Triple(
                "SwarmPeerMeshNode.kt",
                UniverseDomain.SWARM_AUTOMATA,
                """
                package youniverse.swarm.mesh

                class SwarmPeerMeshNode {
                    val bootstrapEndpoint = "http://localhost:8080/mesh"
                    fun syncStateVector(peerId: String): Boolean {
                        return peerId.isNotBlank()
                    }
                }
                """.trimIndent(),
            ),
            Triple(
                "UniverseContract.kt",
                UniverseDomain.YOUNIVERSE_CORE,
                """
                // @ontology: youniverse://youniverse_core/architecture/protocol/UniverseContract.kt
                package youniverse.core.protocol

                interface UniverseContract {
                    val domainSlug: String
                    fun verifyIntegrity(): Boolean
                }
                """.trimIndent(),
            ),
        )
        for ((name, domain, code) in starters) {
            ingestSynchronously(name, code, "Starter Seed", domain)
        }
    }

    suspend fun ingestDocument(
        fileName: String,
        content: String,
        sourceOrigin: String,
        overrideDomain: UniverseDomain? = null,
    ): OntologicalArtifact = withContext(Dispatchers.IO) {
        ingestSynchronously(fileName, content, sourceOrigin, overrideDomain)
    }

    suspend fun ingestFromSafFile(uri: Uri, overrideDomain: UniverseDomain? = null): OntologicalArtifact? =
        withContext(Dispatchers.IO) {
            val name = queryDisplayName(uri) ?: "ingested_doc.kt"
            val content = readTextFromUri(uri) ?: return@withContext null
            ingestSynchronously(name, content, "Phone/Drive SAF", overrideDomain)
        }

    suspend fun ingestFromSafFolder(treeUri: Uri): List<OntologicalArtifact> =
        withContext(Dispatchers.IO) {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val ingested = mutableListOf<OntologicalArtifact>()

            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext() && ingested.size < 20) {
                    val childId = cursor.getString(idIdx) ?: continue
                    val childName = cursor.getString(nameIdx) ?: "file.txt"
                    val mime = cursor.getString(mimeIdx).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val content = readTextFromUri(childUri) ?: continue
                    ingested.add(ingestSynchronously(childName, content, "Phone/Drive Folder", null))
                }
            }
            ingested
        }

    suspend fun ingestMountedSource(source: MountedProjectSource): List<OntologicalArtifact> =
        withContext(Dispatchers.IO) {
            source.files.map { file ->
                ingestSynchronously(file.name, file.contentPreview, "Mounted: ${source.name}", null)
            }
        }

    suspend fun ingestDroppedFiles(uris: List<Uri>, originLabel: String = "Central Drop Zone"): Int =
        withContext(Dispatchers.IO) {
            var count = 0
            for (uri in uris) {
                val name = queryDisplayName(uri) ?: "dropped_${count + 1}.txt"
                val content = readTextFromUri(uri) ?: continue
                if (content.isNotBlank()) {
                    ingestSynchronously(name, content, originLabel, null)
                    count++
                }
            }
            count
        }

    suspend fun ingestSharedText(text: String, sourceLabel: String = "Other App Share"): OntologicalArtifact =
        withContext(Dispatchers.IO) {
            val cleanTitle = text.lineSequence().firstOrNull { it.isNotBlank() }
                ?.replace(Regex("[^A-Za-z0-9]"), "")
                ?.take(22)
                ?.ifBlank { "SharedDrop" } ?: "SharedDrop"
            val ext = if ("class " in text || "fun " in text || "interface " in text) "kt" else "md"
            ingestSynchronously("${cleanTitle}.$ext", text, sourceLabel, null)
        }

    suspend fun registerSafWatcher(treeUri: Uri): WatchedDriveLocation = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val uriStr = treeUri.toString()
        val displayName = treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Drive / Folder" } ?: "Drive / Folder"
        val sourceKind = if ("google" in uriStr.lowercase() || "docs" in uriStr.lowercase()) {
            "Google Drive SAF"
        } else {
            "Device Folder SAF"
        }
        val watcher = WatchedDriveLocation(
            uriString = uriStr,
            displayName = displayName,
            sourceKind = sourceKind,
            lastScanAt = "Pending…",
            filesCaptured = 0,
            isActive = true,
        )
        _watchedLocations.update { list ->
            listOf(watcher) + list.filterNot { it.uriString == uriStr }
        }
        persistWatchersToDisk()
        scanWatcherInternal(watcher)
    }

    suspend fun removeSafWatcher(uriString: String) = withContext(Dispatchers.IO) {
        _watchedLocations.update { list -> list.filterNot { it.uriString == uriString } }
        persistWatchersToDisk()
        refreshDepartmentsAndConstituents()
    }

    suspend fun scanAllWatchersNow(): Int = withContext(Dispatchers.IO) {
        var totalNew = 0
        for (w in _watchedLocations.value.filter { it.isActive }) {
            val prev = w.filesCaptured
            val updated = scanWatcherInternal(w)
            totalNew += (updated.filesCaptured - prev).coerceAtLeast(0)
        }
        totalNew
    }

    private fun scanWatcherInternal(watcher: WatchedDriveLocation): WatchedDriveLocation {
        var captured = 0
        val treeUri = Uri.parse(watcher.uriString)
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext() && captured < 25) {
                    val childId = cursor.getString(idIdx) ?: continue
                    val childName = cursor.getString(nameIdx) ?: continue
                    val mime = cursor.getString(mimeIdx).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val modTs = if (modIdx >= 0) cursor.getLong(modIdx) else System.currentTimeMillis()
                    val cacheKey = "${watcher.uriString}::$childId"
                    if (seenWatcherFiles[cacheKey] == modTs) continue

                    val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val content = readTextFromUri(childUri) ?: continue
                    if (content.isNotBlank()) {
                        seenWatcherFiles[cacheKey] = modTs
                        ingestSynchronously(childName, content, "Watcher: ${watcher.displayName}", null)
                        captured++
                    }
                }
            }
        }
        val updated = watcher.copy(
            lastScanAt = timeFormat.format(Date()),
            filesCaptured = watcher.filesCaptured + captured,
        )
        _watchedLocations.update { list ->
            list.map { if (it.uriString == watcher.uriString) updated else it }
        }
        persistWatchersToDisk()
        if (captured > 0) {
            recordEvent(
                ConstituentRole.ONTOLOGIST,
                ConstituentRole.ARCHITECT,
                "Watcher '${watcher.displayName}' captured $captured new/updated piece(s) from Drive/Storage.",
            )
        }
        return updated
    }

    private fun startWatcherLoop() {
        watcherScope.launch {
            while (isActive) {
                delay(18_000L)
                val active = _watchedLocations.value.filter { it.isActive }
                if (active.isNotEmpty()) {
                    for (w in active) {
                        scanWatcherInternal(w)
                    }
                }
            }
        }
    }

    suspend fun addGoal(title: String, domainOverride: UniverseDomain? = null): SystemGoalNode =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim()
            val dom = domainOverride ?: UniversalPrimitiveEngine.inferDomainFromText(cleanTitle)
            val prim = UniversalPrimitiveEngine.inferPrimitiveFromText(cleanTitle)
            val goal = SystemGoalNode(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                domain = dom,
                primaryPrimitive = prim,
                priority = 1,
                readinessPct = 40,
                linkedAddresses = emptyList(),
                missingPieceHints = emptyList(),
                status = GoalStatus.ACTIVE,
                origin = "Operator Goal",
            )
            explicitGoals.add(0, goal)
            persistGoalsToDisk()
            refreshDepartmentsAndConstituents()
            recordEvent(
                ConstituentRole.ONTOLOGIST,
                ConstituentRole.ASSEMBLER,
                "Goal organized: '$cleanTitle' -> ${dom.title} (${prim.title}).",
            )
            goal
        }

    suspend fun synthesizeMissingPiece(proposalId: String): OntologicalArtifact? = withContext(Dispatchers.IO) {
        val proposal = _synthesizedProposals.value.firstOrNull { it.id == proposalId } ?: return@withContext null
        val created = ingestSynchronously(
            fileName = proposal.fileName,
            content = proposal.generatedCode,
            sourceOrigin = "Synthesized (${proposal.primitive.title})",
            overrideDomain = proposal.targetDomain,
        )
        recordEvent(
            ConstituentRole.ASSEMBLER,
            ConstituentRole.ARCHITECT,
            "Synthesized missing piece '${proposal.fileName}' to satisfy ${proposal.primitive.title}.",
        )
        created
    }

    suspend fun synthesizeAllMissingPieces(): Int = withContext(Dispatchers.IO) {
        val pending = _synthesizedProposals.value.filter { !it.alreadyCreated }
        var createdCount = 0
        for (proposal in pending) {
            ingestSynchronously(
                fileName = proposal.fileName,
                content = proposal.generatedCode,
                sourceOrigin = "Synthesized (${proposal.primitive.title})",
                overrideDomain = proposal.targetDomain,
            )
            createdCount++
        }
        if (createdCount > 0) {
            recordEvent(
                ConstituentRole.ASSEMBLER,
                ConstituentRole.ONTOLOGIST,
                "Autonomous Knowledge Synthesis built $createdCount missing piece(s) from learned vault contracts.",
            )
        }
        createdCount
    }

    suspend fun solveSystemIssuesWithPrimitives(): String = withContext(Dispatchers.IO) {
        // 1. Repair all structural/LLM shortcut flags across artifacts
        var repaired = 0
        val current = _artifacts.value
        val updatedList = current.map { art ->
            val outcome = MultiConstituentEngine.repairArtifactDeterministically(art)
            if (outcome.repairedNotes.isNotEmpty()) repaired++
            val reAudit = MultiConstituentEngine.analyzeAndCrossCheck(art.id, art.fileName, outcome.updatedContent, art.domain)
            art.copy(
                content = outcome.updatedContent,
                lineCount = outcome.updatedContent.lines().size,
                sha256Short = reAudit.sha256Short,
                integrityScore = reAudit.integrityScore,
                flags = reAudit.flags,
                repairedByAssembler = art.repairedByAssembler || outcome.repairedNotes.isNotEmpty(),
            )
        }
        _artifacts.value = updatedList
        persistAllToDisk()
        refreshDepartmentsAndConstituents()

        // 2. Synthesize any missing cross-scale bridges or orphan interface implementations
        val built = synthesizeAllMissingPieces()
        val remainingUnresolved = _crossScalePatterns.value.count { !it.isResolved }
        val summary = "Primitive Self-Healing resolved issues across scales: $repaired artifact(s) repaired, $built missing piece(s) synthesized, $remainingUnresolved unresolved primitive(s)."
        recordEvent(
            ConstituentRole.ARCHITECT,
            ConstituentRole.ASSEMBLER,
            summary,
            isAlert = remainingUnresolved > 0,
        )
        summary
    }

    suspend fun optimizeAllAutomata(): String = withContext(Dispatchers.IO) {
        val solveSummary = solveSystemIssuesWithPrimitives()
        optimizationBoost = (optimizationBoost + 4).coerceAtMost(12)
        runSwarmAuditAll()
        refreshDepartmentsAndConstituents()
        val avgScore = _automataProfiles.value.let { list ->
            if (list.isEmpty()) 100 else list.sumOf { it.qualityScore } / list.size
        }
        val msg = "Optimized ${_automataProfiles.value.size} individual automata (Avg Quality: $avgScore%). $solveSummary"
        recordEvent(
            ConstituentRole.ARCHITECT,
            ConstituentRole.ONTOLOGIST,
            msg,
        )
        msg
    }

    suspend fun runSwarmAuditAll(): Int = withContext(Dispatchers.IO) {
        val current = _artifacts.value
        val reAudited = current.map { existing ->
            val audit = MultiConstituentEngine.analyzeAndCrossCheck(
                artifactId = existing.id,
                fileName = existing.fileName,
                content = existing.content,
                overrideDomain = existing.domain,
            )
            existing.copy(
                ontologicalAddress = audit.ontologicalAddress,
                department = audit.department,
                layer = audit.layer,
                vaultRelativePath = audit.vaultRelativePath,
                sha256Short = audit.sha256Short,
                integrityScore = audit.integrityScore,
                flags = audit.flags,
            )
        }
        _artifacts.value = reAudited
        persistAllToDisk()
        refreshDepartmentsAndConstituents()

        val totalFlags = reAudited.sumOf { it.flags.size }
        recordEvent(
            ConstituentRole.LOGIC_SENTINEL,
            ConstituentRole.ARCHITECT,
            "Full Swarm cross-check finished across ${reAudited.size} artifacts ($totalFlags flags).",
            isAlert = totalFlags > 0,
        )
        totalFlags
    }

    suspend fun repairArtifact(artifactId: String): OntologicalArtifact? = withContext(Dispatchers.IO) {
        val target = _artifacts.value.firstOrNull { it.id == artifactId } ?: return@withContext null
        val repair = MultiConstituentEngine.repairArtifactDeterministically(target)
        val reAudit = MultiConstituentEngine.analyzeAndCrossCheck(
            artifactId = target.id,
            fileName = target.fileName,
            content = repair.updatedContent,
            overrideDomain = target.domain,
        )
        val updated = target.copy(
            content = repair.updatedContent,
            lineCount = repair.updatedContent.lines().size,
            sha256Short = reAudit.sha256Short,
            integrityScore = reAudit.integrityScore,
            flags = reAudit.flags,
            repairedByAssembler = true,
        )
        _artifacts.update { list -> list.map { if (it.id == artifactId) updated else it } }
        persistArtifactFile(updated)
        persistIndexToDisk()
        neuralNet.learnExperience(updated.fileName, updated.content, updated.domain, updated.integrityScore / 100f)
        refreshDepartmentsAndConstituents()

        recordEvent(
            ConstituentRole.ASSEMBLER,
            ConstituentRole.LOGIC_SENTINEL,
            "Repaired '${updated.fileName}' (${repair.repairedNotes.size} fixes). New score: ${updated.integrityScore}%.",
        )
        updated
    }

    suspend fun runActiveAssembly(): UniverseAssemblyBundle = withContext(Dispatchers.IO) {
        val bundle = MultiConstituentEngine.assembleUniverse(_artifacts.value)
        // Persist every assembled output file in filesDir/youniverse_vault/assembled/...
        for (out in bundle.outputFiles) {
            val f = File(vaultDir, out.relativePath)
            f.parentFile?.mkdirs()
            f.writeText(out.content)
        }
        // Also update repaired artifacts in place
        val repairedList = _artifacts.value.map { art ->
            val repair = MultiConstituentEngine.repairArtifactDeterministically(art)
            val reAudit = MultiConstituentEngine.analyzeAndCrossCheck(art.id, art.fileName, repair.updatedContent, art.domain)
            art.copy(
                content = repair.updatedContent,
                lineCount = repair.updatedContent.lines().size,
                sha256Short = reAudit.sha256Short,
                integrityScore = reAudit.integrityScore,
                flags = reAudit.flags,
                repairedByAssembler = repair.repairedNotes.isNotEmpty() || art.repairedByAssembler,
            )
        }
        _artifacts.value = repairedList
        persistAllToDisk()
        refreshDepartmentsAndConstituents()
        _latestAssembly.value = bundle

        recordEvent(
            ConstituentRole.ASSEMBLER,
            ConstituentRole.ONTOLOGIST,
            bundle.manifestSummary,
            isAlert = bundle.unresolvedCriticalCount > 0,
        )
        bundle
    }

    suspend fun exportAssemblyToUri(targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val bundle = _latestAssembly.value ?: runActiveAssembly()
        return@withContext runCatching {
            val exportObj = JSONObject()
                .put("bundleId", bundle.id)
                .put("assembledAt", bundle.assembledAt)
                .put("summary", bundle.manifestSummary)
                .put(
                    "files",
                    JSONArray().apply {
                        bundle.outputFiles.forEach { file ->
                            put(
                                JSONObject()
                                    .put("path", file.relativePath)
                                    .put("ontologicalAddress", file.ontologicalAddress)
                                    .put("domain", file.domain.slug)
                                    .put("content", file.content),
                            )
                        }
                    },
                )
            context.contentResolver.openOutputStream(targetUri)?.bufferedWriter()?.use { writer ->
                writer.write(exportObj.toString(2))
            }
            true
        }.getOrDefault(false)
    }

    private fun ingestSynchronously(
        fileName: String,
        content: String,
        sourceOrigin: String,
        overrideDomain: UniverseDomain?,
    ): OntologicalArtifact {
        val id = UUID.randomUUID().toString()
        val audit = MultiConstituentEngine.analyzeAndCrossCheck(id, fileName, content, overrideDomain)
        val ts = timeFormat.format(Date())

        val artifact = OntologicalArtifact(
            id = id,
            fileName = fileName,
            ontologicalAddress = audit.ontologicalAddress,
            domain = audit.domain,
            department = audit.department,
            layer = audit.layer,
            sourceOrigin = sourceOrigin,
            vaultRelativePath = audit.vaultRelativePath,
            sha256Short = audit.sha256Short,
            lineCount = content.lines().size,
            integrityScore = audit.integrityScore,
            content = content,
            ingestedAt = ts,
            flags = audit.flags,
        )

        _artifacts.update { current ->
            listOf(artifact) + current.filterNot { it.ontologicalAddress == artifact.ontologicalAddress }
        }
        persistArtifactFile(artifact)
        persistIndexToDisk()
        neuralNet.learnExperience(artifact.fileName, artifact.content, artifact.domain, artifact.integrityScore / 100f)
        refreshDepartmentsAndConstituents()

        val hasCritical = audit.flags.any { it.severity == DiscrepancySeverity.CRITICAL }
        recordEvent(
            ConstituentRole.ONTOLOGIST,
            ConstituentRole.LOGIC_SENTINEL,
            "Ingested '${artifact.fileName}' -> ${artifact.ontologicalAddress} (Integrity ${artifact.integrityScore}%)",
            isAlert = hasCritical,
        )
        if (hasCritical) {
            recordEvent(
                ConstituentRole.LOGIC_SENTINEL,
                ConstituentRole.ASSEMBLER,
                "ESCALATED '${artifact.fileName}' in ${artifact.department.title}: ${audit.flags.first().message}",
                isAlert = true,
            )
        }
        return artifact
    }

    private fun refreshDepartmentsAndConstituents() {
        val arts = _artifacts.value
        val (tasks, milestones) = DepartmentWorkflowEngine.buildDepartmentState(arts, _departmentTasks.value)
        _departmentTasks.value = tasks
        _milestones.value = milestones

        val allFlags = arts.flatMap { it.flags }
        _constituents.value = ConstituentRole.entries.map { role ->
            val roleFlags = allFlags.count { it.raisedBy == role && !it.resolved }
            val status = when {
                roleFlags > 0 -> ConstituentStatus.FLAGGED_DISCREPANCY
                arts.isNotEmpty() -> ConstituentStatus.CROSS_CHECKING
                else -> ConstituentStatus.IDLE
            }
            val currentTask = when (role) {
                ConstituentRole.ONTOLOGIST -> "Indexed ${arts.size} ontological addresses"
                ConstituentRole.ARCHITECT -> "Enforcing decentralized & modular limits"
                ConstituentRole.LOGIC_SENTINEL -> "$roleFlags shortcut/integrity flag(s) active"
                ConstituentRole.ASSEMBLER -> "${_latestAssembly.value?.outputFiles?.size ?: 0} assembled deliverables ready"
            }
            ConstituentAgentState(
                role = role,
                status = status,
                currentTask = currentTask,
                artifactsChecked = arts.size,
                flagsRaised = roleFlags,
            )
        }

        val intelReport = UniversalPrimitiveEngine.analyzeSystem(
            artifacts = arts,
            explicitGoals = explicitGoals.toList(),
            watchers = _watchedLocations.value,
            optimizationBoost = optimizationBoost,
        )
        _crossScalePatterns.value = intelReport.crossScalePatterns
        _learnedConcepts.value = intelReport.learnedConcepts
        _synthesizedProposals.value = intelReport.synthesizedProposals
        _goals.value = intelReport.organizedGoals
        _automataProfiles.value = intelReport.automataProfiles
    }

    private fun recordEvent(
        from: ConstituentRole,
        to: ConstituentRole?,
        summary: String,
        isAlert: Boolean = false,
    ) {
        val ev = SwarmCollaborationEvent(
            id = UUID.randomUUID().toString(),
            timestamp = timeFormat.format(Date()),
            fromConstituent = from,
            toConstituent = to,
            summary = summary,
            isDiscrepancyAlert = isAlert,
        )
        _collaborationEvents.update { (listOf(ev) + it).take(50) }
    }

    private fun persistArtifactFile(artifact: OntologicalArtifact) {
        val file = File(vaultDir, artifact.vaultRelativePath)
        file.parentFile?.mkdirs()
        file.writeText(artifact.content)
    }

    private fun persistAllToDisk() {
        _artifacts.value.forEach { persistArtifactFile(it) }
        persistIndexToDisk()
    }

    private fun persistIndexToDisk() {
        val arr = JSONArray()
        for (a in _artifacts.value) {
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("fileName", a.fileName)
                    .put("ontologicalAddress", a.ontologicalAddress)
                    .put("domain", a.domain.name)
                    .put("department", a.department.name)
                    .put("layer", a.layer)
                    .put("sourceOrigin", a.sourceOrigin)
                    .put("vaultRelativePath", a.vaultRelativePath)
                    .put("sha256Short", a.sha256Short)
                    .put("lineCount", a.lineCount)
                    .put("integrityScore", a.integrityScore)
                    .put("ingestedAt", a.ingestedAt)
                    .put("repairedByAssembler", a.repairedByAssembler),
            )
        }
        indexFile.parentFile?.mkdirs()
        indexFile.writeText(arr.toString(2))
    }

    private fun readIndexFromDisk(): List<OntologicalArtifact> {
        val arr = JSONArray(indexFile.readText())
        val list = mutableListOf<OntologicalArtifact>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getString("id")
            val fileName = obj.getString("fileName")
            val relPath = obj.getString("vaultRelativePath")
            val file = File(vaultDir, relPath)
            if (!file.exists()) continue
            val content = file.readText()
            val domain = UniverseDomain.entries.firstOrNull { it.name == obj.optString("domain") }
                ?: UniverseDomain.YOUNIVERSE_CORE
            val reAudit = MultiConstituentEngine.analyzeAndCrossCheck(id, fileName, content, domain)
            list.add(
                OntologicalArtifact(
                    id = id,
                    fileName = fileName,
                    ontologicalAddress = obj.optString("ontologicalAddress", reAudit.ontologicalAddress),
                    domain = domain,
                    department = EngineeringDepartment.entries.firstOrNull { it.name == obj.optString("department") }
                        ?: reAudit.department,
                    layer = obj.optString("layer", reAudit.layer),
                    sourceOrigin = obj.optString("sourceOrigin", "Persisted Vault"),
                    vaultRelativePath = relPath,
                    sha256Short = reAudit.sha256Short,
                    lineCount = content.lines().size,
                    integrityScore = reAudit.integrityScore,
                    content = content,
                    ingestedAt = obj.optString("ingestedAt", ""),
                    flags = reAudit.flags,
                    repairedByAssembler = obj.optBoolean("repairedByAssembler", false),
                ),
            )
        }
        return list
    }

    private fun readTextFromUri(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(48_000) }
    }.getOrNull()

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun persistWatchersToDisk() {
        val arr = JSONArray()
        _watchedLocations.value.forEach { w ->
            arr.put(
                JSONObject()
                    .put("uriString", w.uriString)
                    .put("displayName", w.displayName)
                    .put("sourceKind", w.sourceKind)
                    .put("lastScanAt", w.lastScanAt)
                    .put("filesCaptured", w.filesCaptured)
                    .put("isActive", w.isActive),
            )
        }
        watchersFile.parentFile?.mkdirs()
        watchersFile.writeText(arr.toString(2))
    }

    private fun loadWatchersFromDisk() {
        if (!watchersFile.exists()) return
        runCatching {
            val arr = JSONArray(watchersFile.readText())
            val loaded = mutableListOf<WatchedDriveLocation>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                loaded.add(
                    WatchedDriveLocation(
                        uriString = obj.getString("uriString"),
                        displayName = obj.optString("displayName", "Drive Folder"),
                        sourceKind = obj.optString("sourceKind", "SAF Watcher"),
                        lastScanAt = obj.optString("lastScanAt", ""),
                        filesCaptured = obj.optInt("filesCaptured", 0),
                        isActive = obj.optBoolean("isActive", true),
                    ),
                )
            }
            _watchedLocations.value = loaded
        }
    }

    private fun persistGoalsToDisk() {
        val arr = JSONArray()
        explicitGoals.forEach { g ->
            arr.put(
                JSONObject()
                    .put("id", g.id)
                    .put("title", g.title)
                    .put("domain", g.domain.name)
                    .put("primitive", g.primaryPrimitive.name)
                    .put("priority", g.priority)
                    .put("origin", g.origin),
            )
        }
        goalsFile.parentFile?.mkdirs()
        goalsFile.writeText(arr.toString(2))
    }

    private fun loadGoalsFromDisk() {
        if (!goalsFile.exists()) return
        runCatching {
            val arr = JSONArray(goalsFile.readText())
            explicitGoals.clear()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val dom = UniverseDomain.entries.firstOrNull { it.name == obj.optString("domain") }
                    ?: UniverseDomain.YOUNIVERSE_CORE
                val prim = com.example.model.UniversalPrimitive.entries.firstOrNull { it.name == obj.optString("primitive") }
                    ?: com.example.model.UniversalPrimitive.COMPOSITION_CLOSURE
                explicitGoals.add(
                    SystemGoalNode(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        domain = dom,
                        primaryPrimitive = prim,
                        priority = obj.optInt("priority", 1),
                        readinessPct = 40,
                        linkedAddresses = emptyList(),
                        missingPieceHints = emptyList(),
                        status = GoalStatus.ACTIVE,
                        origin = obj.optString("origin", "Operator Goal"),
                    ),
                )
            }
        }
    }

    private fun initialConstituents(): List<ConstituentAgentState> =
        ConstituentRole.entries.map { role ->
            ConstituentAgentState(
                role = role,
                status = ConstituentStatus.IDLE,
                currentTask = "Awaiting ontological ingestion",
                artifactsChecked = 0,
                flagsRaised = 0,
            )
        }
}
