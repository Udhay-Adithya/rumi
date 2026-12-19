package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import kotlinx.coroutines.delay

/** Kind of a single normalized line inside a [DiffBlock]. */
public enum class DiffLineKind { Addition, Deletion, Context, Hunk }

/**
 * One normalized line rendered by [DiffBlock].
 *
 * @property kind category that drives the sign, tint, and copy prefix.
 * @property content line text without its diff marker.
 * @property oldLineNumber optional line number in the previous file.
 * @property newLineNumber optional line number in the new file.
 */
@Immutable
public data class DiffLine(
    public val kind: DiffLineKind,
    public val content: String,
    public val oldLineNumber: Int? = null,
    public val newLineNumber: Int? = null,
)

private const val COPY_FEEDBACK_MILLIS = 1400L
private const val ROW_TINT_ALPHA = 0.45f
private const val LINE_NUMBER_ALPHA = 0.7f
private const val HUNK_MARKER = "@@"
private const val GUTTER_NUMBER_COLUMNS = 2

private val CardTonalElevation = 1.dp
private val HeaderStartPadding = 16.dp
private val HeaderEndPadding = 8.dp
private val HeaderTopPadding = 8.dp
private val HeaderBottomPadding = 4.dp
private val HeaderTitleEndPadding = 12.dp
private val CountSpacing = 8.dp
private val RowHorizontalPadding = 12.dp
private val RowVerticalPadding = 4.dp
private val GutterWidth = 56.dp
private val GutterEndPadding = 8.dp
private val SignWidth = 16.dp
private val EmptyVerticalPadding = 20.dp
private val EmptyHorizontalPadding = 16.dp

/**
 * Tonal card that renders pre-normalized diff lines with old and new line numbers and a copy action.
 *
 * Each row paints a tinted background across the full width and scrolls horizontally with the rest of the diff.
 * Additions use a tertiary container tint and a "+" sign, deletions use an error container tint and a "-" sign, context
 * lines stay transparent with a leading space, and hunk headers use a primary container tint and render their content
 * as given. When [onCopy] is provided, a copy button builds plain unified diff text using "+", "-", and space prefixes,
 * and prefixes hunk text with "@@ " when it does not already start with "@@".
 *
 * @param lines normalized diff lines to render.
 * @param modifier applied to the outer card.
 * @param title optional heading used when [filePath] is absent.
 * @param filePath optional file path shown instead of [title].
 * @param onCopy optional callback invoked with the plain diff text after a copy action.
 */
@Composable
public fun DiffBlock(
    lines: List<DiffLine>,
    modifier: Modifier = Modifier,
    title: String? = null,
    filePath: String? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    val additions = lines.count { it.kind == DiffLineKind.Addition }
    val deletions = lines.count { it.kind == DiffLineKind.Deletion }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = CardTonalElevation,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DiffHeader(
                heading = filePath ?: title ?: "Changes",
                lines = lines,
                additions = additions,
                deletions = deletions,
                onCopy = onCopy,
            )
            if (lines.isEmpty()) {
                Text(
                    text = "No changes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier.padding(
                            horizontal = EmptyHorizontalPadding,
                            vertical = EmptyVerticalPadding,
                        ),
                )
            } else {
                DiffLineList(lines = lines)
            }
        }
    }
}

private fun buildPlainDiff(lines: List<DiffLine>): String =
    lines.joinToString(separator = "\n") { line ->
        when (line.kind) {
            DiffLineKind.Addition -> "+${line.content}"
            DiffLineKind.Deletion -> "-${line.content}"
            DiffLineKind.Context -> " ${line.content}"
            DiffLineKind.Hunk -> hunkCopyText(line.content)
        }
    }

private fun hunkCopyText(content: String): String =
    if (content.trimStart().startsWith(HUNK_MARKER)) content else "$HUNK_MARKER $content"

private fun countDescription(
    count: Int,
    singular: String,
    plural: String,
): String = if (count == 1) "1 $singular" else "$count $plural"

@Composable
private fun DiffHeader(
    heading: String,
    lines: List<DiffLine>,
    additions: Int,
    deletions: Int,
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
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(end = HeaderTitleEndPadding),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription =
                        "${countDescription(additions, "addition", "additions")}, " +
                        countDescription(deletions, "deletion", "deletions")
                },
        ) {
            Text(
                text = "+$additions",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text = "-$deletions",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = CountSpacing),
            )
        }
        if (onCopy != null) {
            DiffCopyButton(lines = lines, onCopy = onCopy)
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun DiffCopyButton(
    lines: List<DiffLine>,
    onCopy: (String) -> Unit,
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
            val plainDiff = buildPlainDiff(lines)
            clipboard.setText(AnnotatedString(plainDiff))
            onCopy(plainDiff)
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            showCopied = true
            copyVersion += 1
        },
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = "Copy diff"
            },
    ) {
        Text(text = if (showCopied) "Copied" else "Copy")
    }
}

@Composable
private fun DiffLineList(lines: List<DiffLine>) {
    val scrollState = rememberScrollState()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val viewportWidth = maxWidth
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(min = viewportWidth)
                        .width(IntrinsicSize.Max),
            ) {
                lines.forEach { line -> DiffRow(line = line) }
            }
        }
    }
}

@Composable
private fun DiffRow(line: DiffLine) {
    val background = diffRowBackground(line.kind)
    val sign = diffRowSign(line.kind)
    val contentStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    val numberStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
    val numberColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = LINE_NUMBER_ALPHA)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(background)
                .padding(horizontal = RowHorizontalPadding, vertical = RowVerticalPadding)
                .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
    ) {
        DiffGutter(line = line, style = numberStyle, color = numberColor)
        Text(
            text = sign,
            style = contentStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            maxLines = 1,
            modifier = Modifier.width(SignWidth),
        )
        Text(
            text = line.content,
            style = contentStyle,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            maxLines = 1,
        )
    }
}

@Composable
private fun DiffGutter(
    line: DiffLine,
    style: TextStyle,
    color: Color,
) {
    val showNumbers = line.kind != DiffLineKind.Hunk
    Row(
        modifier =
            Modifier
                .width(GutterWidth)
                .padding(end = GutterEndPadding),
    ) {
        repeat(GUTTER_NUMBER_COLUMNS) { column ->
            val number =
                when {
                    !showNumbers -> null
                    column == 0 -> line.oldLineNumber
                    else -> line.newLineNumber
                }
            Text(
                text = number?.toString().orEmpty(),
                style = style,
                color = color,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun diffRowBackground(kind: DiffLineKind): Color {
    val scheme = MaterialTheme.colorScheme
    return when (kind) {
        DiffLineKind.Addition -> scheme.tertiaryContainer.copy(alpha = ROW_TINT_ALPHA)
        DiffLineKind.Deletion -> scheme.errorContainer.copy(alpha = ROW_TINT_ALPHA)
        DiffLineKind.Hunk -> scheme.primaryContainer.copy(alpha = ROW_TINT_ALPHA)
        DiffLineKind.Context -> Color.Transparent
    }
}

private fun diffRowSign(kind: DiffLineKind): String =
    when (kind) {
        DiffLineKind.Addition -> "+"
        DiffLineKind.Deletion -> "-"
        DiffLineKind.Context -> " "
        DiffLineKind.Hunk -> ""
    }
