package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.PromptSuggestion

private val horizontalPadding = 24.dp
private val verticalPadding = 24.dp
private val leadingSpacing = 16.dp
private val descriptionTopPadding = 8.dp
private val suggestionsTopPadding = 24.dp
private val chipMinHeight = 48.dp
private val chipSpacing = 8.dp
private val chipHorizontalPadding = 16.dp
private val chipBorderWidth = 1.dp

/**
 * Centered placeholder shown when a thread has no messages yet.
 *
 * @param modifier Modifier applied to the outer column. Pass a size modifier to center the content in the available
 *   space.
 * @param title Heading shown at the top of the empty state.
 * @param description Optional supporting copy below the title.
 * @param suggestions Optional prompt suggestions rendered as wrapping chips.
 * @param onSuggestionClick Invoked with the tapped suggestion.
 * @param leadingContent Optional slot rendered above the title, such as a logo or illustration.
 */
@Composable
public fun EmptyThread(
    modifier: Modifier = Modifier,
    title: String = "How can I help?",
    description: String? = null,
    suggestions: List<PromptSuggestion> = emptyList(),
    onSuggestionClick: (PromptSuggestion) -> Unit = {},
    leadingContent: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (leadingContent != null) {
            Box(modifier = Modifier.padding(bottom = leadingSpacing)) {
                leadingContent()
            }
        }
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        val visibleDescription = description?.takeIf { it.isNotBlank() }
        if (visibleDescription != null) {
            Text(
                text = visibleDescription,
                modifier = Modifier.padding(top = descriptionTopPadding),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (suggestions.isNotEmpty()) {
            EmptyThreadSuggestions(
                suggestions = suggestions,
                onSuggestionClick = onSuggestionClick,
                modifier = Modifier.padding(top = suggestionsTopPadding),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyThreadSuggestions(
    suggestions: List<PromptSuggestion>,
    onSuggestionClick: (PromptSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(chipSpacing, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(chipSpacing),
    ) {
        suggestions.forEach { suggestion ->
            EmptyThreadChip(
                label = suggestion.label,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSuggestionClick(suggestion)
                },
            )
        }
    }
}

@Composable
private fun EmptyThreadChip(
    label: String,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier =
            Modifier
                .heightIn(min = chipMinHeight)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(width = chipBorderWidth, color = MaterialTheme.colorScheme.outlineVariant, shape = shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = chipHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
