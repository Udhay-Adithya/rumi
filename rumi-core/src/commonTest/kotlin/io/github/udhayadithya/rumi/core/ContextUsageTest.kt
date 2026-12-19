package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ContextUsageTest {
    @Test
    fun computesRatioPercentAndRemainingTokens() {
        val usage = ContextUsage(usedTokens = 32_000, capacityTokens = 128_000)

        assertEquals(0.25f, usage.ratio)
        assertEquals(25, usage.percent)
        assertEquals(96_000, usage.remainingTokens)
        assertEquals(ContextLevel.Normal, usage.level)
    }

    @Test
    fun clampsOverflowToFullWindow() {
        val usage = ContextUsage(usedTokens = 150, capacityTokens = 100)

        assertEquals(1f, usage.ratio)
        assertEquals(100, usage.percent)
        assertEquals(0, usage.remainingTokens)
        assertEquals(ContextLevel.Critical, usage.level)
    }

    @Test
    fun levelThresholdsMatchDocumentedValues() {
        assertEquals(ContextLevel.Normal, ContextUsage(74, 100).level)
        assertEquals(ContextLevel.Warning, ContextUsage(75, 100).level)
        assertEquals(ContextLevel.Warning, ContextUsage(89, 100).level)
        assertEquals(ContextLevel.Critical, ContextUsage(90, 100).level)
    }

    @Test
    fun rejectsInvalidInputs() {
        assertFailsWith<IllegalArgumentException> { ContextUsage(-1, 100) }
        assertFailsWith<IllegalArgumentException> { ContextUsage(10, 0) }
    }
}
