package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.VoicePhase
import io.github.udhayadithya.rumi.core.VoiceSessionStatus
import io.github.udhayadithya.rumi.core.clampAudioLevel

private const val ORB_PULSE_MILLIS = 1200
private const val ORB_PULSE_MIN = 0.82f
private const val ORB_PULSE_MAX = 1f
private const val ORB_STATIC_PULSE = 1f
private const val ORB_GLOW_ALPHA = 0.2f
private const val ORB_RING_ALPHA = 0.5f
private const val ORB_RING_SCALE = 0.86f
private const val ORB_BODY_SCALE = 0.66f
private const val ORB_BODY_ALPHA = 0.9f
private const val ORB_LEVEL_BOOST = 0.1f
private const val ORB_CORE_SCALE = 0.36f
private const val ORB_CORE_ALPHA = 0.65f
private const val ORB_DIMMED_ALPHA = 0.55f
private const val ORB_FULL_ALPHA = 1f
private const val TRANSCRIPT_MAX_LINES = 2

private val CardTonalElevation = 1.dp
private val CardPadding = 16.dp
private val SessionOrbSize = 44.dp
private val OrbSpacing = 12.dp
private val PhaseSpacing = 8.dp
private val SupportingTopPadding = 4.dp
private val ActionsTopPadding = 4.dp
private val ActionsSpacing = 8.dp
private val OrbRingWidth = 2.dp

/**
 * Compact voice session card with an animated status orb, session metadata, and phase-aware actions.
 *
 * The card exposes "Voice session: [phase]" as its content description and the phase label as its state description.
 * The phase text is a polite live region so changes are announced. Idle and ended sessions show "Start session" when
 * [onStart] is provided, active sessions show "Mute" or "Unmute" with [onToggleMute] plus "End" with [onEnd], and the
 * error phase shows "Retry" with [onRetry]. Elapsed time is shown while a session is active or ended, and either the
 * transcript or, on error, the error message is shown underneath.
 *
 * @param status current voice session state.
 * @param modifier applied to the outer card.
 * @param title optional fallback title used when [VoiceSessionStatus.title] is absent.
 * @param onStart invoked from the "Start session" action.
 * @param onToggleMute invoked from the mute or unmute action.
 * @param onEnd invoked from the "End" action.
 * @param onRetry invoked from the "Retry" action.
 */
@Suppress("LongParameterList")
@Composable
public fun VoiceSessionBar(
    status: VoiceSessionStatus = VoiceSessionStatus(),
    modifier: Modifier = Modifier,
    title: String? = null,
    onStart: (() -> Unit)? = null,
    onToggleMute: (() -> Unit)? = null,
    onEnd: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    val phaseLabel = status.phaseLabel
    val displayTitle =
        status.title?.takeIf { it.isNotBlank() } ?: title?.takeIf { it.isNotBlank() } ?: "Voice session"
    val supporting = resolveSupportingText(status)
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val haptics = LocalHapticFeedback.current
    val performHaptic: () -> Unit = {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = "Voice session: $phaseLabel"
                    stateDescription = phaseLabel
                },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = CardTonalElevation,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CardPadding),
        ) {
            VoiceSessionSummary(
                status = status,
                title = displayTitle,
                phaseLabel = phaseLabel,
                supporting = supporting,
            )
            VoiceSessionActions(
                status = status,
                onStart = onStart,
                onToggleMute = onToggleMute,
                onEnd = onEnd,
                onRetry = onRetry,
                performHaptic = performHaptic,
            )
        }
    }
}

private fun resolveSupportingText(status: VoiceSessionStatus): String? =
    if (status.phase == VoicePhase.Error) {
        status.errorMessage?.takeIf { it.isNotBlank() }
    } else {
        status.transcript?.takeIf { it.isNotBlank() }
    }

@Composable
private fun VoiceSessionSummary(
    status: VoiceSessionStatus,
    title: String,
    phaseLabel: String,
    supporting: String?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SessionOrb(status = status)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = OrbSpacing),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            VoicePhaseLine(status = status, phaseLabel = phaseLabel)
            if (supporting != null) {
                val supportingColor =
                    if (status.phase == VoicePhase.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    maxLines = TRANSCRIPT_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = SupportingTopPadding),
                )
            }
        }
    }
}

@Composable
private fun VoicePhaseLine(
    status: VoiceSessionStatus,
    phaseLabel: String,
) {
    val showElapsed = status.isActive || status.phase == VoicePhase.Ended
    val phaseColor =
        when (status.phase) {
            VoicePhase.Error -> MaterialTheme.colorScheme.error
            VoicePhase.Muted -> MaterialTheme.colorScheme.tertiary
            VoicePhase.Idle, VoicePhase.Ended -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.primary
        }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = phaseLabel,
            style = MaterialTheme.typography.labelLarge,
            color = phaseColor,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (showElapsed) {
            Text(
                text = status.elapsedLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = PhaseSpacing),
            )
        }
    }
}

