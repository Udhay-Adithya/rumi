package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.Source

private val touchTargetSize = 48.dp
private val pillMinSize = 32.dp
private val pillHorizontalPadding = 6.dp

/**
 * Compact inline citation pill such as "[1]".
 *
 * The visual pill stays small while the interactive area fills a 48dp touch target. When [onClick] is provided the
 * citation behaves as a button and triggers a haptic tap if haptics are enabled.
 *
 * @param index Citation number shown inside the brackets.
 * @param modifier Modifier applied to the touch target container.
 * @param source Optional source used to enrich the accessibility description.
 * @param onClick Optional click handler receiving [source]. When null the citation is not interactive.
 */
@Composable
public fun InlineCitation(
    index: Int,
    modifier: Modifier = Modifier,
    source: Source? = null,
    onClick: ((Source?) -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val description = citationDescription(index = index, source = source)
    val interactiveModifier =
        if (onClick != null) {
            Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick(source)
                }
        } else {
            Modifier
        }
    Box(
        modifier =
            modifier
                .sizeIn(minWidth = touchTargetSize, minHeight = touchTargetSize)
                .then(interactiveModifier)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.defaultMinSize(minWidth = pillMinSize, minHeight = pillMinSize),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(modifier = Modifier.padding(horizontal = pillHorizontalPadding), contentAlignment = Alignment.Center) {
                Text(
                    text = "[$index]",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun citationDescription(
    index: Int,
    source: Source?,
): String {
    val title = source?.title?.takeIf { it.isNotBlank() }
    return if (title != null) "Citation $index: $title" else "Citation $index"
}
