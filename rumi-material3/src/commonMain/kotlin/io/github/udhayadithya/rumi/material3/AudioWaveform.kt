package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.clampAudioLevel
import kotlin.math.sin

private const val DEFAULT_BAR_COUNT = 24
private const val STATIC_BAR_LEVEL = 0.3f
private const val SYNTHETIC_MIN_LEVEL = 0.25
private const val SYNTHETIC_MAX_LEVEL = 1.0
private const val WAVEFORM_CYCLE_MILLIS = 1600
private const val WAVE_PRIMARY_FREQUENCY = 0.55
private const val WAVE_SECONDARY_FREQUENCY = 0.27
private const val WAVE_HARMONIC = 1.7
private const val WAVE_COMBINE_SCALE = 0.25
private const val WAVE_MID = 0.5
private const val TWO_PI = 6.283185307179586
private const val MIN_BAR_FRACTION = 0.08f
private const val BAR_WIDTH_FRACTION = 0.55f
private const val ACTIVE_ALPHA = 1f
private const val INACTIVE_ALPHA = 0.45f

private val WaveformHeight = 48.dp

/**
 * Rounded-bar audio waveform visual with a fixed default height of 48 dp.
 *
 * When [levels] contains values they are clamped to 0 to 1 and resampled across [barCount] bars, with shorter lists
 * padded by zero-level bars. When [levels] is null or empty the waveform uses synthetic bars: animated within 0.25 to
 * 1.0 while [active] and animations are enabled, otherwise a stable low pattern. The waveform fills the available
 * width and uses [WaveformHeight] unless the caller's [modifier] overrides the height. The outer element exposes
 * "Audio waveform" with an Active or Inactive state while the canvas itself is decorative.
 *
 * @param levels optional audio levels, typically from newest to oldest samples.
 * @param modifier applied to the outer element.
 * @param active whether audio is currently active.
 * @param barCount requested number of bars, clamped to at least one.
 * @param color bar color, defaulting to the theme primary color.
 */
@Composable
public fun AudioWaveform(
    levels: List<Float>? = null,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    barCount: Int = DEFAULT_BAR_COUNT,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val resolvedBarCount = barCount.coerceAtLeast(1)
    val providedLevels = levels?.takeIf { it.isNotEmpty() }
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    val syntheticProgress: Float? =
        if (providedLevels == null && active && animationsEnabled) {
            val transition = rememberInfiniteTransition(label = "audio-waveform")
            val progress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = WAVEFORM_CYCLE_MILLIS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "audio-waveform-progress",
            )
            progress
        } else {
            null
        }
    val barLevels =
        remember(providedLevels, resolvedBarCount, syntheticProgress) {
            when {
                providedLevels != null -> normalizeLevels(providedLevels, resolvedBarCount)
                syntheticProgress != null -> syntheticLevels(resolvedBarCount, syntheticProgress)
                else -> List(resolvedBarCount) { STATIC_BAR_LEVEL }
            }
        }
    val barColor = if (active) color.copy(alpha = ACTIVE_ALPHA) else color.copy(alpha = INACTIVE_ALPHA)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(WaveformHeight)
                .semantics {
                    contentDescription = "Audio waveform"
                    stateDescription = if (active) "Active" else "Inactive"
                },
    ) {
        WaveformCanvas(
            levels = barLevels,
            color = barColor,
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun WaveformCanvas(
    levels: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val slotWidth = size.width / levels.size
        val barWidth = slotWidth * BAR_WIDTH_FRACTION
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        levels.forEachIndexed { index, level ->
            val clamped = clampAudioLevel(level)
            val barHeight = size.height * (MIN_BAR_FRACTION + (1f - MIN_BAR_FRACTION) * clamped)
            val left = index * slotWidth + (slotWidth - barWidth) / 2f
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = corner,
            )
        }
    }
}

private fun normalizeLevels(
    levels: List<Float>,
    barCount: Int,
): List<Float> =
    when {
        levels.size == barCount -> levels.map { clampAudioLevel(it) }
        levels.size > barCount ->
            List(barCount) { index ->
                val sourceIndex = (index.toLong() * levels.size / barCount).toInt().coerceIn(0, levels.lastIndex)
                clampAudioLevel(levels[sourceIndex])
            }
        else ->
            List(barCount) { index ->
                if (index < levels.size) clampAudioLevel(levels[index]) else 0f
            }
    }

private fun syntheticLevels(
    barCount: Int,
    progress: Float,
): List<Float> {
    val cycle = progress * TWO_PI
    return List(barCount) { index ->
        val primary = sin(cycle + index * WAVE_PRIMARY_FREQUENCY)
        val secondary = sin(cycle * WAVE_HARMONIC + index * WAVE_SECONDARY_FREQUENCY)
        val normalized = ((primary + secondary) * WAVE_COMBINE_SCALE + WAVE_MID).coerceIn(0.0, 1.0)
        (SYNTHETIC_MIN_LEVEL + (SYNTHETIC_MAX_LEVEL - SYNTHETIC_MIN_LEVEL) * normalized).toFloat()
    }
}
