package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.PlanStep

private val CardBorderWidth = 1.dp
private val CardTonalElevation = 1.dp
private val HeaderHorizontalPadding = 16.dp
private val HeaderVerticalPadding = 8.dp
private val HeaderMinHeight = 48.dp
private val HeaderSpacing = 12.dp
private val SummarySpacing = 2.dp
private val ChevronSize = 24.dp
private val ChevronStrokeWidth = 2.dp
private val ProgressHorizontalPadding = 16.dp
private val ProgressBottomPadding = 8.dp
private val StepHorizontalPadding = 16.dp
private val StepVerticalPadding = 8.dp
private val StepMinHeight = 48.dp
private val StepSpacing = 12.dp
private val StepTextSpacing = 2.dp
private val StatusSpacing = 6.dp
private val StatusDotSize = 10.dp

private const val STATUS_DOT_RADIUS_DIVISOR = 2f
private const val EMPTY_PROGRESS = 0f
private const val FULL_PROGRESS = 1f
private const val CHEVRON_LEFT_FRACTION = 0.22f
private const val CHEVRON_RIGHT_FRACTION = 0.78f
private const val CHEVRON_CENTER_FRACTION = 0.5f
private const val CHEVRON_TOP_FRACTION = 0.38f
private const val CHEVRON_BOTTOM_FRACTION = 0.64f
private const val CHEVRON_COLLAPSED_DEGREES = 0f
private const val CHEVRON_EXPANDED_DEGREES = 180f
private const val STATE_EXPANDED = "Expanded"
private const val STATE_COLLAPSED = "Collapsed"

/**
 * Card that summarizes a multi-step plan with progress and an expandable list of steps.
 *
 * The header toggles the step list and reports expansion changes through [onExpandedChange]. Step rows are only
 * clickable when [onStepClick] is provided.
 */
@Suppress("LongParameterList")
@Composable
public fun PlanCard(
    steps: List<PlanStep>,
    modifier: Modifier = Modifier,
    title: String = "Plan",
    initiallyExpanded: Boolean = true,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onStepClick: ((PlanStep) -> Unit)? = null,
) {
    var expanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val completedCount = steps.count { it.status == ActivityStatus.Completed }
    val progress = completionRatio(completedCount, steps.size)
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val colorScheme = MaterialTheme.colorScheme
    val toggleExpanded: () -> Unit = {
        val nextExpanded = !expanded
        expanded = nextExpanded
        onExpandedChange?.invoke(nextExpanded)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = CardTonalElevation,
        border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PlanHeader(
                title = title,
                completedCount = completedCount,
                totalCount = steps.size,
                expanded = expanded,
                onToggle = toggleExpanded,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = ProgressHorizontalPadding,
                            end = ProgressHorizontalPadding,
                            bottom = ProgressBottomPadding,
                        ),
                color = colorScheme.primary,
                trackColor = colorScheme.surfaceVariant,
            )
            PlanStepList(
                steps = steps,
                expanded = expanded,
                animated = animationsEnabled,
                onStepClick = onStepClick,
            )
        }
    }
}

@Composable
private fun PlanHeader(
    title: String,
    completedCount: Int,
    totalCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val stateLabel = if (expanded) STATE_EXPANDED else STATE_COLLAPSED
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = HeaderMinHeight)
                .semantics { stateDescription = stateLabel }
                .clickable(
                    onClickLabel = if (expanded) "Collapse $title" else "Expand $title",
                    role = Role.Button,
                    onClick = onToggle,
                ).padding(horizontal = HeaderHorizontalPadding, vertical = HeaderVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SummarySpacing),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "$completedCount of $totalCount done",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        PlanChevron(expanded = expanded)
    }
}

@Composable
private fun PlanChevron(expanded: Boolean) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val degrees = if (expanded) CHEVRON_EXPANDED_DEGREES else CHEVRON_COLLAPSED_DEGREES
    Canvas(modifier = Modifier.size(ChevronSize).clearAndSetSemantics {}) {
        val path = Path()
        path.moveTo(size.width * CHEVRON_LEFT_FRACTION, size.height * CHEVRON_TOP_FRACTION)
        path.lineTo(size.width * CHEVRON_CENTER_FRACTION, size.height * CHEVRON_BOTTOM_FRACTION)
        path.lineTo(size.width * CHEVRON_RIGHT_FRACTION, size.height * CHEVRON_TOP_FRACTION)
        rotate(degrees = degrees) {
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = ChevronStrokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun PlanStepList(
    steps: List<PlanStep>,
    expanded: Boolean,
    animated: Boolean,
    onStepClick: ((PlanStep) -> Unit)?,
) {
    val stepContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            steps.forEach { step ->
                PlanStepRow(
                    step = step,
                    onClick = onStepClick?.let { click -> { click(step) } },
                )
            }
        }
    }
    if (animated) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            stepContent()
        }
    } else if (expanded) {
        stepContent()
    }
}

@Composable
private fun PlanStepRow(
    step: PlanStep,
    onClick: (() -> Unit)?,
) {
    val colorScheme = MaterialTheme.colorScheme
    val label = statusLabel(step.status)
    val statusColor = statusColor(step.status, colorScheme)
    val stepModifier =
        if (onClick != null) {
            Modifier
                .semantics { contentDescription = stepContentDescription(step, label) }
                .clickable(onClickLabel = "View step", role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = StepMinHeight)
                .then(stepModifier)
                .padding(horizontal = StepHorizontalPadding, vertical = StepVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StepSpacing),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(StepTextSpacing),
        ) {
            Text(text = step.title, style = MaterialTheme.typography.bodyLarge)
            step.description?.takeIf { it.isNotBlank() }?.let { description ->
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
                PlanStatusDot(color = statusColor)
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = statusColor)
            }
        }
    }
}

@Composable
private fun PlanStatusDot(color: Color) {
    Canvas(modifier = Modifier.size(StatusDotSize).clearAndSetSemantics {}) {
        drawCircle(color = color, radius = size.minDimension / STATUS_DOT_RADIUS_DIVISOR)
    }
}

private fun completionRatio(
    completedCount: Int,
    totalCount: Int,
): Float =
    if (totalCount <= 0) {
        EMPTY_PROGRESS
    } else {
        (completedCount.toFloat() / totalCount.toFloat()).coerceIn(EMPTY_PROGRESS, FULL_PROGRESS)
    }

private fun stepContentDescription(
    step: PlanStep,
    label: String,
): String = listOfNotNull(step.title, step.description?.takeIf { it.isNotBlank() }, label).joinToString(", ")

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
