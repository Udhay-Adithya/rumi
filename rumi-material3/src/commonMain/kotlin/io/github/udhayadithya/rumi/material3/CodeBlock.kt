package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import kotlinx.coroutines.delay

private const val DEFAULT_MAX_COLLAPSED_LINES = 12
private const val COPY_FEEDBACK_MILLIS = 1500L
private const val LINE_NUMBER_ALPHA = 0.7f

private val CardTonalElevation = 1.dp
private val HeaderStartPadding = 16.dp
private val HeaderEndPadding = 8.dp
private val HeaderTopPadding = 8.dp
private val HeaderBottomPadding = 4.dp
private val CodeHorizontalPadding = 16.dp
private val CodeVerticalPadding = 12.dp
private val LineGutterMinWidth = 28.dp
private val LineGutterEndPadding = 12.dp
private val ToggleHorizontalPadding = 8.dp
private val ToggleVerticalPadding = 4.dp

/**
 * Tonal card that renders monospace source text with an optional header, line numbers, and copy action.
 *
 * Lines longer than the viewport scroll horizontally. When [code] has more than [maxCollapsedLines] lines (and
 * [maxCollapsedLines] is positive) and the block is collapsed, only the first [maxCollapsedLines] lines are shown with
 * a toggle to expand the full block. A custom [content] slot replaces the default text when the full block is visible;
 * while collapsed, the limited default rendering stands in for the slot. Pressing copy writes [code] to the clipboard,
 * invokes [onCopy], and briefly confirms with a "Copied" label.
 *
 * @param code source text to display and copy.
 * @param modifier applied to the outer card.
 * @param language optional language label used when [title] is absent and as supporting text otherwise.
 * @param title optional heading shown instead of the default "Code".
 * @param showLineNumbers whether the default rendering includes a line number gutter.
 * @param maxCollapsedLines number of lines shown while collapsed; values of zero or less disable collapsing.
 * @param initiallyExpanded whether the block starts expanded.
 * @param onCopy optional callback invoked with [code] after a copy action.
 * @param content optional slot for custom highlighted rendering of the full block.
 */
@Suppress("LongParameterList")
@Composable
public fun CodeBlock(
    code: String,
    modifier: Modifier = Modifier,
    language: String? = null,
    title: String? = null,
    showLineNumbers: Boolean = true,
    maxCollapsedLines: Int = DEFAULT_MAX_COLLAPSED_LINES,
    initiallyExpanded: Boolean = false,
    onCopy: ((String) -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val lines = remember(code) { code.lines() }
    val lineCount = lines.size
    val isCollapsible = maxCollapsedLines > 0 && lineCount > maxCollapsedLines
    var expanded by remember(code, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val showFullCode = expanded || !isCollapsible
    val headerTitle = title ?: language ?: "Code"
    val supporting = supportingLabel(lineCount = lineCount, language = language.takeIf { title != null })
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = CardTonalElevation,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CodeHeader(title = headerTitle, supporting = supporting, code = code, onCopy = onCopy)
            CodeSurface(
                lines = if (showFullCode) lines else lines.take(maxCollapsedLines),
                showLineNumbers = showLineNumbers,
                showFull = showFullCode,
                content = content,
                modifier = Modifier.fillMaxWidth(),
            )
            if (isCollapsible) {
                ExpandToggle(expanded = expanded, onToggle = { expanded = !expanded })
            }
        }
    }
}

private fun supportingLabel(
    lineCount: Int,
    language: String?,
): String {
    val countLabel = if (lineCount == 1) "1 line" else "$lineCount lines"
    val languageLabel = language?.trim()?.takeIf { it.isNotEmpty() }
    return if (languageLabel == null) countLabel else "$languageLabel, $countLabel"
}

@Composable
private fun CodeHeader(
    title: String,
    supporting: String,
    code: String,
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
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CodeCopyButton(code = code, onCopy = onCopy)
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CodeCopyButton(
    code: String,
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
            clipboard.setText(AnnotatedString(code))
            onCopy?.invoke(code)
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            showCopied = true
            copyVersion += 1
        },
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = "Copy code"
            },
    ) {
        Text(text = if (showCopied) "Copied" else "Copy")
    }
}

@Composable
private fun CodeSurface(
    lines: List<String>,
    showLineNumbers: Boolean,
    showFull: Boolean,
    content: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    Box(
        modifier =
            modifier
                .padding(horizontal = CodeHorizontalPadding, vertical = CodeVerticalPadding)
                .horizontalScroll(scrollState)
                .semantics(mergeDescendants = true) {},
    ) {
        if (content != null && showFull) {
            content()
        } else {
            DefaultCodeLines(lines = lines, showLineNumbers = showLineNumbers)
        }
    }
}

@Composable
private fun DefaultCodeLines(
    lines: List<String>,
    showLineNumbers: Boolean,
) {
    val codeStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    Column {
        lines.forEachIndexed { index, line ->
            CodeLine(
                lineNumber = index + 1,
                line = line,
                showLineNumbers = showLineNumbers,
                codeStyle = codeStyle,
            )
        }
    }
}

@Composable
private fun CodeLine(
    lineNumber: Int,
    line: String,
    showLineNumbers: Boolean,
    codeStyle: TextStyle,
) {
    val numberColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = LINE_NUMBER_ALPHA)
    val codeColor = MaterialTheme.colorScheme.onSurface
    Row {
        if (showLineNumbers) {
            Text(
                text = lineNumber.toString(),
                style = codeStyle,
                color = numberColor,
                textAlign = TextAlign.End,
                softWrap = false,
                modifier =
                    Modifier
                        .widthIn(min = LineGutterMinWidth)
                        .padding(end = LineGutterEndPadding),
            )
        }
        Text(
            text = line.ifEmpty { " " },
            style = codeStyle,
            color = codeColor,
            softWrap = false,
        )
    }
}

@Composable
private fun ExpandToggle(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ToggleHorizontalPadding, vertical = ToggleVerticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(
            onClick = onToggle,
            modifier =
                Modifier.semantics {
                    role = Role.Button
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                },
        ) {
            Text(text = if (expanded) "Collapse" else "Show all")
        }
    }
}
