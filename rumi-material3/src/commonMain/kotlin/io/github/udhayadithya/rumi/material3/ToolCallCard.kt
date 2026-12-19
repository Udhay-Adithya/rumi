package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.MessagePart
import io.github.udhayadithya.rumi.core.rememberPulseAlpha

private const val DESCRIPTION_PREFIX = "Tool call: "
private const val STATE_EXPANDED = "Expanded"
private const val STATE_COLLAPSED = "Collapsed"
private const val LABEL_QUEUED = "Queued"
private const val LABEL_RUNNING = "Running"
private const val LABEL_WAITING = "Waiting for input"
private const val LABEL_DONE = "Done"
private const val LABEL_FAILED = "Failed"
private const val LABEL_CANCELLED = "Cancelled"
private const val LABEL_SKIPPED = "Skipped"
private const val SECTION_INPUT = "Input"
private const val SECTION_OUTPUT = "Output"
private const val SECTION_ERROR = "Error"
private const val MILLIS_PER_SECOND = 1000L
private const val MILLIS_PER_TENTH = 100L
private const val SECONDS_PER_MINUTE = 60L
private const val MILLIS_PER_MINUTE = 60_000L
private const val CHEVRON_NEAR = 0.25f
private const val CHEVRON_MID = 0.5f
private const val CHEVRON_FAR = 0.75f
private const val CHEVRON_START = 0.32f
private const val CHEVRON_END = 0.68f
private const val DIVIDER_ALPHA = 0.2f
private val headerMinHeight = 48.dp
private val headerHorizontalPadding = 12.dp
private val headerVerticalPadding = 8.dp
private val statusDotSize = 8.dp
private val statusDotSpacing = 6.dp
private val statusMetaSpacing = 8.dp
private val statusRowSpacing = 2.dp
private val chevronSize = 16.dp
private val chevronStrokeWidth = 2.dp
private val chevronSpacing = 8.dp
private val bodyTopPadding = 4.dp
private val bodyBottomPadding = 12.dp
private val sectionSpacing = 8.dp
private val sectionLabelSpacing = 4.dp
private val dividerBottomSpacing = 8.dp

/**
 * Card that represents one tool invocation with its status, optional duration, and expandable details.
 *
 * The header announces "Tool call: <name>, <status>". When the call has input, output, error text, or custom detail
 * slots, the header becomes a button that toggles the detail section. Failed calls use an error container. Calls that
 * are pending or in progress show a pulsing status dot.
 *
 * @param toolCall Tool call model to display.
 * @param modifier Modifier applied to the card surface.
 * @param initiallyExpanded Whether details start visible.
 * @param onExpandedChange Optional callback invoked with the requested expanded state when details are toggled.
 * @param inputContent Optional slot that replaces the monospace input text.
 * @param outputContent Optional slot that replaces the output and error text sections.
 */
@Composable
public fun ToolCallCard(
    toolCall: MessagePart.ToolCall,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    inputContent: (@Composable () -> Unit)? = null,
    outputContent: (@Composable () -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val statusLabel = toolCallStatusLabel(toolCall.status)
    val isActive = toolCall.status == ActivityStatus.Pending || toolCall.status == ActivityStatus.InProgress
    val isError = toolCall.status == ActivityStatus.Failed
    val hasInput = inputContent != null || toolCall.input.isNotBlank()
    val hasResult = outputContent != null || !toolCall.output.isNullOrBlank() || !toolCall.error.isNullOrBlank()
    val hasDetails = hasInput || hasResult
    val containerColor =
        if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val contentColor =
        if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    val toggle: () -> Unit = {
        val next = !expanded
        expanded = next
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onExpandedChange?.invoke(next)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ToolCallHeader(
                toolCall = toolCall,
                statusLabel = statusLabel,
                isActive = isActive,
                isError = isError,
                isExpanded = expanded,
                hasDetails = hasDetails,
                onToggle = toggle,
            )
            ToolCallBody(
                toolCall = toolCall,
                expanded = expanded,
                animationsEnabled = animationsEnabled,
                isErrorCard = isError,
                inputContent = inputContent,
                outputContent = outputContent,
            )
        }
    }
}

