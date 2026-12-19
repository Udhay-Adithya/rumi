package io.github.udhayadithya.rumi.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.ContextUsage
import io.github.udhayadithya.rumi.core.GraphEdge
import io.github.udhayadithya.rumi.core.GraphNode
import io.github.udhayadithya.rumi.core.GraphNodeStatus
import io.github.udhayadithya.rumi.core.PlanStep
import io.github.udhayadithya.rumi.core.TaskItem
import io.github.udhayadithya.rumi.core.WorkflowGraph
import io.github.udhayadithya.rumi.material3.AgentGraph
import io.github.udhayadithya.rumi.material3.ContextMeter
import io.github.udhayadithya.rumi.material3.PlanCard
import io.github.udhayadithya.rumi.material3.TaskQueue
import kotlinx.coroutines.delay

private const val MAX_WORKFLOW_STAGE = 5
private val ScreenPadding = 16.dp
private val SectionSpacing = 16.dp
private val CompactSpacing = 8.dp

@Composable
internal fun WorkflowScreen(modifier: Modifier = Modifier) {
    var stage by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(true) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(running, stage) {
        if (running && stage < MAX_WORKFLOW_STAGE) {
            delay(1_000)
            stage += 1
            if (stage >= MAX_WORKFLOW_STAGE) running = false
        }
    }

    val graph = remember(stage) { workflowGraphAt(stage) }
    val selectedNode = selectedNodeId?.let { id -> graph.nodes.firstOrNull { it.id == id } }
    val primaryLabel =
        when {
            running -> "Pause"
            stage >= MAX_WORKFLOW_STAGE -> "Run again"
            else -> "Resume"
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "Workflow", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "A live agent graph with parallel research branches, layered layout, and zoom controls.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            AgentGraph(
                graph = graph,
                onNodeClick = { selectedNodeId = it.id },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
            ) {
                Button(
                    onClick = {
                        if (!running && stage >= MAX_WORKFLOW_STAGE) {
                            stage = 0
                            selectedNodeId = null
                            running = true
                        } else {
                            running = !running
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(primaryLabel)
                }
                OutlinedButton(
                    onClick = {
                        stage = 0
                        running = false
                        selectedNodeId = null
                    },
                    enabled = stage > 0 || running,
                ) {
                    Text("Reset")
                }
            }
        }
        item {
            selectedNode?.let { node ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Selected node",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "${node.label}: ${graphStatusLabel(node.status)}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = node.subtitle ?: "Tap any node or task to inspect its current state.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item {
            PlanCard(
                steps = workflowPlanSteps(stage),
                title = "Sprint execution",
                initiallyExpanded = true,
            )
        }
        item {
            TaskQueue(
                tasks = workflowTasks(graph),
                title = "Workflow queue",
                onTaskClick = { selectedNodeId = it.id },
            )
        }
        item {
            ContextMeter(
                usage = ContextUsage(usedTokens = 11_840 + stage * 1_100, capacityTokens = 32_000),
                title = "Workflow context",
            )
        }
    }
}

private fun workflowGraphAt(stage: Int): WorkflowGraph {
    fun statusFor(
        startedAt: Int,
        finishedAt: Int? = null,
        waitingAt: Int? = null,
    ): GraphNodeStatus =
        when {
            waitingAt != null && stage == waitingAt -> GraphNodeStatus.Waiting
            finishedAt != null && stage >= finishedAt -> GraphNodeStatus.Completed
            stage == startedAt -> GraphNodeStatus.Running
            stage > startedAt && finishedAt == null -> GraphNodeStatus.Completed
            else -> GraphNodeStatus.Idle
        }

    val research = statusFor(startedAt = 0, finishedAt = 1)
    val sources = statusFor(startedAt = 1, finishedAt = 2)
    val analysis = statusFor(startedAt = 2, finishedAt = 3)
    val draft = statusFor(startedAt = 3, finishedAt = 4)
    val review = statusFor(startedAt = 4, finishedAt = MAX_WORKFLOW_STAGE, waitingAt = 4)

    val nodes =
        listOf(
            GraphNode("intake", "Intake", "Scope and constraints", GraphNodeStatus.Completed),
            GraphNode("research", "Research", "Primary source scan", research),
            GraphNode("sources", "Source audit", "Freshness and bias checks", sources),
            GraphNode("analysis", "Synthesize", "Cluster evidence into themes", analysis),
            GraphNode("draft", "Draft brief", "Write findings and risks", draft),
            GraphNode("review", "Human review", "Approve before publishing", review),
        )
    val edges =
        listOf(
            GraphEdge("intake", "research", isActive = research == GraphNodeStatus.Running),
            GraphEdge("intake", "sources", isActive = sources == GraphNodeStatus.Running),
            GraphEdge("research", "analysis", isActive = analysis == GraphNodeStatus.Running),
            GraphEdge("sources", "analysis", isActive = analysis == GraphNodeStatus.Running),
            GraphEdge("analysis", "draft", isActive = draft == GraphNodeStatus.Running),
            GraphEdge("draft", "review", isActive = review == GraphNodeStatus.Running),
        )
    return WorkflowGraph(nodes = nodes, edges = edges)
}

private fun graphStatusLabel(status: GraphNodeStatus): String =
    when (status) {
        GraphNodeStatus.Idle -> "Queued"
        GraphNodeStatus.Running -> "Running"
        GraphNodeStatus.Completed -> "Done"
        GraphNodeStatus.Failed -> "Failed"
        GraphNodeStatus.Waiting -> "Needs review"
    }

private fun workflowPlanSteps(stage: Int): List<PlanStep> {
    fun status(
        startedAt: Int,
        finishedAt: Int,
    ): ActivityStatus =
        when {
            stage >= finishedAt -> ActivityStatus.Completed
            stage == startedAt -> ActivityStatus.InProgress
            stage > startedAt -> ActivityStatus.Completed
            else -> ActivityStatus.Pending
        }

    return listOf(
        PlanStep("wf-intake", "Intake", "Clarify scope and success criteria.", ActivityStatus.Completed),
        PlanStep(
            "wf-research",
            "Research and audit",
            "Run source discovery and freshness checks.",
            status(startedAt = 0, finishedAt = 2),
        ),
        PlanStep(
            "wf-analyze",
            "Synthesize",
            "Cluster evidence and resolve conflicts.",
            status(startedAt = 2, finishedAt = 3),
        ),
        PlanStep(
            "wf-draft",
            "Draft brief",
            "Write findings, risks, and open questions.",
            status(startedAt = 3, finishedAt = 4),
        ),
        PlanStep(
            "wf-review",
            "Human review",
            "Approve the brief before publishing.",
            status(startedAt = 4, finishedAt = MAX_WORKFLOW_STAGE),
        ),
    )
}

private fun workflowTasks(graph: WorkflowGraph): List<TaskItem> =
    graph.nodes.filter { it.id != "intake" }.map { node ->
        val status =
            when (node.status) {
                GraphNodeStatus.Idle -> ActivityStatus.Pending
                GraphNodeStatus.Running -> ActivityStatus.InProgress
                GraphNodeStatus.Completed -> ActivityStatus.Completed
                GraphNodeStatus.Waiting -> ActivityStatus.WaitingForInput
                GraphNodeStatus.Failed -> ActivityStatus.Failed
            }
        TaskItem(
            id = node.id,
            title = node.label,
            description = node.subtitle,
            status = status,
            progress = if (status == ActivityStatus.InProgress) 0.62f else null,
            meta = graphStatusLabel(node.status),
        )
    }
