package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RumiConfigTest {
    @Test
    fun defaultsEnableAnimationsAndHaptics() {
        val config = RumiConfig()

        assertTrue(config.animationsEnabled)
        assertTrue(config.hapticsEnabled)
    }

    @Test
    fun copyOverridesOnlyTheRequestedOption() {
        val config = RumiConfig().copy(animationsEnabled = false)

        assertFalse(config.animationsEnabled)
        assertTrue(config.hapticsEnabled)
        assertEquals(RumiConfig(animationsEnabled = false, hapticsEnabled = true), config)
    }
}
