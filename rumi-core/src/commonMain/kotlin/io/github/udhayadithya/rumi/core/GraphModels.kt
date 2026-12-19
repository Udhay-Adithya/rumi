package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Immutable

/** Execution state of a node in a workflow graph. */
public enum class GraphNodeStatus { Idle, Running, Completed, Failed, Waiting }

/** A node in a workflow or agent graph. Set [column] to pin a node to a specific layer. */
@Immutable
public data class GraphNode(
    val id: String,
    val label: String,
    val subtitle: String? = null,
    val status: GraphNodeStatus = GraphNodeStatus.Idle,
    val column: Int? = null,
)

/** A directed connection between two graph nodes. */
@Immutable
public data class GraphEdge(
    val fromId: String,
    val toId: String,
    val label: String? = null,
    val isActive: Boolean = false,
)

/** A provider-agnostic workflow graph. */
@Immutable
public data class WorkflowGraph(
    val nodes: List<GraphNode> = emptyList(),
    val edges: List<GraphEdge> = emptyList(),
)

/** Grid slot assigned to a graph node. Columns flow left to right and rows flow top to bottom. */
@Immutable
public data class GraphPosition(
    val column: Int,
    val row: Int,
)

/** Deterministic grid layout for a [WorkflowGraph]. */
@Immutable
public data class GraphLayout(
    val positions: Map<String, GraphPosition>,
    val columnCount: Int,
    val rowCount: Int,
)

/**
 * Lay out a graph in layers.
 *
 * Explicit node columns are preserved. Other nodes are placed one column after their latest predecessor. Edges that
 * reference missing nodes are ignored, and cycles are broken deterministically so the layout always terminates.
 */
public fun WorkflowGraph.layout(): GraphLayout {
    if (nodes.isEmpty()) return GraphLayout(emptyMap(), columnCount = 0, rowCount = 0)

    val orderedNodes = LinkedHashMap<String, GraphNode>()
    nodes.forEach { node -> if (node.id !in orderedNodes) orderedNodes[node.id] = node }
    val ids = orderedNodes.keys
    val pinnedIds = orderedNodes.values.filter { it.column != null }.mapTo(mutableSetOf()) { it.id }
    val adjacency = buildAdjacency(ids, edges)
    val columns = LinkedHashMap<String, Int>()
    orderedNodes.values.forEach { node -> node.column?.let { columns[node.id] = it.coerceAtLeast(0) } }

    assignLayeredColumns(ids, pinnedIds, adjacency, columns)
    return buildGraphLayout(orderedNodes.values, columns)
}

private class Adjacency(
    val outgoing: Map<String, List<String>>,
    val indegree: Map<String, Int>,
)

private fun buildAdjacency(
    ids: Set<String>,
    edges: List<GraphEdge>,
): Adjacency {
    val outgoing = ids.associateWithTo(LinkedHashMap()) { mutableListOf<String>() }
    val indegree = ids.associateWithTo(LinkedHashMap()) { 0 }
    val seenEdges = mutableSetOf<Pair<String, String>>()
    edges.forEach { edge ->
        if (isLayeringEdge(edge, ids, seenEdges)) {
            outgoing.getValue(edge.fromId).add(edge.toId)
            indegree[edge.toId] = indegree.getValue(edge.toId) + 1
        }
    }
    return Adjacency(outgoing, indegree)
}

private fun isLayeringEdge(
    edge: GraphEdge,
    ids: Set<String>,
    seenEdges: MutableSet<Pair<String, String>>,
): Boolean {
    if (edge.fromId == edge.toId) return false
    val validEndpoints = edge.fromId in ids && edge.toId in ids
    return validEndpoints && seenEdges.add(edge.fromId to edge.toId)
}

private fun assignLayeredColumns(
    ids: Set<String>,
    pinnedIds: Set<String>,
    adjacency: Adjacency,
    columns: MutableMap<String, Int>,
) {
    val indegree = adjacency.indegree.toMutableMap()
    val queue = ArrayDeque<String>()
    ids.forEach { id -> if (indegree.getValue(id) == 0) queue.addLast(id) }

    val processed = mutableSetOf<String>()
    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        processed += current
        val baseColumn = columns.getOrPut(current) { 0 }
        adjacency.outgoing.getValue(current).forEach { next ->
            relaxNext(next, baseColumn + 1, pinnedIds, columns, indegree, queue)
        }
    }

    var fallbackColumn = columns.values.maxOrNull() ?: -1
    ids.forEach { id ->
        if (id !in processed && id !in columns) {
            fallbackColumn += 1
            columns[id] = fallbackColumn
        }
    }
}

private fun relaxNext(
    nodeId: String,
    candidateColumn: Int,
    pinnedIds: Set<String>,
    columns: MutableMap<String, Int>,
    indegree: MutableMap<String, Int>,
    queue: ArrayDeque<String>,
) {
    if (nodeId !in pinnedIds) {
        columns[nodeId] = maxOf(columns[nodeId] ?: 0, candidateColumn)
    }
    val remaining = indegree.getValue(nodeId) - 1
    indegree[nodeId] = remaining
    if (remaining == 0) queue.addLast(nodeId)
}

private fun buildGraphLayout(
    nodes: Collection<GraphNode>,
    columns: Map<String, Int>,
): GraphLayout {
    val nextRowByColumn = mutableMapOf<Int, Int>()
    val positions = LinkedHashMap<String, GraphPosition>()
    nodes.forEach { node ->
        val column = columns[node.id] ?: 0
        val row = nextRowByColumn[column] ?: 0
        positions[node.id] = GraphPosition(column = column, row = row)
        nextRowByColumn[column] = row + 1
    }
    val columnCount = (positions.values.maxOfOrNull { it.column } ?: -1) + 1
    val rowCount = (positions.values.maxOfOrNull { it.row } ?: -1) + 1
    return GraphLayout(positions = positions, columnCount = columnCount, rowCount = rowCount)
}