@Composable
private fun SessionOrb(
    status: VoiceSessionStatus,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberSessionPulse(active = status.isActive)
    val scheme = MaterialTheme.colorScheme
    val phase = status.phase
    val isError = phase == VoicePhase.Error
    val mainColor = if (isError) scheme.error else scheme.primary
    val accentColor = if (isError) scheme.error else scheme.tertiary
    val level = clampAudioLevel(if (phase == VoicePhase.Speaking) status.outputLevel else status.inputLevel)
    val dimmed = phase == VoicePhase.Idle || phase == VoicePhase.Ended
    val intensity = if (dimmed) ORB_DIMMED_ALPHA else ORB_FULL_ALPHA
    Canvas(
        modifier =
            modifier
                .size(SessionOrbSize)
                .clearAndSetSemantics {},
    ) {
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
                        ),
                    center = center,
                    radius = bodyRadius,
                ),
            radius = bodyRadius,
            center = center,
        )
        drawCircle(
            color = accentColor.copy(alpha = ORB_CORE_ALPHA * intensity),
            radius = bodyRadius * ORB_CORE_SCALE,
            center = center,
        )
    }
}

@Composable
private fun rememberSessionPulse(active: Boolean): Float {
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    if (!active || !animationsEnabled) return ORB_STATIC_PULSE
    val transition = rememberInfiniteTransition(label = "voice-session-orb")
    val pulse by transition.animateFloat(
        initialValue = ORB_PULSE_MIN,
        targetValue = ORB_PULSE_MAX,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = ORB_PULSE_MILLIS, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "voice-session-orb-pulse",
    )
    return pulse
}

@Suppress("LongParameterList")
@Composable
private fun VoiceSessionActions(
    status: VoiceSessionStatus,
    onStart: (() -> Unit)?,
    onToggleMute: (() -> Unit)?,
    onEnd: (() -> Unit)?,
    onRetry: (() -> Unit)?,
    performHaptic: () -> Unit,
) {
    val phase = status.phase
    val startVisible = (phase == VoicePhase.Idle || phase == VoicePhase.Ended) && onStart != null
    val retryVisible = phase == VoicePhase.Error && onRetry != null
    val activeVisible = status.isActive && (onToggleMute != null || onEnd != null)
    if (!startVisible && !retryVisible && !activeVisible) return
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = ActionsTopPadding),
        horizontalArrangement = Arrangement.spacedBy(ActionsSpacing, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            startVisible -> {
                VoiceStartButton(onStart = onStart, performHaptic = performHaptic)
            }
            retryVisible -> {
                VoiceRetryButton(onRetry = onRetry, performHaptic = performHaptic)
            }
            else -> {
                if (onToggleMute != null) {
                    VoiceMuteButton(
                        muted = phase == VoicePhase.Muted,
                        onToggleMute = onToggleMute,
                        performHaptic = performHaptic,
                    )
                }
                if (onEnd != null) {
                    VoiceEndButton(onEnd = onEnd, performHaptic = performHaptic)
                }
            }
        }
    }
}

@Composable
private fun VoiceStartButton(
    onStart: () -> Unit,
    performHaptic: () -> Unit,
) {
    Button(
        onClick = {
            performHaptic()
            onStart()
        },
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = "Start session"
            },
    ) {
        Text(text = "Start session")
    }
}

@Composable
private fun VoiceRetryButton(
    onRetry: () -> Unit,
    performHaptic: () -> Unit,
) {
    Button(
        onClick = {
            performHaptic()
            onRetry()
        },
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = "Retry"
            },
    ) {
        Text(text = "Retry")
    }
}

@Composable
private fun VoiceMuteButton(
    muted: Boolean,
    onToggleMute: () -> Unit,
    performHaptic: () -> Unit,
) {
    val label = if (muted) "Unmute" else "Mute"
    TextButton(
        onClick = {
            performHaptic()
            onToggleMute()
        },
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = label
            },
    ) {
        Text(text = label)
    }
}

@Composable
private fun VoiceEndButton(
    onEnd: () -> Unit,
    performHaptic: () -> Unit,
) {
    TextButton(
        onClick = {
            performHaptic()
            onEnd()
        },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier =
            Modifier.semantics {
                role = Role.Button
                contentDescription = "End session"
            },
    ) {
        Text(text = "End")
    }
}
