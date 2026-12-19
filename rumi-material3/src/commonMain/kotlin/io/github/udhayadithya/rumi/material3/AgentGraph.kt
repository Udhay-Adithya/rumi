package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.GraphLayout
import io.github.udhayadithya.rumi.core.GraphNode
import io.github.udhayadithya.rumi.core.GraphNodeStatus
import io.github.udhayadithya.rumi.core.GraphPosition
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.WorkflowGraph
import io.github.udhayadithya.rumi.core.layout
import kotlin.math.roundToInt

private const val DEFAULT_ZOOM_PERCENT = 100
private const val MIN_ZOOM_PERCENT = 60
private const val MAX_ZOOM_PERCENT = 160
private const val ZOOM_STEP_PERCENT = 10
private const val PERCENT_SCALE = 100f
private const val NODE_LABEL_MAX_LINES = 2
private const val STATUS_BORDER_ALPHA = 0.55f
private const val EDGE_ARROW_SPREAD = 0.5f

private val DefaultNodeWidth = 152.dp
private val MinNodeWidth = 48.dp
private val NodeMinHeight = 72.dp
private val NodeSlotHeight = 104.dp
private val GraphPadding = 16.dp
private val ColumnGap = 32.dp
private val GraphViewportMaxHeight = 360.dp
private val CardTonalElevation = 1.dp
private val NodeTonalElevation = 1.dp
private val NodeBorderWidth = 1.dp
private val ControlsHorizontalPadding = 8.dp
private val ControlsVerticalPadding = 4.dp
private val PercentageMinWidth = 48.dp
private val NodeHorizontalPadding = 12.dp
private val NodeVerticalPadding = 10.dp
private val StatusDotSize = 8.dp
private val StatusDotSpacing = 6.dp
private val StatusTopPadding = 4.dp
private val EmptyHorizontalPadding = 16.dp
private val EmptyVerticalPadding = 24.dp
private val EdgeStrokeWidth = 2.dp
private val EdgeArrowLength = 8.dp

/**
 * Tonal container that lays out a [WorkflowGraph] as a scrollable canvas of node cards and connecting edges.
 *
 * Nodes are placed using [WorkflowGraph.layout], with edges drawn on a decorative canvas behind the cards. Active edges
 * use the primary color and inactive edges use the outline variant color. The zoom controls step between 60 and 160
 * percent, and zooming scales the canvas through a scaled [LocalDensity] so text, cards, and scroll bounds scale
 * together. Nodes are clickable buttons only when [onNodeClick] is supplied, and every node exposes its label and
 * status to accessibility services. An empty graph shows "No workflow nodes".
 *
 * @param graph workflow graph to render.
 * @param modifier applied to the outer surface.
 * @param onNodeClick optional callback invoked with the pressed node.
 * @param nodeWidth width of each node card, clamped to at least 48 dp.
 * @param initialZoom starting zoom factor, clamped between 0.6 and 1.6 and rounded to a percentage.
 */
