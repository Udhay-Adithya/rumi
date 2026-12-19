package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig

private const val LABEL_MAX_LINES = 2

private val RowHorizontalPadding = 4.dp
private val LabelHorizontalPadding = 8.dp

/**
 * Compact branch navigation row with previous and next controls around a branch position label.
 *
 * Previous and next are disabled at the bounds of the branch list. When [branchCount] is zero or less, the label reads
 * "No branches" and both buttons are disabled. An out of range [branchIndex] is clamped for the displayed label and
 * also disables both buttons. The label is a polite live region whose accessibility description always reports the
 * branch position, even when a custom [label] is shown.
 *
 * @param branchIndex zero-based index of the current branch.
 * @param branchCount total number of available branches.
 * @param modifier applied to the outer surface.
 * @param onPrevious invoked when the previous button is enabled and pressed.
 * @param onNext invoked when the next button is enabled and pressed.
 * @param label optional display label replacing "Branch X of Y".
 */
@Suppress("LongParameterList")
@Composable
public fun BranchSwitcher(
    branchIndex: Int,
    branchCount: Int,
    modifier: Modifier = Modifier,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    label: String? = null,
) {
    val safeCount = branchCount.coerceAtLeast(0)
    val hasBranches = safeCount > 0
    val validIndex = hasBranches && branchIndex in 0 until safeCount
    val safeIndex = if (hasBranches) branchIndex.coerceIn(0, safeCount - 1) else 0
    val canGoPrevious = validIndex && safeIndex > 0
    val canGoNext = validIndex && safeIndex < safeCount - 1
    val positionDescription = if (hasBranches) "Branch ${safeIndex + 1} of $safeCount" else "No branches"
    val customLabel = label?.takeIf { it.isNotBlank() }
    val displayLabel =
        when {
            !hasBranches -> "No branches"
            customLabel != null -> customLabel
            else -> positionDescription
        }
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RowHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BranchNavButton(
                label = "Previous",
                description = "Previous branch",
                enabled = canGoPrevious,
                onClick = { runHapticAction(hapticsEnabled, haptics, onPrevious) },
            )
            BranchLabel(
                displayLabel = displayLabel,
                description = positionDescription,
                modifier = Modifier.weight(1f),
            )
            BranchNavButton(
                label = "Next",
                description = "Next branch",
                enabled = canGoNext,
                onClick = { runHapticAction(hapticsEnabled, haptics, onNext) },
            )
        }
    }
}

@Composable
private fun BranchLabel(
    displayLabel: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .padding(horizontal = LabelHorizontalPadding)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = displayLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = LABEL_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun runHapticAction(
    hapticsEnabled: Boolean,
    haptics: HapticFeedback,
    action: () -> Unit,
) {
    if (hapticsEnabled) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    action()
}

@Composable
private fun BranchNavButton(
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
