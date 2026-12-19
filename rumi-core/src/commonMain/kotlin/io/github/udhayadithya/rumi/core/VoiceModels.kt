package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Immutable

/** Lifecycle phase of a voice or audio conversation. */
public enum class VoicePhase { Idle, Connecting, Listening, Thinking, Speaking, Muted, Ended, Error }

/** State shown by voice session controls. */
@Immutable
public data class VoiceSessionStatus(
    val phase: VoicePhase = VoicePhase.Idle,
    val elapsedSeconds: Int = 0,
    val inputLevel: Float = 0f,
    val outputLevel: Float = 0f,
    val title: String? = null,
    val transcript: String? = null,
    val errorMessage: String? = null,
) {
    /** True while the session is live and has not ended or failed. */
    val isActive: Boolean
        get() =
            phase == VoicePhase.Connecting ||
                phase == VoicePhase.Listening ||
                phase == VoicePhase.Thinking ||
                phase == VoicePhase.Speaking ||
                phase == VoicePhase.Muted

    /** Elapsed time formatted as mm:ss, with minutes not wrapped at 60. */
    val elapsedLabel: String
        get() {
            val safeSeconds = elapsedSeconds.coerceAtLeast(0)
            val minutes = safeSeconds / 60
            val seconds = safeSeconds % 60
            return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        }

    /** Short human label for the current phase. */
    val phaseLabel: String
        get() =
            when (phase) {
                VoicePhase.Idle -> "Ready"
                VoicePhase.Connecting -> "Connecting"
                VoicePhase.Listening -> "Listening"
                VoicePhase.Thinking -> "Thinking"
                VoicePhase.Speaking -> "Speaking"
                VoicePhase.Muted -> "Muted"
                VoicePhase.Ended -> "Ended"
                VoicePhase.Error -> "Unavailable"
            }
}

/** Clamp an audio level to 0..1 and treat NaN as silence. */
public fun clampAudioLevel(value: Float): Float = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)
