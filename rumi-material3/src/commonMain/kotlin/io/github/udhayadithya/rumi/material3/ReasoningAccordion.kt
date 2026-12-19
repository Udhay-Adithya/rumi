package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.rememberPulseAlpha

private const val STATE_EXPANDED = "Expanded"
private const val STATE_COLLAPSED = "Collapsed"
private const val SUMMARY_THINKING = "Thinking"
private const val SUMMARY_THOUGHT_PREFIX = "Thought for "
private const val LABEL_WAITING = "Waiting for input"
private const val LABEL_PENDING = "Pending"
private const val LABEL_COMPLETED = "Completed"
private const val LABEL_FAILED = "Failed"
private const val LABEL_CANCELLED = "Cancelled"
private const val LABEL_SKIPPED = "Skipped"
private const val MILLIS_PER_SECOND = 1000L
private const val MILLIS_PER_TENTH = 100L
private const val SECONDS_PER_MINUTE = 60L
private const val MILLIS_PER_MINUTE = 60_000L
private const val CHEVRON_NEAR = 0.25f
private const val CHEVRON_MID = 0.5f
private const val CHEVRON_FAR = 0.75f
private const val CHEVRON_START = 0.32f
private const val CHEVRON_END = 0.68f
private val headerMinHeight = 48.dp
private val headerHorizontalPadding = 12.dp
private val headerVerticalPadding = 4.dp
private val chevronSize = 16.dp
private val chevronStrokeWidth = 2.dp
private val chevronSpacing = 8.dp
private val statusDotSize = 8.dp
private val statusDotSpacing = 6.dp
private val bodyHorizontalPadding = 12.dp
private val bodyTopPadding = 4.dp
private val bodyBottomPadding = 12.dp

/**
 * Collapsible panel that shows a reasoning trace with its progress and duration.
 *
 * The header is a single tappable button. While the status is [ActivityStatus.Pending] or
 * [ActivityStatus.InProgress] the summary shows "Thinking" next to a pulsing dot. Otherwise, when a non-negative
 * [durationMillis] is supplied, the summary reads "Thought for ..." using a compact duration such as "1.2s" or
 * "2m 5s". When expanded, [content] is shown if provided, or [text] as plain body text otherwise.
 *
 * @param text Reasoning trace used as the default body when [content] is null.
 * @param modifier Modifier applied to the outer surface.
 * @param title Header title.
 * @param status Current reasoning status.
 * @param durationMillis Optional elapsed time in milliseconds.
 * @param initiallyExpanded Whether the body starts visible.
 * @param onExpandedChange Optional callback invoked with the requested expanded state when the header is toggled.
 * @param content Optional custom body slot that replaces [text].
 */
@Composable
public fun ReasoningAccordion(
    text: String,
    modifier: Modifier = Modifier,
    title: String = "Reasoning",
    status: ActivityStatus = ActivityStatus.Completed,
    durationMillis: Long? = null,
    initiallyExpanded: Boolean = false,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val toggle: () -> Unit = {
        val next = !expanded
        expanded = next
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onExpandedChange?.invoke(next)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = headerMinHeight)
                        .clickable(role = Role.Button, onClick = toggle)
                        .semantics { stateDescription = if (expanded) STATE_EXPANDED else STATE_COLLAPSED }
                        .padding(horizontal = headerHorizontalPadding, vertical = headerVerticalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReasoningChevron(expanded = expanded, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(chevronSpacing))
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(chevronSpacing))
                ReasoningStatusSummary(status = status, durationMillis = durationMillis)
            }
            ReasoningBody(
                expanded = expanded,
                animationsEnabled = animationsEnabled,
                text = text,
                content = content,
            )
        }
    }
}

@Composable
private fun ReasoningBody(
    expanded: Boolean,
    animationsEnabled: Boolean,
    text: String,
    content: (@Composable () -> Unit)?,
) {
    val body: @Composable () -> Unit = {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = bodyHorizontalPadding,
                        end = bodyHorizontalPadding,
                        top = bodyTopPadding,
                        bottom = bodyBottomPadding,
                    ),
        ) {
            if (content != null) {
                content()
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (animationsEnabled) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            body()
        }
    } else if (expanded) {
        body()
    }
}

@Composable
private fun ReasoningStatusSummary(
    status: ActivityStatus,
    durationMillis: Long?,
) {
    val thinking = status == ActivityStatus.Pending || status == ActivityStatus.InProgress
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (thinking) {
            val pulseAlpha = rememberPulseAlpha()
            Box(
                modifier =
                    Modifier
                        .size(statusDotSize)
                        .clearAndSetSemantics {}
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha), CircleShape),
            )
            Spacer(modifier = Modifier.width(statusDotSpacing))
        }
        Text(
            text = reasoningSummary(status = status, durationMillis = durationMillis),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ReasoningChevron(
    expanded: Boolean,
    color: Color,
) {
    Canvas(modifier = Modifier.size(chevronSize).clearAndSetSemantics {}) {
        val path = Path()
        if (expanded) {
            path.moveTo(size.width * CHEVRON_NEAR, size.height * CHEVRON_START)
            path.lineTo(size.width * CHEVRON_MID, size.height * CHEVRON_END)
            path.lineTo(size.width * CHEVRON_FAR, size.height * CHEVRON_START)
        } else {
            path.moveTo(size.width * CHEVRON_START, size.height * CHEVRON_START)
            path.lineTo(size.width * CHEVRON_END, size.height * CHEVRON_MID)
            path.lineTo(size.width * CHEVRON_START, size.height * CHEVRON_END)
        }
        val stroke = Stroke(width = chevronStrokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(path = path, color = color, style = stroke)
    }
}

private fun reasoningSummary(
    status: ActivityStatus,
    durationMillis: Long?,
): String {
    val thinking = status == ActivityStatus.Pending || status == ActivityStatus.InProgress
    return when {
        thinking -> SUMMARY_THINKING
        durationMillis != null && durationMillis >= 0L -> SUMMARY_THOUGHT_PREFIX + formatDuration(durationMillis)
        else -> reasoningStatusLabel(status)
    }
}

private fun reasoningStatusLabel(status: ActivityStatus): String =
    when (status) {
        ActivityStatus.Pending -> LABEL_PENDING
        ActivityStatus.InProgress -> SUMMARY_THINKING
        ActivityStatus.WaitingForInput -> LABEL_WAITING
        ActivityStatus.Completed -> LABEL_COMPLETED
        ActivityStatus.Failed -> LABEL_FAILED
        ActivityStatus.Cancelled -> LABEL_CANCELLED
        ActivityStatus.Skipped -> LABEL_SKIPPED
    }

private fun formatDuration(durationMillis: Long): String {
    val millis = durationMillis.coerceAtLeast(0L)
    return if (millis < MILLIS_PER_MINUTE) {
        val seconds = millis / MILLIS_PER_SECOND
        val tenths = (millis % MILLIS_PER_SECOND) / MILLIS_PER_TENTH
        "$seconds.${tenths}s"
    } else {
        val totalSeconds = millis / MILLIS_PER_SECOND
        val minutes = totalSeconds / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        "${minutes}m ${seconds}s"
    }
}
