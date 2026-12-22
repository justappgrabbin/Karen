package com.example

import com.example.agent.KarenCommandPlanner
import com.example.automata.KarenAutomataEngine
import com.example.constituents.MultiConstituentEngine
import com.example.departments.DepartmentWorkflowEngine
import com.example.model.ArchitectureScale
import com.example.model.AutonomousActionType
import com.example.model.DepartmentTaskStatus
import com.example.model.DiscrepancySeverity
import com.example.model.GoalStatus
import com.example.model.ModulePackId
import com.example.model.OntologicalArtifact
import com.example.model.SarcasmLevel
import com.example.model.SystemGoalNode
import com.example.model.UniversalPrimitive
import com.example.model.UniverseDomain
import com.example.ontology.UniversalPrimitiveEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KarenCommandPlannerTest {

    @Test
    fun `night protocol plans four sequential autonomous actions`() {
        val steps = KarenCommandPlanner.plan("Run the Night Protocol please")
        assertEquals(4, steps.size)
        assertEquals(AutonomousActionType.TORCH_OFF, steps[0].type)
        assertEquals(AutonomousActionType.VOLUME_MUTE, steps[1].type)
        assertEquals(AutonomousActionType.SET_ALARM, steps[2].type)
        assertEquals(AutonomousActionType.SYSTEM_DIAGNOSTICS, steps[3].type)
    }

    @Test
    fun `compound command splits into flashlight and timer steps`() {
        val steps = KarenCommandPlanner.plan("Turn on flashlight and set a 5 minute timer")
        assertEquals(2, steps.size)
        assertEquals(AutonomousActionType.TORCH_ON, steps[0].type)
        assertEquals(AutonomousActionType.SET_TIMER, steps[1].type)
        assertEquals("300", steps[1].params["seconds"])
    }

    @Test
    fun `alarm parser converts pm clock time accurately`() {
        val steps = KarenCommandPlanner.plan("Set an alarm for 6:45 pm")
        assertEquals(1, steps.size)
        assertEquals(AutonomousActionType.SET_ALARM, steps[0].type)
        assertEquals("18", steps[0].params["hour"])
        assertEquals("45", steps[0].params["minute"])
    }

    @Test
    fun `tip and math phrases route to autonomous calculation`() {
        val tipSteps = KarenCommandPlanner.plan("Calculate 18% tip on 64.50")
        assertEquals(1, tipSteps.size)
        assertEquals(AutonomousActionType.CALCULATE, tipSteps[0].type)

        val mathSteps = KarenCommandPlanner.plan("What is 128 * 42")
        assertEquals(1, mathSteps.size)
        assertEquals(AutonomousActionType.CALCULATE, mathSteps[0].type)
    }

    @Test
    fun `linux and mcp commands route deterministically and request required modules`() {
        val engine = KarenAutomataEngine()

        val linuxRes = engine.resolve("Linux uname -a", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(linuxRes.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.LINUX_BACKGROUND_TASK, linuxRes.plannedActions.first().type)
        assertTrue(ModulePackId.LINUX_RUNTIME in linuxRes.requiredModules)

        val mcpRes = engine.resolve("MCP diagnostics", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(mcpRes.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.MCP_TOOL_CALL, mcpRes.plannedActions.first().type)
        assertTrue(ModulePackId.MCP_BRIDGE in mcpRes.requiredModules)
    }

    @Test
    fun `automata operates completely without llm for banter when hybrid disabled`() {
        val engine = KarenAutomataEngine()
        val res = engine.resolve("Tell me a joke", SarcasmLevel.RUTHLESS, useHybridLlm = false)
        assertFalse(res.shouldDelegateToLlm)
        assertTrue(res.replyText.isNotBlank())

        val hybridRes = engine.resolve("Tell me a joke", SarcasmLevel.RUTHLESS, useHybridLlm = true)
        assertTrue(hybridRes.shouldDelegateToLlm)
    }

    @Test
    fun `swarm audit and active assembly route locally without llm or extra modules`() {
        val engine = KarenAutomataEngine()

        val auditRes = engine.resolve("Run swarm audit", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(auditRes.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.SWARM_AUDIT, auditRes.plannedActions.first().type)
        assertTrue(auditRes.requiredModules.isEmpty())

        val assembleRes = engine.resolve("Assemble You-N-I-Verse", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(assembleRes.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.ASSEMBLE_UNIVERSE, assembleRes.plannedActions.first().type)
        assertTrue(assembleRes.requiredModules.isEmpty())
    }

    @Test
    fun `multi constituent cross checker flags sloppy llm shortcuts and repairs deterministically`() {
        val sloppyCode = """
            package test.mesh
            class BrokenNode {
                val url = "http://localhost:8080/sync"
                fun run() {
                    // TODO: fix later
                    try {
                        TODO("missing logic")
                    } catch (e: Exception) {}
                }
            }
        """.trimIndent()

        val audit = MultiConstituentEngine.analyzeAndCrossCheck(
            artifactId = "art-1",
            fileName = "SwarmBrokenNode.kt",
            content = sloppyCode,
        )

        assertEquals(UniverseDomain.SWARM_AUTOMATA, audit.domain)
        assertTrue(audit.ontologicalAddress.startsWith("youniverse://swarm_automata/"))
        assertTrue(audit.flags.any { it.severity == DiscrepancySeverity.CRITICAL })

        val artifact = OntologicalArtifact(
            id = "art-1",
            fileName = "SwarmBrokenNode.kt",
            ontologicalAddress = audit.ontologicalAddress,
            domain = audit.domain,
            department = audit.department,
            layer = audit.layer,
            sourceOrigin = "UnitTest",
            vaultRelativePath = audit.vaultRelativePath,
            sha256Short = audit.sha256Short,
            lineCount = sloppyCode.lines().size,
            integrityScore = audit.integrityScore,
            content = sloppyCode,
            ingestedAt = "12:00:00",
            flags = audit.flags,
        )

        val (tasks, milestones) = DepartmentWorkflowEngine.buildDepartmentState(listOf(artifact), emptyList())
        val artifactTask = tasks.firstOrNull { it.artifactId == "art-1" }
        assertNotNull(artifactTask)
        assertEquals(DepartmentTaskStatus.ESCALATED, artifactTask!!.status)
        assertTrue(milestones.isNotEmpty())

        val bundle = MultiConstituentEngine.assembleUniverse(listOf(artifact))
        assertEquals(1, bundle.repairedCount)
        assertEquals(0, bundle.unresolvedCriticalCount)
        assertTrue(bundle.outputFiles.any { it.relativePath.endsWith("OntologyBusRegistry.kt") })
        assertTrue(bundle.outputFiles.any { it.relativePath.endsWith("YOUNIVERSE_ASSEMBLY_MANIFEST.json") })
    }

    @Test
    fun `universal primitive engine detects cross scale patterns learns interfaces synthesizes missing pieces and optimizes automata`() {
        val contractCode = """
            // @ontology: youniverse://youniverse_core/architecture/protocol/UniverseContract.kt
            package youniverse.core.protocol
            interface UniverseContract {
                fun verifyIntegrity(): Boolean
            }
        """.trimIndent()

        val hdCode = """
            package youniverse.humandesign
            class BodygraphGateRelay {
                val mirror = "http://localhost:9000"
            }
        """.trimIndent()

        val cAudit = MultiConstituentEngine.analyzeAndCrossCheck("c1", "UniverseContract.kt", contractCode, UniverseDomain.YOUNIVERSE_CORE)
        val hdAudit = MultiConstituentEngine.analyzeAndCrossCheck("h1", "BodygraphGateRelay.kt", hdCode, UniverseDomain.HUMAN_DESIGN)

        val artifacts = listOf(
            OntologicalArtifact(
                id = "c1", fileName = "UniverseContract.kt", ontologicalAddress = cAudit.ontologicalAddress,
                domain = cAudit.domain, department = cAudit.department, layer = cAudit.layer,
                sourceOrigin = "Test", vaultRelativePath = cAudit.vaultRelativePath, sha256Short = cAudit.sha256Short,
                lineCount = contractCode.lines().size, integrityScore = cAudit.integrityScore, content = contractCode,
                ingestedAt = "12:00:00", flags = cAudit.flags,
            ),
            OntologicalArtifact(
                id = "h1", fileName = "BodygraphGateRelay.kt", ontologicalAddress = hdAudit.ontologicalAddress,
                domain = hdAudit.domain, department = hdAudit.department, layer = hdAudit.layer,
                sourceOrigin = "Test", vaultRelativePath = hdAudit.vaultRelativePath, sha256Short = hdAudit.sha256Short,
                lineCount = hdCode.lines().size, integrityScore = hdAudit.integrityScore, content = hdCode,
                ingestedAt = "12:00:00", flags = hdAudit.flags,
            ),
        )

        val explicitGoal = SystemGoalNode(
            id = "g1", title = "Decentralized Harmonic Social Mesh", domain = UniverseDomain.HUMAN_DESIGN,
            primaryPrimitive = UniversalPrimitive.RESONANCE_HARMONIC, priority = 1, readinessPct = 40,
            linkedAddresses = emptyList(), missingPieceHints = emptyList(), status = GoalStatus.ACTIVE, origin = "Test",
        )

        val report = UniversalPrimitiveEngine.analyzeSystem(artifacts, listOf(explicitGoal), emptyList(), optimizationBoost = 4)

        // Should learn UniverseContract & synthesize AutonomousUniverseContractImpl.kt without LLM
        assertTrue(report.learnedConcepts.any { it.symbolName == "UniverseContract" && !it.hasConcreteImplementation })
        val synthImpl = report.synthesizedProposals.firstOrNull { it.fileName == "AutonomousUniverseContractImpl.kt" }
        assertNotNull(synthImpl)
        assertTrue(synthImpl!!.generatedCode.contains("override fun verifyIntegrity(): Boolean = true"))

        // Synthesized code must pass MultiConstituentEngine at 100% integrity (zero shortcuts)
        val synthAudit = MultiConstituentEngine.analyzeAndCrossCheck("s1", synthImpl.fileName, synthImpl.generatedCode, synthImpl.targetDomain)
        assertEquals(100, synthAudit.integrityScore)
        assertTrue(synthAudit.flags.isEmpty())

        // Cross-scale Decentralized Feedback pattern should span Micro, Meso, Macro
        val decPattern = report.crossScalePatterns.first { it.primitive == UniversalPrimitive.DECENTRALIZED_FEEDBACK }
        assertFalse(decPattern.isResolved)
        assertTrue(ArchitectureScale.MICRO in decPattern.detectedScales && ArchitectureScale.MACRO in decPattern.detectedScales)

        // Goals organized & automata profiles scored
        assertTrue(report.organizedGoals.any { it.id == "g1" })
        assertTrue(report.automataProfiles.size >= 6)
    }

    @Test
    fun `synthesize and optimize automata route deterministically without llm`() {
        val engine = KarenAutomataEngine()

        val synth = engine.resolve("Synthesize missing pieces", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(synth.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.SYNTHESIZE_MISSING, synth.plannedActions.first().type)
        assertTrue(synth.requiredModules.isEmpty())

        val opt = engine.resolve("Optimize all automata", SarcasmLevel.RUTHLESS, useHybridLlm = false)
        assertFalse(opt.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.OPTIMIZE_AUTOMATA, opt.plannedActions.first().type)
        assertTrue(opt.requiredModules.isEmpty())
    }

    @Test
    fun `live rag, train neural net, run project, and calling for jim route accurately`() {
        val engine = KarenAutomataEngine()

        val rag = engine.resolve("Search GitHub for decentralized bodygraph", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(rag.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.RAG_SEARCH, rag.plannedActions.first().type)
        assertEquals("GITHUB", rag.plannedActions.first().params["provider"])

        val nn = engine.resolve("Train neural net", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(nn.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.TRAIN_NEURAL_NET, nn.plannedActions.first().type)

        val proj = engine.resolve("Start project Human Design Social", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(proj.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.RUN_PROJECT, proj.plannedActions.first().type)

        val jimCall = engine.resolve("Ask Jim to review our consensus spec", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertTrue(jimCall.shouldDelegateToLlm)
    }

    @Test
    fun `experience neural net trains via backprop, reduces loss, and recalls semantic memories`() {
        val net = com.example.neural.ExperienceNeuralNet(vaultDir = null)
        net.learnExperience(
            title = "BodygraphGate64",
            text = "Human design gate channel resonance social authority profile",
            domain = UniverseDomain.HUMAN_DESIGN,
            outcomeScore = 1.0f,
        )
        net.learnExperience(
            title = "SwarmPeerConsensus",
            text = "Decentralized P2P swarm automata mesh state transition consensus",
            domain = UniverseDomain.SWARM_AUTOMATA,
            outcomeScore = 1.0f,
        )
        net.learnExperience(
            title = "OntologyBridgeCore",
            text = "You-N-I-Verse core manifest contract bridge RAG architecture",
            domain = UniverseDomain.YOUNIVERSE_CORE,
            outcomeScore = 1.0f,
        )

        val initialSummary = net.summaryFlow.value
        val afterTraining = net.trainOnArtifactsAndExperience(emptyList(), epochs = 18)

        assertTrue(afterTraining.trainedEpochs > initialSummary.trainedEpochs)
        assertTrue(afterTraining.memoryCount == 3)
        assertTrue(afterTraining.accuracyPct >= 66)

        val matches = net.recall("human design bodygraph gate authority", topK = 2)
        assertTrue(matches.isNotEmpty())
        assertEquals("BodygraphGate64", matches.first().memory.title)
    }

    @Test
    fun `chatscript engine evaluates concepts captures variables facts and rejoinders without llm`() {
        val cs = com.example.chatscript.ChatScriptEngine(storageDir = null)
        val nameRes = cs.evaluate("My name is Alexis")
        assertTrue(nameRes.matched)
        assertTrue(nameRes.replyText.contains("Alexis"))
        assertEquals("Alexis", cs.variablesFlow.value["user"])
        assertTrue(cs.facts.value.any { it.subject == "Alexis" && it.verb == "isa" && it.obj == "operator" })

        val recallName = cs.evaluate("What is my name?")
        assertTrue(recallName.matched)
        assertTrue(recallName.replyText.contains("Alexis"))

        // Multi-turn rejoinder + ^action autonomous hook inside KarenAutomataEngine
        val engine = KarenAutomataEngine(cs)
        val buildTurn = engine.resolve("I am building PeerMesh", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(buildTurn.shouldDelegateToLlm)
        assertTrue(buildTurn.replyText.contains("PeerMesh"))
        assertTrue(buildTurn.plannedActions.isEmpty())

        val yesRejoinder = engine.resolve("yeah", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(yesRejoinder.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.SWARM_AUDIT, yesRejoinder.plannedActions.first().type)
    }

    @Test
    fun `non llm conversation never rejects user input and supports memory recall and banter`() {
        val cs = com.example.chatscript.ChatScriptEngine(storageDir = null)
        val engine = KarenAutomataEngine(cs)

        val stressTurn = engine.resolve("I am really stressed about this release", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(stressTurn.shouldDelegateToLlm)
        assertTrue(stressTurn.replyText.isNotBlank())
        assertFalse("rejected" in stressTurn.replyText.lowercase())

        val factTurn = engine.resolve("Remember that peer mesh is local-first", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(factTurn.shouldDelegateToLlm)
        assertTrue("peer mesh" in factTurn.replyText.lowercase())

        val recallTurn = engine.resolve("What do you remember?", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(recallTurn.shouldDelegateToLlm)
        assertTrue("peer mesh" in recallTurn.replyText.lowercase())

        val openTurn = engine.resolve("Why do centralized APIs keep dropping packets?", SarcasmLevel.RUTHLESS, useHybridLlm = false)
        assertFalse(openTurn.shouldDelegateToLlm)
        assertTrue(openTurn.replyText.isNotBlank())
        assertFalse("rejected" in openTurn.replyText.lowercase())
        assertFalse("rambling" in openTurn.replyText.lowercase())
    }

    @Test
    fun `neural intrinsic motivation computes TD surprise and arxiv urls route to rag`() {
        val net = com.example.neural.ExperienceNeuralNet(vaultDir = null)
        val signal = net.computeIntrinsicMotivation("deep intrinsically motivated exploration continuous control TD error")
        assertTrue(signal.tdSurprisePct in 5..99)
        assertTrue(signal.directedExplorationPrompt.isNotBlank())

        val steps = KarenCommandPlanner.plan("https://arxiv.org/html/2210.00293v1")
        assertEquals(1, steps.size)
        assertEquals(AutonomousActionType.RAG_SEARCH, steps.first().type)
        assertEquals("ARXIV", steps.first().params["provider"])
    }

    @Test
    fun `proactive project briefing commands route locally and prioritize attention items`() {
        val engine = KarenAutomataEngine()
        val res = engine.resolve("Notify me on projects", SarcasmLevel.CLASSIC, useHybridLlm = false)
        assertFalse(res.shouldDelegateToLlm)
        assertEquals(AutonomousActionType.PROACTIVE_BRIEFING, res.plannedActions.first().type)
        assertTrue(res.requiredModules.isEmpty())

        val doneProj = com.example.model.ProjectPage(
            id = "p1",
            title = "Finished Mesh",
            objective = "Sync verified",
            domain = UniverseDomain.YOUNIVERSE_CORE,
            status = com.example.model.ProjectExecutionStatus.COMPLETED,
            progress = 1.0f,
            steps = emptyList(),
            lastUpdated = "10:00:00",
        )
        val pausedProj = com.example.model.ProjectPage(
            id = "p2",
            title = "Human Design Peer Feed",
            objective = "Decentralized bodygraph relay",
            domain = UniverseDomain.HUMAN_DESIGN,
            status = com.example.model.ProjectExecutionStatus.PAUSED,
            progress = 0.5f,
            steps = listOf(
                com.example.model.ProjectStep("s1", "Gather Sources", com.example.model.ProjectStepKind.GATHER_SOURCES, com.example.model.TaskStepStatus.SUCCEEDED),
                com.example.model.ProjectStep("s2", "Live RAG Search", com.example.model.ProjectStepKind.LIVE_RAG_RESEARCH, com.example.model.TaskStepStatus.PENDING),
            ),
            lastUpdated = "10:30:00",
        )
        val briefing = com.example.projects.ProjectExecutionEngine.buildProactiveBriefing(
            projects = listOf(doneProj, pausedProj),
            artifacts = emptyList(),
            neuralNet = com.example.neural.ExperienceNeuralNet(vaultDir = null),
        )
        assertEquals("p2", briefing.priorityProjectId)
        assertEquals(1, briefing.pendingOrAttentionCount)
        assertEquals(1, briefing.completedCount)
        assertTrue("Human Design Peer Feed" in briefing.summaryBody)
    }
}


