package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.TaskItem
import kotlin.math.roundToInt

private val CardBorderWidth = 1.dp
private val CardTonalElevation = 1.dp
private val HeaderHorizontalPadding = 16.dp
private val HeaderTopPadding = 16.dp
private val HeaderBottomPadding = 8.dp
private val HeaderSpacing = 8.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 2.dp
private val RowHorizontalPadding = 16.dp
private val RowVerticalPadding = 12.dp
private val RowMinHeight = 48.dp
private val RowContentSpacing = 4.dp
private val StatusSpacing = 6.dp
private val StatusDotSize = 10.dp
private val ProgressTopPadding = 4.dp
private val EmptyVerticalPadding = 16.dp
private val DividerHorizontalPadding = 16.dp

private const val COUNT_BADGE_CORNER_PERCENT = 50
private const val STATUS_DOT_RADIUS_DIVISOR = 2f
private const val EMPTY_PROGRESS = 0f
private const val FULL_PROGRESS = 1f
private const val PERCENT_SCALE = 100

/**
 * Card listing queued or running tasks with their status and optional progress.
 *
 * Rows become clickable when [onTaskClick] is provided. When [tasks] is empty the card shows [emptyText].
 */
@Composable
public fun TaskQueue(
    tasks: List<TaskItem>,
    modifier: Modifier = Modifier,
    title: String = "Tasks",
    emptyText: String = "No tasks yet",
    onTaskClick: ((TaskItem) -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = CardTonalElevation,
        border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TaskQueueHeader(title = title, count = tasks.size)
            if (tasks.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = RowHorizontalPadding, vertical = EmptyVerticalPadding),
                )
            } else {
                tasks.forEachIndexed { index, task ->
                    TaskRow(task = task, onClick = onTaskClick?.let { click -> { click(task) } })
                    if (index < tasks.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = DividerHorizontalPadding),
                            color = colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskQueueHeader(
    title: String,
    count: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    val countDescription = if (count == 1) "1 task" else "$count tasks"
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = HeaderHorizontalPadding,
                    end = HeaderHorizontalPadding,
                    top = HeaderTopPadding,
                    bottom = HeaderBottomPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Surface(
            modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = countDescription },
            shape = RoundedCornerShape(percent = COUNT_BADGE_CORNER_PERCENT),
            color = colorScheme.secondaryContainer,
            contentColor = colorScheme.onSecondaryContainer,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
            )
        }
    }
}

@Composable
private fun TaskRow(
    task: TaskItem,
    onClick: (() -> Unit)?,
) {
    val colorScheme = MaterialTheme.colorScheme
    val label = statusLabel(task.status)
    val statusColor = statusColor(task.status, colorScheme)
    val rowModifier =
        if (onClick != null) {
            Modifier
                .semantics { contentDescription = taskContentDescription(task, label) }
                .clickable(onClickLabel = "View task", role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .then(rowModifier)
                .padding(horizontal = RowHorizontalPadding, vertical = RowVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(RowContentSpacing),
    ) {
        Text(text = task.title, style = MaterialTheme.typography.bodyLarge)
        task.meta?.takeIf { it.isNotBlank() }?.let { meta ->
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
        task.description?.takeIf { it.isNotBlank() }?.let { description ->
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StatusSpacing),
        ) {
            TaskStatusDot(color = statusColor)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = statusColor)
        }
        task.progress?.let { progress ->
            LinearProgressIndicator(
                progress = { progress.coerceIn(EMPTY_PROGRESS, FULL_PROGRESS) },
                modifier = Modifier.fillMaxWidth().padding(top = ProgressTopPadding),
                color = statusColor,
                trackColor = colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
private fun TaskStatusDot(color: Color) {
    Canvas(modifier = Modifier.size(StatusDotSize).clearAndSetSemantics {}) {
        drawCircle(color = color, radius = size.minDimension / STATUS_DOT_RADIUS_DIVISOR)
    }
}

private fun taskContentDescription(
    task: TaskItem,
    label: String,
): String =
    buildString {
        append(task.title)
        append(", ")
        append(label)
        task.meta?.takeIf { it.isNotBlank() }?.let { meta -> append(", ").append(meta) }
        task.progress?.let { progress ->
            val percent = (progress.coerceIn(EMPTY_PROGRESS, FULL_PROGRESS) * PERCENT_SCALE).roundToInt()
            append(", ").append(percent).append("% complete")
        }
    }

private fun statusColor(
    status: ActivityStatus,
    colorScheme: ColorScheme,
): Color =
    when (status) {
        ActivityStatus.Pending -> colorScheme.outline
        ActivityStatus.InProgress -> colorScheme.primary
        ActivityStatus.WaitingForInput -> colorScheme.tertiary
        ActivityStatus.Completed -> colorScheme.tertiary
        ActivityStatus.Failed -> colorScheme.error
        ActivityStatus.Cancelled -> colorScheme.outline
        ActivityStatus.Skipped -> colorScheme.outline
    }

private fun statusLabel(status: ActivityStatus): String =
    when (status) {
        ActivityStatus.Pending -> "Pending"
        ActivityStatus.InProgress -> "In progress"
        ActivityStatus.WaitingForInput -> "Waiting for input"
        ActivityStatus.Completed -> "Done"
        ActivityStatus.Failed -> "Failed"
        ActivityStatus.Cancelled -> "Cancelled"
        ActivityStatus.Skipped -> "Skipped"
    }
