package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.VoicePhase
import io.github.udhayadithya.rumi.core.VoiceSessionStatus
import io.github.udhayadithya.rumi.core.clampAudioLevel

private const val PULSE_DURATION_MILLIS = 1400
private const val PULSE_MIN = 0.86f
private const val PULSE_MAX = 1f
private const val STATIC_PULSE = 0.92f
private const val ORB_GLOW_ALPHA = 0.2f
private const val ORB_RING_ALPHA = 0.55f
private const val ORB_RING_SCALE = 0.82f
private const val ORB_BODY_SCALE = 0.64f
private const val ORB_BODY_ALPHA = 0.92f
private const val ORB_BODY_EDGE_ALPHA = 0.45f
private const val ORB_LEVEL_BOOST = 0.08f
private const val ORB_CORE_SCALE = 0.34f
private const val ORB_CORE_LEVEL_BOOST = 0.16f
private const val ORB_CORE_ALPHA = 0.65f
private const val ORB_DIMMED_ALPHA = 0.55f
private const val ORB_FULL_ALPHA = 1f

private val DefaultOrbSize = 112.dp
private val MinOrbSize = 48.dp
private val OrbRingWidth = 2.dp

/**
 * Circular voice assistant orb drawn on a canvas with radial gradients and pulsing rings.
 *
 * Ring motion follows the phase and input or output level and runs only while animations are enabled in
 * [LocalRumiConfig] for active phases. Idle, ended, and error phases, as well as sessions with animations disabled,
 * render a stable orb. The canvas itself is decorative; the surrounding element carries the description and phase
 * state. When [onClick] is supplied the orb becomes a button with a minimum 48 dp touch target and haptic feedback.
 *
 * @param phase voice phase used for colors, motion, and the default description.
 * @param modifier applied to the outer orb element.
 * @param inputLevel microphone level in the range 0 to 1, used for non-speaking phases.
 * @param outputLevel playback level in the range 0 to 1, used while speaking.
 * @param size visual diameter, clamped to at least 48 dp.
 * @param contentDescription optional description overriding "Voice assistant, [phase label]".
 * @param onClick optional click handler that makes the orb interactive.
 */
@Suppress("LongParameterList")
@Composable
public fun VoiceOrb(
    phase: VoicePhase = VoicePhase.Listening,
    modifier: Modifier = Modifier,
    inputLevel: Float = 0f,
    outputLevel: Float = 0f,
    size: Dp = DefaultOrbSize,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
) {
    val phaseLabel = VoiceSessionStatus(phase = phase).phaseLabel
    val resolvedDescription = contentDescription?.takeIf { it.isNotBlank() } ?: "Voice assistant, $phaseLabel"
    val resolvedSize = size.coerceAtLeast(MinOrbSize)
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val haptics = LocalHapticFeedback.current
    val interaction =
        if (onClick == null) {
            Modifier
        } else {
            Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onClick()
                }
        }
    val pulse = rememberOrbPulse(phase = phase)
    val level = clampAudioLevel(if (phase == VoicePhase.Speaking) outputLevel else inputLevel)
    Box(
        modifier =
            modifier
                .size(resolvedSize)
                .then(interaction)
                .semantics {
                    this.contentDescription = resolvedDescription
                    stateDescription = phaseLabel
                },
        contentAlignment = Alignment.Center,
    ) {
        OrbCanvas(
            phase = phase,
            level = level,
            pulse = pulse,
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun rememberOrbPulse(phase: VoicePhase): Float {
    val animatedPhase =
        when (phase) {
            VoicePhase.Idle, VoicePhase.Ended, VoicePhase.Error -> false
            else -> true
        }
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    if (!animatedPhase || !animationsEnabled) return STATIC_PULSE
    val transition = rememberInfiniteTransition(label = "voice-orb")
    val pulse by transition.animateFloat(
        initialValue = PULSE_MIN,
        targetValue = PULSE_MAX,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = PULSE_DURATION_MILLIS, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "voice-orb-pulse",
    )
    return pulse
}

@Composable
private fun OrbCanvas(
    phase: VoicePhase,
    level: Float,
    pulse: Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isError = phase == VoicePhase.Error
    val mainColor = if (isError) scheme.error else scheme.primary
    val accentColor = if (isError) scheme.error else scheme.tertiary
    val dimmed = phase == VoicePhase.Idle || phase == VoicePhase.Ended
    val intensity = if (dimmed) ORB_DIMMED_ALPHA else ORB_FULL_ALPHA
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        drawCircle(
            color = mainColor.copy(alpha = ORB_GLOW_ALPHA * intensity),
            radius = radius * pulse,
            center = center,
        )
        drawCircle(
            color = mainColor.copy(alpha = ORB_RING_ALPHA * intensity),
            radius = radius * ORB_RING_SCALE * pulse,
            center = center,
            style = Stroke(width = OrbRingWidth.toPx()),
        )
        val bodyRadius = radius * (ORB_BODY_SCALE + ORB_LEVEL_BOOST * level) * pulse
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            accentColor.copy(alpha = ORB_BODY_ALPHA * intensity),
                            mainColor.copy(alpha = ORB_BODY_ALPHA * intensity),
                            mainColor.copy(alpha = ORB_BODY_EDGE_ALPHA * intensity),
                        ),
                    center = center,
                    radius = bodyRadius,
                ),
            radius = bodyRadius,
            center = center,
        )
        drawCircle(
            color = accentColor.copy(alpha = ORB_CORE_ALPHA * intensity),
            radius = bodyRadius * (ORB_CORE_SCALE + ORB_CORE_LEVEL_BOOST * level),
            center = center,
        )
    }
}
