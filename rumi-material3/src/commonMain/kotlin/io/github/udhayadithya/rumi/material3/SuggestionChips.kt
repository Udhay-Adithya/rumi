package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.PromptSuggestion

private val chipMinHeight = 48.dp
private val chipSpacing = 8.dp
private val chipHorizontalPadding = 16.dp
private val chipBorderWidth = 1.dp
private val sectionSpacing = 8.dp

/**
 * Row of tappable prompt suggestions.
 *
 * Suggestion labels scroll horizontally by default, or wrap across lines when [scrollable] is false. The component
 * renders nothing when [suggestions] is empty. Each chip meets the 48dp minimum touch target and triggers a haptic
 * tap when haptics are enabled.
 *
 * @param suggestions Suggestions to show.
 * @param modifier Modifier applied to the outer column.
 * @param onSuggestionClick Invoked with the tapped suggestion.
 * @param title Optional heading shown above the chips.
 * @param scrollable Whether chips are laid out in a horizontally scrolling row instead of wrapping.
 */
@Composable
public fun SuggestionChips(
    suggestions: List<PromptSuggestion>,
    modifier: Modifier = Modifier,
    onSuggestionClick: (PromptSuggestion) -> Unit,
    title: String? = null,
    scrollable: Boolean = true,
) {
    if (suggestions.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val handleClick: (PromptSuggestion) -> Unit = { suggestion ->
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onSuggestionClick(suggestion)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
        val visibleTitle = title?.takeIf { it.isNotBlank() }
        if (visibleTitle != null) {
            Text(
                text = visibleTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (scrollable) {
            ScrollableSuggestionChips(suggestions = suggestions, onSuggestionClick = handleClick)
        } else {
            WrappingSuggestionChips(suggestions = suggestions, onSuggestionClick = handleClick)
        }
    }
}

@Composable
private fun ScrollableSuggestionChips(
    suggestions: List<PromptSuggestion>,
    onSuggestionClick: (PromptSuggestion) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(chipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        suggestions.forEach { suggestion ->
            SuggestionChipItem(
                label = suggestion.label,
                onClick = { onSuggestionClick(suggestion) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrappingSuggestionChips(
    suggestions: List<PromptSuggestion>,
    onSuggestionClick: (PromptSuggestion) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(chipSpacing),
        verticalArrangement = Arrangement.spacedBy(chipSpacing),
    ) {
        suggestions.forEach { suggestion ->
            SuggestionChipItem(
                label = suggestion.label,
                onClick = { onSuggestionClick(suggestion) },
            )
        }
    }
}

@Composable
private fun SuggestionChipItem(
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
