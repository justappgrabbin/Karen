package com.example.departments

import com.example.model.ConstituentRole
import com.example.model.DepartmentMilestone
import com.example.model.DepartmentTask
import com.example.model.DepartmentTaskStatus
import com.example.model.DiscrepancySeverity
import com.example.model.EngineeringDepartment
import com.example.model.OntologicalArtifact
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object DepartmentWorkflowEngine {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    /**
     * Routes every ingested artifact into its department workflow, checks against
     * integrity constraints, and automatically escalates blocked or critical-discrepancy items.
     */
    fun buildDepartmentState(
        artifacts: List<OntologicalArtifact>,
        previousTasks: List<DepartmentTask>,
    ): Pair<List<DepartmentTask>, List<DepartmentMilestone>> {
        val ts = timeFormat.format(Date())
        val tasks = mutableListOf<DepartmentTask>()

        for (artifact in artifacts) {
            val existing = previousTasks.firstOrNull { it.artifactId == artifact.id }
            val criticalFlags = artifact.flags.filter { it.severity == DiscrepancySeverity.CRITICAL && !it.resolved }
            val warningFlags = artifact.flags.filter { it.severity == DiscrepancySeverity.WARNING && !it.resolved }

            val status = when {
                criticalFlags.isNotEmpty() -> DepartmentTaskStatus.ESCALATED
                warningFlags.isNotEmpty() -> DepartmentTaskStatus.BLOCKED
                else -> DepartmentTaskStatus.VERIFIED
            }

            val stage = when (status) {
                DepartmentTaskStatus.ESCALATED -> artifact.department.workflowStages.getOrElse(1) { "AUDIT" }
                DepartmentTaskStatus.BLOCKED -> artifact.department.workflowStages.getOrElse(2) { "CROSS_CHECK" }
                DepartmentTaskStatus.VERIFIED -> artifact.department.workflowStages.last()
                else -> artifact.department.workflowStages.first()
            }

            val escalationReason = when {
                criticalFlags.isNotEmpty() ->
                    "Auto-escalated (${criticalFlags.size} critical): ${criticalFlags.first().message}"
                warningFlags.isNotEmpty() ->
                    "Blocked on ${warningFlags.size} warning(s): ${warningFlags.first().message}"
                else -> null
            }

            val assigned = when (status) {
                DepartmentTaskStatus.ESCALATED -> ConstituentRole.ASSEMBLER
                DepartmentTaskStatus.BLOCKED -> ConstituentRole.ARCHITECT
                DepartmentTaskStatus.VERIFIED -> ConstituentRole.ONTOLOGIST
                else -> ConstituentRole.LOGIC_SENTINEL
            }

            tasks.add(
                DepartmentTask(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    title = "Verify & Bind ${artifact.fileName}",
                    department = artifact.department,
                    artifactId = artifact.id,
                    ontologicalAddress = artifact.ontologicalAddress,
                    workflowStage = stage,
                    assignedConstituent = assigned,
                    status = status,
                    escalationReason = escalationReason,
                    cycleCount = (existing?.cycleCount ?: 0) + 1,
                    updatedAt = ts,
                ),
            )
        }

        // Also route an Assembly Ops coordination task if artifacts exist
        if (artifacts.isNotEmpty()) {
            val escalatedCount = tasks.count { it.status == DepartmentTaskStatus.ESCALATED }
            tasks.add(
                DepartmentTask(
                    id = "assembly_ops_master",
                    title = "Cross-Domain You-N-I-Verse Assembly",
                    department = EngineeringDepartment.ASSEMBLY_OPS,
                    artifactId = null,
                    ontologicalAddress = "youniverse://youniverse_core/assembly_ops/manifest/MASTER",
                    workflowStage = if (escalatedCount > 0) "AUTO_REPAIR" else "ASSEMBLED",
                    assignedConstituent = ConstituentRole.ASSEMBLER,
                    status = if (escalatedCount > 0) DepartmentTaskStatus.IN_PROGRESS else DepartmentTaskStatus.VERIFIED,
                    escalationReason = if (escalatedCount > 0) "$escalatedCount upstream escalated item(s) awaiting Assembler repair" else null,
                    updatedAt = ts,
                ),
            )
        }

        // Build Milestones per Department
        val milestones = EngineeringDepartment.entries.map { dept ->
            val deptTasks = tasks.filter { it.department == dept }
            val verified = deptTasks.count { it.status == DepartmentTaskStatus.VERIFIED }
            val escalated = deptTasks.count { it.status == DepartmentTaskStatus.ESCALATED || it.status == DepartmentTaskStatus.BLOCKED }
            val target = deptTasks.size.coerceAtLeast(1)
            DepartmentMilestone(
                id = "milestone_${dept.slug}",
                department = dept,
                title = "${dept.title} (${dept.workflowStages.last()})",
                targetCount = target,
                completedCount = verified,
                escalatedCount = escalated,
            )
        }

        return tasks to milestones
    }
}
