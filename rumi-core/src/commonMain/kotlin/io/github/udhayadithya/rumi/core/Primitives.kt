package io.github.udhayadithya.rumi.core

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Brush that sweeps a soft highlight across a loading surface.
 *
 * Returns a static low-alpha [SolidColor] when [LocalRumiConfig] disables animations, or when [durationMillis] is not
 * positive.
 */
@Composable
public fun rememberShimmerBrush(
    color: Color = LocalRumiContentColor.current,
    durationMillis: Int = 1200,
): Brush {
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    if (!animationsEnabled || durationMillis <= 0) {
        return remember(color) { SolidColor(color.copy(alpha = STATIC_ALPHA)) }
    }
    val transition = rememberInfiniteTransition(label = "rumi-shimmer")
    val progress =
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = durationMillis, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "rumi-shimmer-progress",
        )
    return remember(color, progress) { ShimmerShaderBrush(color = color, progress = progress) }
}

/**
 * Pulsing alpha between [minAlpha] and [maxAlpha].
 *
 * Returns [maxAlpha] when animations are disabled in [LocalRumiConfig].
 */
@Composable
public fun rememberPulseAlpha(
    minAlpha: Float = 0.35f,
    maxAlpha: Float = 1f,
    durationMillis: Int = 900,
): Float {
    val safeMin = minAlpha.coerceIn(0f, 1f)
    val safeMax = maxAlpha.coerceIn(safeMin, 1f)
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    if (!animationsEnabled || durationMillis <= 0 || safeMin == safeMax) return safeMax
    val transition = rememberInfiniteTransition(label = "rumi-pulse")
    val alpha by transition.animateFloat(
        initialValue = safeMin,
        targetValue = safeMax,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "rumi-pulse-alpha",
    )
    return alpha
}

/**
 * Small decorative block cursor for streaming text.
 *
 * The cursor carries no semantics. Hosts should expose streaming status through the surrounding text or a live region.
 */
@Composable
public fun StreamingCursor(
    modifier: Modifier = Modifier,
    color: Color = LocalRumiContentColor.current,
    width: Dp = 8.dp,
    height: Dp = 16.dp,
) {
    val alpha = rememberPulseAlpha(minAlpha = 0.25f, maxAlpha = 1f, durationMillis = 700)
    Box(
        modifier =
            modifier
                .size(width = width, height = height)
                .clearAndSetSemantics {}
                .background(color.copy(alpha = alpha), RoundedCornerShape(2.dp)),
    )
}

private const val STATIC_ALPHA = 0.24f

private class ShimmerShaderBrush(
    private val color: Color,
    private val progress: State<Float>,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val width = size.width.coerceAtLeast(1f)
        val height = size.height.coerceAtLeast(1f)
        val sweep = width * 0.6f
        val startX = -sweep + progress.value * (width + sweep * 2f)
        val colors =
            listOf(
                color.copy(alpha = 0.14f),
                color.copy(alpha = 0.38f),
                color.copy(alpha = 0.14f),
            )
        return LinearGradientShader(
            colors = colors,
            from = Offset(startX, 0f),
            to = Offset(startX + sweep, height),
            tileMode = TileMode.Clamp,
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ShimmerShaderBrush) return false
        return color == other.color && progress === other.progress
    }

    override fun hashCode(): Int = 31 * color.hashCode() + progress.hashCode()
}