@Composable
public fun AgentGraph(
    graph: WorkflowGraph,
    modifier: Modifier = Modifier,
    onNodeClick: ((GraphNode) -> Unit)? = null,
    nodeWidth: Dp = DefaultNodeWidth,
    initialZoom: Float = 1f,
) {
    val layout = remember(graph) { graph.layout() }
    val nodes = remember(graph) { graph.nodes.distinctBy { it.id } }
    val resolvedNodeWidth = nodeWidth.coerceAtLeast(MinNodeWidth)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = CardTonalElevation,
    ) {
        if (nodes.isEmpty()) {
            Text(
                text = "No workflow nodes",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = EmptyHorizontalPadding, vertical = EmptyVerticalPadding),
            )
        } else {
            AgentGraphContent(
                graph = graph,
                nodes = nodes,
                layout = layout,
                nodeWidth = resolvedNodeWidth,
                initialZoom = initialZoom,
                onNodeClick = onNodeClick,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun AgentGraphContent(
    graph: WorkflowGraph,
    nodes: List<GraphNode>,
    layout: GraphLayout,
    nodeWidth: Dp,
    initialZoom: Float,
    onNodeClick: ((GraphNode) -> Unit)?,
) {
    var zoomPercent by remember(initialZoom) { mutableStateOf(clampZoomPercent(initialZoom)) }
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val haptics = LocalHapticFeedback.current
    val performHaptic: () -> Unit = {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val nodeClickHandler: ((GraphNode) -> Unit)? =
        onNodeClick?.let { callback ->
            { node: GraphNode ->
                performHaptic()
                callback(node)
            }
        }
    Column(modifier = Modifier.fillMaxWidth()) {
        GraphZoomControls(
            zoomPercent = zoomPercent,
            onZoomOut = {
                performHaptic()
                zoomPercent = (zoomPercent - ZOOM_STEP_PERCENT).coerceAtLeast(MIN_ZOOM_PERCENT)
            },
            onZoomIn = {
                performHaptic()
                zoomPercent = (zoomPercent + ZOOM_STEP_PERCENT).coerceAtMost(MAX_ZOOM_PERCENT)
            },
            onReset = {
                performHaptic()
                zoomPercent = DEFAULT_ZOOM_PERCENT
            },
        )
        GraphViewport(
            graph = graph,
            nodes = nodes,
            layout = layout,
            nodeWidth = nodeWidth,
            zoom = zoomPercent / PERCENT_SCALE,
            onNodeClick = nodeClickHandler,
        )
    }
}

private fun clampZoomPercent(initialZoom: Float): Int {
    if (!initialZoom.isFinite()) return DEFAULT_ZOOM_PERCENT
    return (initialZoom * PERCENT_SCALE).roundToInt().coerceIn(MIN_ZOOM_PERCENT, MAX_ZOOM_PERCENT)
}

@Composable
private fun GraphZoomControls(
    zoomPercent: Int,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ControlsHorizontalPadding, vertical = ControlsVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        ZoomButton(
            label = "Zoom out",
            description = "Zoom out",
            enabled = zoomPercent > MIN_ZOOM_PERCENT,
            onClick = onZoomOut,
        )
        Text(
            text = "$zoomPercent%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = PercentageMinWidth),
        )
        ZoomButton(
            label = "Zoom in",
            description = "Zoom in",
            enabled = zoomPercent < MAX_ZOOM_PERCENT,
            onClick = onZoomIn,
        )
        ZoomButton(
            label = "Reset",
            description = "Reset zoom",
            enabled = zoomPercent != DEFAULT_ZOOM_PERCENT,
            onClick = onReset,
        )
    }
}

@Composable
private fun ZoomButton(
    label: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = description
            },
    ) {
        Text(text = label)
    }
}

@Suppress("LongParameterList")
@Composable
private fun GraphViewport(
    graph: WorkflowGraph,
    nodes: List<GraphNode>,
    layout: GraphLayout,
    nodeWidth: Dp,
    zoom: Float,
    onNodeClick: ((GraphNode) -> Unit)?,
) {
    val density = LocalDensity.current
    val scaledDensity = Density(density.density * zoom, density.fontScale)
    val horizontalState = rememberScrollState()
    val verticalState = rememberScrollState()
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = GraphViewportMaxHeight)
                .horizontalScroll(horizontalState)
                .verticalScroll(verticalState),
    ) {
        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            GraphCanvas(
                graph = graph,
                nodes = nodes,
                layout = layout,
                nodeWidth = nodeWidth,
                onNodeClick = onNodeClick,
            )
        }
    }
}

@Composable
private fun GraphCanvas(
    graph: WorkflowGraph,
    nodes: List<GraphNode>,
    layout: GraphLayout,
    nodeWidth: Dp,
    onNodeClick: ((GraphNode) -> Unit)?,
) {
    val columnCount = layout.columnCount
    val contentWidth = GraphPadding * 2 + nodeWidth * columnCount + ColumnGap * (columnCount - 1).coerceAtLeast(0)
    val contentHeight = GraphPadding * 2 + NodeSlotHeight * layout.rowCount
    Box(modifier = Modifier.size(width = contentWidth, height = contentHeight)) {
        GraphEdges(
            graph = graph,
            positions = layout.positions,
            nodeWidth = nodeWidth,
            modifier = Modifier.matchParentSize(),
        )
        nodes.forEach { node ->
            val position = layout.positions[node.id] ?: return@forEach
            val x = GraphPadding + (nodeWidth + ColumnGap) * position.column
            val y = GraphPadding + NodeSlotHeight * position.row
            GraphNodeCard(
                node = node,
                onClick = onNodeClick?.let { callback -> { callback(node) } },
                modifier =
                    Modifier
                        .offset(x = x, y = y)
                        .width(nodeWidth),
            )
        }
    }
}

