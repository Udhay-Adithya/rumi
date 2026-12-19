package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphLayoutTest {
    @Test
    fun emptyGraphProducesEmptyLayout() {
        val layout = WorkflowGraph().layout()

        assertTrue(layout.positions.isEmpty())
        assertEquals(0, layout.columnCount)
        assertEquals(0, layout.rowCount)
    }

    @Test
    fun laysOutLinearGraphFromLeftToRight() {
        val graph =
            WorkflowGraph(
                nodes =
                    listOf(
                        GraphNode(id = "plan", label = "Plan"),
                        GraphNode(id = "search", label = "Search"),
                        GraphNode(id = "write", label = "Write"),
                    ),
                edges =
                    listOf(
                        GraphEdge("plan", "search"),
                        GraphEdge("search", "write"),
                    ),
            )

        val layout = graph.layout()

        assertEquals(GraphPosition(0, 0), layout.positions.getValue("plan"))
        assertEquals(GraphPosition(1, 0), layout.positions.getValue("search"))
        assertEquals(GraphPosition(2, 0), layout.positions.getValue("write"))
        assertEquals(3, layout.columnCount)
        assertEquals(1, layout.rowCount)
    }

    @Test
    fun placesJoinAfterTheLongestPredecessor() {
        val graph =
            WorkflowGraph(
                nodes =
                    listOf(
                        GraphNode("a", "A"),
                        GraphNode("b", "B"),
                        GraphNode("c", "C"),
                        GraphNode("join", "Join"),
                    ),
                edges =
                    listOf(
                        GraphEdge("a", "b"),
                        GraphEdge("a", "join"),
                        GraphEdge("b", "join"),
                        GraphEdge("b", "c"),
                    ),
            )

        val layout = graph.layout()

        assertEquals(GraphPosition(1, 0), layout.positions.getValue("b"))
        assertEquals(GraphPosition(2, 0), layout.positions.getValue("c"))
        assertEquals(GraphPosition(2, 1), layout.positions.getValue("join"))
        assertEquals(2, layout.rowCount)
    }

    @Test
    fun preservesExplicitColumns() {
        val graph =
            WorkflowGraph(
                nodes =
                    listOf(
                        GraphNode("a", "A"),
                        GraphNode("b", "B"),
                        GraphNode("pinned", "Pinned", column = 5),
                    ),
                edges = listOf(GraphEdge("a", "b"), GraphEdge("b", "pinned")),
            )

        val layout = graph.layout()

        assertEquals(GraphPosition(0, 0), layout.positions.getValue("a"))
        assertEquals(GraphPosition(1, 0), layout.positions.getValue("b"))
        assertEquals(GraphPosition(5, 0), layout.positions.getValue("pinned"))
        assertEquals(6, layout.columnCount)
    }

    @Test
    fun stacksNodesThatShareAColumn() {
        val graph =
            WorkflowGraph(
                nodes =
                    listOf(
                        GraphNode("root", "Root"),
                        GraphNode("one", "One"),
                        GraphNode("two", "Two"),
                    ),
                edges = listOf(GraphEdge("root", "one"), GraphEdge("root", "two")),
            )

        val layout = graph.layout()

        assertEquals(GraphPosition(1, 0), layout.positions.getValue("one"))
        assertEquals(GraphPosition(1, 1), layout.positions.getValue("two"))
        assertEquals(2, layout.rowCount)
    }

    @Test
    fun terminatesOnCyclesAndIgnoresInvalidEdges() {
        val graph =
            WorkflowGraph(
                nodes =
                    listOf(
                        GraphNode("a", "A"),
                        GraphNode("b", "B"),
                        GraphNode("c", "C"),
                    ),
                edges =
                    listOf(
                        GraphEdge("a", "b"),
                        GraphEdge("b", "a"),
                        GraphEdge("c", "missing"),
                        GraphEdge("missing", "c"),
                        GraphEdge("c", "c"),
                    ),
            )

        val layout = graph.layout()

        assertEquals(setOf("a", "b", "c"), layout.positions.keys)
        assertTrue(layout.positions.values.all { it.column >= 0 && it.row >= 0 })
        assertEquals(2, layout.positions.getValue("b").column)
        assertEquals(0, layout.positions.getValue("c").column)
    }

    @Test
    fun ignoresDuplicateNodeIdsAndCoercesNegativeColumns() {
        val graph =
            WorkflowGraph(
                nodes =
                    listOf(
                        GraphNode("a", "First", column = -3),
                        GraphNode("a", "Duplicate", column = 4),
                        GraphNode("b", "B"),
                    ),
                edges = listOf(GraphEdge("a", "b"), GraphEdge("a", "b")),
            )

        val layout = graph.layout()

        assertEquals(2, layout.positions.size)
        assertEquals(GraphPosition(0, 0), layout.positions.getValue("a"))
        assertEquals(GraphPosition(1, 0), layout.positions.getValue("b"))
    }
}
