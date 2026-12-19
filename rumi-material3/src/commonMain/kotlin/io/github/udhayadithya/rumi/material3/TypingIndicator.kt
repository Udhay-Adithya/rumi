package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import kotlin.math.abs

private const val DOT_COUNT = 3
private const val DOT_PHASE_STEP = 1f / DOT_COUNT
private const val DOT_CYCLE_MILLIS = 1100
private const val MIN_DOT_ALPHA = 0.3f
private const val MAX_DOT_ALPHA = 1f
private const val STATIC_DOT_ALPHA = 0.6f
private val dotSize = 8.dp
private val dotSpacing = 4.dp

/**
 * Three pulsing dots that indicate the assistant is preparing or typing a response.
 *
 * Motion is skipped and the dots stay static when animations are disabled in the host configuration. The indicator is
 * announced as a polite live region using [label].
 *
 * @param modifier Modifier applied to the dot row.
 * @param label Accessibility label announced for the indicator.
 */
@Composable
public fun TypingIndicator(
    modifier: Modifier = Modifier,
    label: String = "Assistant is typing",
) {
    val dotColor = MaterialTheme.colorScheme.primary
    val progress = typingPulseProgress()
    Row(
        modifier =
            modifier.clearAndSetSemantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(dotSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(DOT_COUNT) { index ->
            TypingDot(alpha = dotAlpha(progress = progress, index = index), color = dotColor)
        }
    }
}

@Composable
private fun typingPulseProgress(): Float? {
    if (!LocalRumiConfig.current.animationsEnabled) return null
    val transition = rememberInfiniteTransition(label = "typing-indicator")
    val progress by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = DOT_CYCLE_MILLIS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "typing-indicator-progress",
        )
    return progress
}

private fun dotAlpha(
    progress: Float?,
    index: Int,
): Float {
    if (progress == null) return STATIC_DOT_ALPHA
    val phase = (progress + index * DOT_PHASE_STEP) % 1f
    val wave = 1f - abs(phase * 2f - 1f)
    return MIN_DOT_ALPHA + (MAX_DOT_ALPHA - MIN_DOT_ALPHA) * wave
}

@Composable
private fun TypingDot(
    alpha: Float,
    color: Color,
) {
    Box(
        modifier =
            Modifier
                .size(dotSize)
                .clearAndSetSemantics {}
                .background(color.copy(alpha = alpha), CircleShape),
    )
}
