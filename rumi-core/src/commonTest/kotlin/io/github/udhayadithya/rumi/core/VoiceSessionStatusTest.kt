package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VoiceSessionStatusTest {
    @Test
    fun formatsElapsedTimeWithoutWrappingMinutes() {
        assertEquals("00:00", VoiceSessionStatus(elapsedSeconds = 0).elapsedLabel)
        assertEquals("01:05", VoiceSessionStatus(elapsedSeconds = 65).elapsedLabel)
        assertEquals("125:09", VoiceSessionStatus(elapsedSeconds = 7509).elapsedLabel)
        assertEquals("00:00", VoiceSessionStatus(elapsedSeconds = -10).elapsedLabel)
    }

    @Test
    fun reportsActiveAndInactivePhases() {
        assertTrue(VoiceSessionStatus(phase = VoicePhase.Listening).isActive)
        assertTrue(VoiceSessionStatus(phase = VoicePhase.Muted).isActive)
        assertFalse(VoiceSessionStatus(phase = VoicePhase.Idle).isActive)
        assertFalse(VoiceSessionStatus(phase = VoicePhase.Ended).isActive)
        assertFalse(VoiceSessionStatus(phase = VoicePhase.Error).isActive)
    }

    @Test
    fun providesReadablePhaseLabels() {
        assertEquals("Listening", VoiceSessionStatus(phase = VoicePhase.Listening).phaseLabel)
        assertEquals("Ready", VoiceSessionStatus().phaseLabel)
        assertEquals("Unavailable", VoiceSessionStatus(phase = VoicePhase.Error).phaseLabel)
    }

    @Test
    fun clampsAudioLevelsAndTreatsNaNAsSilence() {
        assertEquals(0f, clampAudioLevel(-0.5f))
        assertEquals(0.42f, clampAudioLevel(0.42f))
        assertEquals(1f, clampAudioLevel(8f))
        assertEquals(0f, clampAudioLevel(Float.NaN))
    }
}
