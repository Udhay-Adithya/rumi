package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig

private const val LABEL_COPY = "Copy"
private const val LABEL_RETRY = "Retry"
private const val LABEL_LIKE = "Like"
private const val LABEL_DISLIKE = "Dislike"
private const val LABEL_SHARE = "Share"
private val actionMinHeight = 48.dp
private val actionSpacing = 4.dp
private val actionHorizontalPadding = 12.dp
private val actionVerticalPadding = 0.dp

/**
 * Row of compact text actions for a message.
 *
 * Each action is rendered only when its flag is true, and the row scrolls horizontally on narrow screens. Every
 * button keeps a 48dp minimum touch target.
 *
 * @param modifier Modifier applied to the scrolling row.
 * @param canCopy Whether the Copy action is shown.
 * @param canRetry Whether the Retry action is shown.
 * @param canLike Whether the Like action is shown.
 * @param canDislike Whether the Dislike action is shown.
 * @param canShare Whether the Share action is shown.
 * @param onCopy Invoked when Copy is clicked.
 * @param onRetry Invoked when Retry is clicked.
 * @param onLike Invoked when Like is clicked.
 * @param onDislike Invoked when Dislike is clicked.
 * @param onShare Invoked when Share is clicked.
 */
@Composable
public fun MessageActions(
    modifier: Modifier = Modifier,
    canCopy: Boolean = true,
    canRetry: Boolean = false,
    canLike: Boolean = false,
    canDislike: Boolean = false,
    canShare: Boolean = false,
    onCopy: () -> Unit = {},
    onRetry: () -> Unit = {},
    onLike: () -> Unit = {},
    onDislike: () -> Unit = {},
    onShare: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val triggerHaptic: () -> Unit = {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(actionSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canCopy) {
            MessageActionButton(
                label = LABEL_COPY,
                onClick = {
                    triggerHaptic()
                    onCopy()
                },
            )
        }
        if (canRetry) {
            MessageActionButton(label = LABEL_RETRY, onClick = onRetry)
        }
        if (canLike) {
            MessageActionButton(
                label = LABEL_LIKE,
                onClick = {
                    triggerHaptic()
                    onLike()
                },
            )
        }
        if (canDislike) {
            MessageActionButton(label = LABEL_DISLIKE, onClick = onDislike)
        }
        if (canShare) {
            MessageActionButton(label = LABEL_SHARE, onClick = onShare)
        }
    }
}

@Composable
private fun MessageActionButton(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = actionMinHeight),
        contentPadding = PaddingValues(horizontal = actionHorizontalPadding, vertical = actionVerticalPadding),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}
