package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ContextLevel
import io.github.udhayadithya.rumi.core.ContextUsage

private val CardBorderWidth = 1.dp
private val CardTonalElevation = 1.dp
private val MeterPadding = 16.dp
private val MeterSpacing = 8.dp
private val HeaderSpacing = 8.dp
private val FooterSpacing = 12.dp

private const val MIN_PROGRESS = 0f
private const val MAX_PROGRESS = 1f
private const val TOKENS_PER_THOUSAND = 1000
private const val TOKENS_PER_MILLION = 1_000_000
private const val TENTHS = 10

/**
 * Compact meter showing how much of the context window a conversation has consumed.
 *
 * The card exposes the used percentage, remaining raw token count, usage level, and progress range as one merged
 * accessibility node.
 */
@Composable
public fun ContextMeter(
    usage: ContextUsage,
    modifier: Modifier = Modifier,
    title: String = "Context window",
) {
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = levelColor(usage.level, colorScheme)
    val levelLabel = levelLabel(usage.level)
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription =
                        "$title: ${usage.percent} percent used, ${usage.remainingTokens} tokens remaining"
                    stateDescription = levelLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(usage.ratio, MIN_PROGRESS..MAX_PROGRESS)
                },
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = CardTonalElevation,
        border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
    ) {
        ContextMeterContent(usage = usage, title = title, accentColor = accentColor)
    }
}

@Composable
private fun ContextMeterContent(
    usage: ContextUsage,
    title: String,
    accentColor: Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    val usedLabel = "${formatTokenCount(usage.usedTokens)} of ${formatTokenCount(usage.capacityTokens)} tokens"
    val remainingLabel = "${formatTokenCount(usage.remainingTokens)} remaining"
    Column(
        modifier = Modifier.fillMaxWidth().padding(MeterPadding),
        verticalArrangement = Arrangement.spacedBy(MeterSpacing),
    ) {
        ContextMeterHeader(title = title, percentLabel = "${usage.percent}% used", accentColor = accentColor)
        LinearProgressIndicator(
            progress = { usage.ratio },
            modifier = Modifier.fillMaxWidth(),
            color = accentColor,
            trackColor = colorScheme.surfaceVariant,
        )
        ContextMeterFooter(usedLabel = usedLabel, remainingLabel = remainingLabel)
    }
}

@Composable
private fun ContextMeterHeader(
    title: String,
    percentLabel: String,
    accentColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = percentLabel,
            style = MaterialTheme.typography.labelLarge,
            color = accentColor,
        )
    }
}

@Composable
private fun ContextMeterFooter(
    usedLabel: String,
    remainingLabel: String,
) {
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FooterSpacing),
    ) {
        Text(
            text = usedLabel,
            style = MaterialTheme.typography.bodySmall,
            color = secondaryColor,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = remainingLabel,
            style = MaterialTheme.typography.bodySmall,
            color = secondaryColor,
        )
    }
}

private fun formatTokenCount(tokens: Int): String {
    val safeTokens = tokens.coerceAtLeast(0)
    return when {
        safeTokens < TOKENS_PER_THOUSAND -> safeTokens.toString()
        safeTokens >= TOKENS_PER_MILLION -> formatScaledTokenCount(safeTokens, TOKENS_PER_MILLION, "M")
        else -> formatScaledTokenCount(safeTokens, TOKENS_PER_THOUSAND, "k")
    }
}

private fun formatScaledTokenCount(
    tokens: Int,
    unit: Int,
    suffix: String,
): String {
    val whole = tokens / unit
    val remainder = tokens % unit
    val tenths = (remainder * TENTHS + unit / 2) / unit
    return when {
        tenths == 0 -> "$whole$suffix"
        tenths >= TENTHS -> "${whole + 1}$suffix"
        else -> "$whole.$tenths$suffix"
    }
}

private fun levelColor(
    level: ContextLevel,
    colorScheme: ColorScheme,
): Color =
    when (level) {
        ContextLevel.Normal -> colorScheme.primary
        ContextLevel.Warning -> colorScheme.tertiary
        ContextLevel.Critical -> colorScheme.error
    }

private fun levelLabel(level: ContextLevel): String =
    when (level) {
        ContextLevel.Normal -> "Normal"
        ContextLevel.Warning -> "Near limit"
        ContextLevel.Critical -> "Context limit reached"
    }