@Composable
private fun GraphEdges(
    graph: WorkflowGraph,
    positions: Map<String, GraphPosition>,
    nodeWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val strokeWidth = EdgeStrokeWidth.toPx()
        val arrowLength = EdgeArrowLength.toPx()
        val arrowHalfWidth = arrowLength * EDGE_ARROW_SPREAD
        graph.edges.forEach { edge ->
            if (edge.fromId == edge.toId) return@forEach
            val from = positions[edge.fromId] ?: return@forEach
            val to = positions[edge.toId] ?: return@forEach
            val start =
                Offset(
                    x = (GraphPadding + (nodeWidth + ColumnGap) * from.column + nodeWidth).toPx(),
                    y = (GraphPadding + NodeSlotHeight * from.row + NodeMinHeight / 2).toPx(),
                )
            val end =
                Offset(
                    x = (GraphPadding + (nodeWidth + ColumnGap) * to.column).toPx(),
                    y = (GraphPadding + NodeSlotHeight * to.row + NodeMinHeight / 2).toPx(),
                )
            val delta = end - start
            val distance = delta.getDistance()
            if (distance > 0f) {
                val color = if (edge.isActive) activeColor else inactiveColor
                val direction = delta / distance
                val normal = Offset(-direction.y, direction.x)
                val base = end - direction * arrowLength
                drawLine(color = color, start = start, end = end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(
                    color = color,
                    start = end,
                    end = base + normal * arrowHalfWidth,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = end,
                    end = base - normal * arrowHalfWidth,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun GraphNodeCard(
    node: GraphNode,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val statusLabel =
        when (node.status) {
            GraphNodeStatus.Idle -> "Idle"
            GraphNodeStatus.Running -> "Running"
            GraphNodeStatus.Completed -> "Completed"
            GraphNodeStatus.Failed -> "Failed"
            GraphNodeStatus.Waiting -> "Waiting"
        }
    val statusColor = graphStatusColor(node.status, scheme)
    val shape = MaterialTheme.shapes.medium
    val nodeSemantics =
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = "${node.label}, $statusLabel"
            stateDescription = statusLabel
        }
    val interaction =
        if (onClick == null) {
            nodeSemantics
        } else {
            Modifier
                .clip(shape)
                .clickable(role = Role.Button, onClick = onClick)
                .then(nodeSemantics)
        }
    Surface(
        modifier = modifier.then(interaction),
        shape = shape,
        color = scheme.surface,
        contentColor = scheme.onSurface,
        tonalElevation = NodeTonalElevation,
        border = BorderStroke(NodeBorderWidth, statusColor.copy(alpha = STATUS_BORDER_ALPHA)),
    ) {
        GraphNodeContent(node = node, statusLabel = statusLabel, statusColor = statusColor)
    }
}

@Composable
private fun GraphNodeContent(
    node: GraphNode,
    statusLabel: String,
    statusColor: Color,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = NodeMinHeight)
                .padding(horizontal = NodeHorizontalPadding, vertical = NodeVerticalPadding),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = node.label,
            style = MaterialTheme.typography.titleSmall,
            color = scheme.onSurface,
            maxLines = NODE_LABEL_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        val subtitle = node.subtitle?.takeIf { it.isNotBlank() }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.padding(top = StatusTopPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(StatusDotSize)
                        .background(statusColor, CircleShape)
                        .clearAndSetSemantics {},
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = StatusDotSpacing),
            )
        }
    }
}

private fun graphStatusColor(
    status: GraphNodeStatus,
    scheme: ColorScheme,
): Color =
    when (status) {
        GraphNodeStatus.Idle -> scheme.onSurfaceVariant
        GraphNodeStatus.Running -> scheme.primary
        GraphNodeStatus.Completed -> scheme.tertiary
        GraphNodeStatus.Failed -> scheme.error
        GraphNodeStatus.Waiting -> scheme.secondary
    }
