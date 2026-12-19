package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.Checkpoint
import io.github.udhayadithya.rumi.core.LocalRumiConfig

private const val PILL_TEXT_ALPHA = 0.82f

private val SectionVerticalPadding = 8.dp
private val PillMinSize = 48.dp
private val PillHorizontalPadding = 16.dp
private val PillVerticalPadding = 8.dp
private val PillBorderWidth = 1.dp
private val PillElevation = 1.dp
private val ActionsTopPadding = 4.dp

/**
 * Checkpoint marker for a conversation thread, rendered as a horizontal divider with a centered pill.
 *
 * Without restore or fork actions the pill is static. When at least one action is supplied the pill becomes a button
 * that toggles an inline action row containing "Restore" and "Fork" for the callbacks that are present. Expansion
 * animates when animations are enabled in [LocalRumiConfig] and switches instantly otherwise.
 *
 * @param checkpoint checkpoint metadata shown in the pill.
 * @param modifier applied to the outer column.
 * @param onRestore optional restore action; enabling it makes the divider interactive.
 * @param onFork optional fork action; enabling it makes the divider interactive.
 */
@Composable
public fun CheckpointDivider(
    checkpoint: Checkpoint,
    modifier: Modifier = Modifier,
    onRestore: (() -> Unit)? = null,
    onFork: (() -> Unit)? = null,
) {
    val hasActions = onRestore != null || onFork != null
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val haptics = LocalHapticFeedback.current
    var expanded by remember(checkpoint.id) { mutableStateOf(false) }
    val performAction: (() -> Unit) -> Unit = { action ->
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        action()
    }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = SectionVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            CheckpointPill(
                checkpoint = checkpoint,
                expanded = expanded,
                interactive = hasActions,
                onToggle = { expanded = !expanded },
            )
        }
        if (hasActions) {
            if (animationsEnabled) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    CheckpointActions(onRestore = onRestore, onFork = onFork, performAction = performAction)
                }
            } else if (expanded) {
                CheckpointActions(onRestore = onRestore, onFork = onFork, performAction = performAction)
            }
        }
    }
}

@Composable
private fun CheckpointPill(
    checkpoint: Checkpoint,
    expanded: Boolean,
    interactive: Boolean,
    onToggle: () -> Unit,
) {
    val interactionModifier =
        if (interactive) {
            Modifier
                .defaultMinSize(minWidth = PillMinSize, minHeight = PillMinSize)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics {
                    role = Role.Button
                    contentDescription = "Checkpoint: ${checkpoint.label}"
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                }
        } else {
            Modifier
        }
    Surface(
        modifier = interactionModifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        tonalElevation = PillElevation,
        border = BorderStroke(PillBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        CheckpointPillText(checkpoint = checkpoint)
    }
}

@Composable
private fun CheckpointPillText(checkpoint: Checkpoint) {
    Column(
        modifier = Modifier.padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Checkpoint: ${checkpoint.label}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val timestamp = checkpoint.timestampLabel?.takeIf { it.isNotBlank() }
        if (timestamp != null) {
            Text(
                text = timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = PILL_TEXT_ALPHA),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CheckpointActions(
    onRestore: (() -> Unit)?,
    onFork: (() -> Unit)?,
    performAction: (() -> Unit) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = ActionsTopPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onRestore != null) {
            TextButton(
                onClick = { performAction(onRestore) },
                modifier = Modifier.semantics { role = Role.Button },
            ) {
                Text(text = "Restore")
            }
        }
        if (onFork != null) {
            TextButton(
                onClick = { performAction(onFork) },
                modifier = Modifier.semantics { role = Role.Button },
            ) {
                Text(text = "Fork")
            }
        }
    }
}
