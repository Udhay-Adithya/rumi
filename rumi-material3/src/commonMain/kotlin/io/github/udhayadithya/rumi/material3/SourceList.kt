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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.Source
import io.github.udhayadithya.rumi.core.resolvedDomain

private const val STATE_EXPANDED = "Expanded"
private const val STATE_COLLAPSED = "Collapsed"
private const val CHEVRON_NEAR = 0.25f
private const val CHEVRON_MID = 0.5f
private const val CHEVRON_FAR = 0.75f
private const val CHEVRON_START = 0.32f
private const val CHEVRON_END = 0.68f
private val headerMinHeight = 48.dp
private val headerHorizontalPadding = 4.dp
private val headerVerticalPadding = 4.dp
private val chevronSize = 16.dp
private val chevronStrokeWidth = 2.dp
private val chevronSpacing = 8.dp
private val countSpacing = 8.dp
private val countHorizontalPadding = 8.dp
private val countVerticalPadding = 2.dp
private val rowsTopPadding = 4.dp
private val rowSpacing = 4.dp
private val rowMinHeight = 48.dp
private val rowHorizontalPadding = 4.dp
private val rowVerticalPadding = 6.dp
private val badgeMinSize = 24.dp
private val badgeHorizontalPadding = 4.dp
private val badgeSpacing = 10.dp
private val rowTextSpacing = 2.dp

/**
 * Collapsible list of sources backing a response.
 *
 * The header shows the title and source count and toggles the list on tap. Each row displays an index badge, title,
 * resolved domain, and an optional two-line snippet. Rows are tappable only when [onSourceClick] is provided, in which
 * case they expose a "Source n: title, domain" accessibility label and a button role.
 *
 * @param sources Sources to show. Nothing is rendered when the list is empty.
 * @param modifier Modifier applied to the outer column.
 * @param title Header title.
 * @param initiallyExpanded Whether source rows start visible.
 * @param onSourceClick Optional click handler for source rows.
 */
@Composable
public fun SourceList(
    sources: List<Source>,
    modifier: Modifier = Modifier,
    title: String = "Sources",
    initiallyExpanded: Boolean = true,
    onSourceClick: ((Source) -> Unit)? = null,
) {
    if (sources.isEmpty()) return
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val toggle: () -> Unit = {
        expanded = !expanded
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = headerMinHeight)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClick = toggle)
                    .semantics { stateDescription = if (expanded) STATE_EXPANDED else STATE_COLLAPSED }
                    .padding(horizontal = headerHorizontalPadding, vertical = headerVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SourceListChevron(expanded = expanded, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(chevronSpacing))
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(countSpacing))
            SourceCountBadge(count = sources.size)
        }
        SourceRows(
            expanded = expanded,
            animationsEnabled = animationsEnabled,
            sources = sources,
            onSourceClick = onSourceClick,
        )
    }
}

@Composable
private fun SourceCountBadge(count: Int) {
    Box(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = countHorizontalPadding, vertical = countVerticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun SourceRows(
    expanded: Boolean,
    animationsEnabled: Boolean,
    sources: List<Source>,
    onSourceClick: ((Source) -> Unit)?,
) {
    val rows: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = rowsTopPadding),
            verticalArrangement = Arrangement.spacedBy(rowSpacing),
        ) {
            sources.forEachIndexed { position, source ->
                val handleClick: (() -> Unit)? =
                    onSourceClick?.let { callback ->
                        { callback(source) }
                    }
                SourceRow(
                    source = source,
                    number = source.index ?: (position + 1),
                    onClick = handleClick,
                )
            }
        }
    }
    if (animationsEnabled) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            rows()
        }
    } else if (expanded) {
        rows()
    }
}

@Composable
private fun SourceRow(
    source: Source,
    number: Int,
    onClick: (() -> Unit)?,
) {
    val domain = source.resolvedDomain()
    val baseModifier = Modifier.fillMaxWidth().heightIn(min = rowMinHeight)
    val rowModifier =
        if (onClick != null) {
            baseModifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "Source $number: ${source.title}, $domain" }
                .padding(horizontal = rowHorizontalPadding, vertical = rowVerticalPadding)
        } else {
            baseModifier
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = rowHorizontalPadding, vertical = rowVerticalPadding)
        }
    Row(modifier = rowModifier, verticalAlignment = Alignment.Top) {
        SourceIndexBadge(number = number)
        Spacer(modifier = Modifier.width(badgeSpacing))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(rowTextSpacing),
        ) {
            Text(
                text = source.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (domain.isNotBlank()) {
                Text(
                    text = domain,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val snippet = source.snippet?.takeIf { it.isNotBlank() }
            if (snippet != null) {
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SourceIndexBadge(number: Int) {
    Box(
        modifier =
            Modifier
                .defaultMinSize(minWidth = badgeMinSize, minHeight = badgeMinSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = badgeHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun SourceListChevron(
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
