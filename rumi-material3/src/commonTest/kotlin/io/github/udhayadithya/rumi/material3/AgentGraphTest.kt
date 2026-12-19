package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.GraphEdge
import io.github.udhayadithya.rumi.core.GraphNode
import io.github.udhayadithya.rumi.core.GraphNodeStatus
import io.github.udhayadithya.rumi.core.RumiConfig
import io.github.udhayadithya.rumi.core.WorkflowGraph
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AgentGraphTest {
    private val twoColumnGraph =
        WorkflowGraph(
            nodes =
                listOf(
                    GraphNode(
                        id = "plan",
                        label = "Plan",
                        subtitle = "Break down task",
                        status = GraphNodeStatus.Completed,
                    ),
                    GraphNode(id = "search", label = "Search", status = GraphNodeStatus.Running),
                ),
            edges = listOf(GraphEdge(fromId = "plan", toId = "search", isActive = true)),
        )

    private val singleNodeGraph =
        WorkflowGraph(nodes = listOf(GraphNode(id = "solo", label = "Solo", status = GraphNodeStatus.Idle)))

    @Test
    fun rendersNodesAndInvokesClickCallback() =
        runComposeUiTest {
            var clicked: GraphNode? = null
            setContent {
                RumiTheme {
                    AgentGraph(
                        graph = twoColumnGraph,
                        nodeWidth = 104.dp,
                        onNodeClick = { clicked = it },
                    )
                }
            }

            onNodeWithText("Plan").assertIsDisplayed()
            onNodeWithText("Break down task").assertIsDisplayed()
            onNodeWithContentDescription("Plan, Completed")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Completed"))
            onNodeWithContentDescription("Search, Running")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Running"))
                .performClick()
            runOnIdle { assertEquals("search", clicked?.id) }
        }

    @Test
    fun nodesWithoutClickCallbackAreNotButtons() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    AgentGraph(graph = twoColumnGraph, nodeWidth = 104.dp)
                }
            }

            onNodeWithContentDescription("Plan, Completed")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        }

    @Test
    fun zoomControlsStepAndClampAtBounds() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    AgentGraph(graph = singleNodeGraph)
                }
            }

            onNodeWithText("100%").assertIsDisplayed()
            onNodeWithContentDescription("Zoom out").assertIsEnabled()
            onNodeWithContentDescription("Zoom in").assertIsEnabled()
            onNodeWithContentDescription("Reset zoom").assertIsNotEnabled()
            onNodeWithContentDescription("Zoom in").performClick()
            onNodeWithText("110%").assertIsDisplayed()
            onNodeWithContentDescription("Reset zoom").assertIsEnabled()
            onNodeWithContentDescription("Zoom out").performClick()
            onNodeWithText("100%").assertIsDisplayed()
            repeat(6) { onNodeWithContentDescription("Zoom in").performClick() }
            onNodeWithText("160%").assertIsDisplayed()
            onNodeWithContentDescription("Zoom in").assertIsNotEnabled()
            onNodeWithContentDescription("Reset zoom").performClick()
            onNodeWithText("100%").assertIsDisplayed()
            repeat(4) { onNodeWithContentDescription("Zoom out").performClick() }
            onNodeWithText("60%").assertIsDisplayed()
            onNodeWithContentDescription("Zoom out").assertIsNotEnabled()
            onNodeWithContentDescription("Reset zoom").assertIsEnabled()
        }

    @Test
    fun initialZoomClampsToMaximum() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    AgentGraph(graph = singleNodeGraph, initialZoom = 2f)
                }
            }

            onNodeWithText("160%").assertIsDisplayed()
            onNodeWithContentDescription("Zoom in").assertIsNotEnabled()
            onNodeWithContentDescription("Zoom out").assertIsEnabled()
        }

    @Test
    fun initialZoomClampsToMinimum() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    AgentGraph(graph = singleNodeGraph, initialZoom = 0.1f)
                }
            }

            onNodeWithText("60%").assertIsDisplayed()
            onNodeWithContentDescription("Zoom out").assertIsNotEnabled()
            onNodeWithContentDescription("Zoom in").assertIsEnabled()
        }

    @Test
    fun nonFiniteInitialZoomFallsBackToDefault() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    AgentGraph(graph = singleNodeGraph, initialZoom = Float.NaN)
                }
            }

            onNodeWithText("100%").assertIsDisplayed()
            onNodeWithContentDescription("Reset zoom").assertIsNotEnabled()
        }

    @Test
    fun emptyGraphShowsEmptyStateWithoutZoomControls() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    AgentGraph(graph = WorkflowGraph(), onNodeClick = {})
                }
            }

            onNodeWithText("No workflow nodes").assertIsDisplayed()
            onNodeWithContentDescription("Zoom in").assertDoesNotExist()
            onNodeWithContentDescription("Zoom out").assertDoesNotExist()
            onNodeWithText("100%").assertDoesNotExist()
        }

    @Test
    fun drawsEdgesAndSkipsEdgesWithMissingEndpoints() =
        runComposeUiTest {
            val graph =
                WorkflowGraph(
                    nodes =
                        listOf(
                            GraphNode(id = "a", label = "Alpha", status = GraphNodeStatus.Running),
                            GraphNode(id = "b", label = "Beta", status = GraphNodeStatus.Waiting),
                        ),
                    edges =
                        listOf(
                            GraphEdge(fromId = "a", toId = "b", isActive = true),
                            GraphEdge(fromId = "b", toId = "missing"),
                            GraphEdge(fromId = "missing", toId = "a"),
                            GraphEdge(fromId = "a", toId = "a"),
                        ),
                )
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    AgentGraph(graph = graph, nodeWidth = 104.dp)
                }
            }

            onNodeWithText("Alpha").assertIsDisplayed()
            onNodeWithText("Beta").assertIsDisplayed()
            onNodeWithContentDescription("Alpha, Running").assertIsDisplayed()
            onNodeWithContentDescription("Beta, Waiting").assertIsDisplayed()
        }
}