@Composable
private fun ToolCallHeader(
    toolCall: MessagePart.ToolCall,
    statusLabel: String,
    isActive: Boolean,
    isError: Boolean,
    isExpanded: Boolean,
    hasDetails: Boolean,
    onToggle: () -> Unit,
) {
    val description = "$DESCRIPTION_PREFIX${toolCall.name}, $statusLabel"
    val baseModifier = Modifier.fillMaxWidth().heightIn(min = headerMinHeight)
    val headerModifier =
        if (hasDetails) {
            baseModifier
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics {
                    contentDescription = description
                    stateDescription = if (isExpanded) STATE_EXPANDED else STATE_COLLAPSED
                }
        } else {
            baseModifier.semantics { contentDescription = description }
        }
    val secondaryColor =
        if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier =
            headerModifier.padding(
                horizontal = headerHorizontalPadding,
                vertical = headerVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = toolCall.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(statusRowSpacing))
            ToolCallStatusLine(
                statusLabel = statusLabel,
                isActive = isActive,
                isError = isError,
                durationMillis = toolCall.durationMillis,
                secondaryColor = secondaryColor,
            )
        }
        if (hasDetails) {
            Spacer(modifier = Modifier.width(chevronSpacing))
            ToolCallChevron(expanded = isExpanded, color = secondaryColor)
        }
    }
}

@Composable
private fun ToolCallStatusLine(
    statusLabel: String,
    isActive: Boolean,
    isError: Boolean,
    durationMillis: Long?,
    secondaryColor: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isActive) {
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
        val statusColor =
            when {
                isError -> MaterialTheme.colorScheme.error
                isActive -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor,
        )
        val duration = durationMillis?.takeIf { it >= 0L }
        if (duration != null) {
            Spacer(modifier = Modifier.width(statusMetaSpacing))
            Text(
                text = formatToolDuration(duration),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
            )
        }
    }
}

@Composable
private fun ToolCallBody(
    toolCall: MessagePart.ToolCall,
    expanded: Boolean,
    animationsEnabled: Boolean,
    isErrorCard: Boolean,
    inputContent: (@Composable () -> Unit)?,
    outputContent: (@Composable () -> Unit)?,
) {
    val labelColor =
        if (isErrorCard) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val body: @Composable () -> Unit = {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = headerHorizontalPadding,
                        end = headerHorizontalPadding,
                        top = bodyTopPadding,
                        bottom = bodyBottomPadding,
                    ),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing),
        ) {
            HorizontalDivider(
                modifier = Modifier.padding(bottom = dividerBottomSpacing),
                color = LocalContentColor.current.copy(alpha = DIVIDER_ALPHA),
            )
            ToolCallInputSection(
                toolCall = toolCall,
                inputContent = inputContent,
                labelColor = labelColor,
            )
            ToolCallResultSections(
                toolCall = toolCall,
                outputContent = outputContent,
                labelColor = labelColor,
            )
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
private fun ToolCallInputSection(
    toolCall: MessagePart.ToolCall,
    inputContent: (@Composable () -> Unit)?,
    labelColor: Color,
) {
    val hasInputText = toolCall.input.isNotBlank()
    if (inputContent != null || hasInputText) {
        ToolCallSection(label = SECTION_INPUT, labelColor = labelColor) {
            if (inputContent != null) {
                inputContent()
            } else {
                ToolCallMonospaceText(text = toolCall.input)
            }
        }
    }
}

@Composable
private fun ToolCallResultSections(
    toolCall: MessagePart.ToolCall,
    outputContent: (@Composable () -> Unit)?,
    labelColor: Color,
) {
    val hasOutput = !toolCall.output.isNullOrBlank()
    val hasError = !toolCall.error.isNullOrBlank()
    if (outputContent != null) {
        val label = if (hasError && !hasOutput) SECTION_ERROR else SECTION_OUTPUT
        ToolCallSection(label = label, labelColor = labelColor) {
            outputContent()
        }
    } else {
        if (hasOutput) {
            ToolCallSection(label = SECTION_OUTPUT, labelColor = labelColor) {
                ToolCallMonospaceText(text = toolCall.output.orEmpty())
            }
        }
        if (hasError) {
            ToolCallSection(label = SECTION_ERROR, labelColor = labelColor) {
                ToolCallMonospaceText(
                    text = toolCall.error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ToolCallSection(
    label: String,
    labelColor: Color,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(sectionLabelSpacing)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
        )
        content()
    }
}

@Composable
private fun ToolCallMonospaceText(
    text: String,
    color: Color = Color.Unspecified,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        color = if (color == Color.Unspecified) LocalContentColor.current else color,
    )
}

@Composable
private fun ToolCallChevron(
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

private fun toolCallStatusLabel(status: ActivityStatus): String =
    when (status) {
        ActivityStatus.Pending -> LABEL_QUEUED
        ActivityStatus.InProgress -> LABEL_RUNNING
        ActivityStatus.WaitingForInput -> LABEL_WAITING
        ActivityStatus.Completed -> LABEL_DONE
        ActivityStatus.Failed -> LABEL_FAILED
        ActivityStatus.Cancelled -> LABEL_CANCELLED
        ActivityStatus.Skipped -> LABEL_SKIPPED
    }

private fun formatToolDuration(durationMillis: Long): String {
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
