package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import kotlinx.coroutines.delay

private val TerminalBackground = Color(0xFF111827)
private val TerminalForeground = Color(0xFFE5E7EB)
private val TerminalAccent = Color(0xFF34D399)
private val TerminalError = Color(0xFFF87171)

private const val COPY_FEEDBACK_MILLIS = 1500L
private const val MUTED_ALPHA = 0.68f
private const val TRACK_ALPHA = 0.2f
private const val EXIT_OK = 0

private val HeaderStartPadding = 16.dp
private val HeaderEndPadding = 8.dp
private val HeaderTopPadding = 8.dp
private val HeaderBottomPadding = 4.dp
private val ContentHorizontalPadding = 16.dp
private val CommandVerticalPadding = 6.dp
private val OutputBottomPadding = 12.dp
private val StatusDotSize = 8.dp
private val StatusDotSpacing = 6.dp
private val ProgressHeight = 4.dp
private val ProgressCornerRadius = 2.dp
private val ProgressBottomPadding = 8.dp

/**
 * Dark terminal-styled card for showing a command, its output, and execution status.
 *
 * The header shows a title, a readable status label, and a copy action that writes [output] to the clipboard and
 * invokes [onCopy]. When [command] is present it is shown with [prompt] on a horizontally scrollable line. Output is
 * rendered with a custom [outputContent] slot when supplied, otherwise as scrollable monospace text, falling back to
 * "No output" for blank output. In progress runs show an indeterminate progress bar when animations are enabled and a
 * static track when they are disabled.
 *
 * @param output terminal output text, used by the default rendering and the copy action.
 * @param modifier applied to the outer card.
 * @param command optional command line shown beneath the header.
 * @param title optional heading shown instead of "Terminal".
 * @param prompt prompt prefix placed before [command].
 * @param status lifecycle state that drives the status label and progress indicator.
 * @param exitCode optional process exit code shown when [status] is [ActivityStatus.Completed].
 * @param onCopy optional callback invoked with [output] after a copy action.
 * @param outputContent optional slot replacing the default output text.
 */
@Suppress("LongParameterList")
@Composable
public fun TerminalBlock(
    output: String,
    modifier: Modifier = Modifier,
    command: String? = null,
    title: String? = null,
    prompt: String = "$",
    status: ActivityStatus = ActivityStatus.Completed,
    exitCode: Int? = null,
    onCopy: ((String) -> Unit)? = null,
    outputContent: (@Composable () -> Unit)? = null,
) {
    val label = terminalStatusLabel(status = status, exitCode = exitCode)
    val tint = terminalStatusColor(status = status, exitCode = exitCode)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = TerminalBackground,
        contentColor = TerminalForeground,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = OutputBottomPadding),
        ) {
            TerminalHeader(
                title = title ?: "Terminal",
                statusLabel = label,
                statusTint = tint,
                output = output,
                onCopy = onCopy,
            )
            if (status == ActivityStatus.InProgress) {
                TerminalProgress(animationsEnabled = LocalRumiConfig.current.animationsEnabled)
            }
            if (command != null) {
                TerminalCommand(command = command, prompt = prompt)
            }
            TerminalOutput(output = output, outputContent = outputContent)
        }
    }
}

private fun terminalStatusLabel(
    status: ActivityStatus,
    exitCode: Int?,
): String =
    when (status) {
        ActivityStatus.Pending -> "Pending"
        ActivityStatus.InProgress -> "Running"
        ActivityStatus.WaitingForInput -> "Waiting for input"
        ActivityStatus.Completed -> if (exitCode == null) "Done" else "Exit $exitCode"
        ActivityStatus.Failed -> "Failed"
        ActivityStatus.Cancelled -> "Cancelled"
        ActivityStatus.Skipped -> "Skipped"
    }

private fun terminalStatusColor(
    status: ActivityStatus,
    exitCode: Int?,
): Color =
    when {
        status == ActivityStatus.Failed -> TerminalError
        status == ActivityStatus.Completed && exitCode != null && exitCode != EXIT_OK -> TerminalError
        status == ActivityStatus.Pending ||
            status == ActivityStatus.Cancelled ||
            status == ActivityStatus.Skipped -> TerminalForeground.copy(alpha = MUTED_ALPHA)
        else -> TerminalAccent
    }

@Composable
private fun TerminalHeader(
    title: String,
    statusLabel: String,
    statusTint: Color,
    output: String,
    onCopy: ((String) -> Unit)?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = HeaderStartPadding,
                    end = HeaderEndPadding,
                    top = HeaderTopPadding,
                    bottom = HeaderBottomPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TerminalForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TerminalStatusLine(label = statusLabel, tint = statusTint)
        }
        TerminalCopyButton(output = output, onCopy = onCopy)
    }
}

@Composable
private fun TerminalStatusLine(
    label: String,
    tint: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier =
                Modifier
                    .size(StatusDotSize)
                    .background(tint, CircleShape)
                    .clearAndSetSemantics {},
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = StatusDotSpacing),
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun TerminalCopyButton(
    output: String,
    onCopy: ((String) -> Unit)?,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    var copyVersion by remember { mutableStateOf(0) }
    var showCopied by remember { mutableStateOf(false) }
    LaunchedEffect(copyVersion) {
        if (copyVersion > 0) {
            delay(COPY_FEEDBACK_MILLIS)
            showCopied = false
        }
    }
    TextButton(
        onClick = {
            clipboard.setText(AnnotatedString(output))
            onCopy?.invoke(output)
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            showCopied = true
            copyVersion += 1
        },
        colors = ButtonDefaults.textButtonColors(contentColor = TerminalAccent),
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = "Copy terminal output"
            },
    ) {
        Text(text = if (showCopied) "Copied" else "Copy")
    }
}

@Composable
private fun TerminalProgress(animationsEnabled: Boolean) {
    if (animationsEnabled) {
        LinearProgressIndicator(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentHorizontalPadding, vertical = ProgressBottomPadding)
                    .height(ProgressHeight),
            color = TerminalAccent,
            trackColor = TerminalForeground.copy(alpha = TRACK_ALPHA),
        )
    } else {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentHorizontalPadding, vertical = ProgressBottomPadding)
                    .height(ProgressHeight)
                    .background(
                        color = TerminalForeground.copy(alpha = TRACK_ALPHA),
                        shape = RoundedCornerShape(ProgressCornerRadius),
                    ).clearAndSetSemantics {},
        )
    }
}

@Composable
private fun TerminalCommand(
    command: String,
    prompt: String,
) {
    val style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    val promptAndCommand =
        buildAnnotatedString {
            withStyle(SpanStyle(color = TerminalAccent)) {
                append(prompt)
                append(" ")
            }
            append(command)
        }
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentHorizontalPadding, vertical = CommandVerticalPadding)
                .horizontalScroll(rememberScrollState())
                .semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = promptAndCommand,
            style = style,
            color = TerminalForeground,
            softWrap = false,
        )
    }
}

@Composable
private fun TerminalOutput(
    output: String,
    outputContent: (@Composable () -> Unit)?,
) {
    val style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentHorizontalPadding)
                .semantics(mergeDescendants = true) {},
    ) {
        when {
            outputContent != null -> {
                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    outputContent()
                }
            }
            output.isBlank() -> {
                Text(
                    text = "No output",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TerminalForeground.copy(alpha = MUTED_ALPHA),
                )
            }
            else -> {
                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Text(
                        text = output,
                        style = style,
                        color = TerminalForeground,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
