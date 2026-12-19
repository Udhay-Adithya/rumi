package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TypewriterStateTest {
    @Test
    fun revealsAtConfiguredCharacterRate() {
        val state = TypewriterState(charsPerSecond = 100f)
        state.append("hello world")

        assertTrue(state.visibleText.isEmpty())
        assertTrue(state.isRevealing)
        assertTrue(state.advance(50))
        assertEquals("hello", state.visibleText)
        assertFalse(state.advance(0))
        assertTrue(state.advance(60))
        assertEquals("hello world", state.visibleText)
        assertFalse(state.isRevealing)
        assertFalse(state.advance(100))
    }

    @Test
    fun accumulatesFractionalCharactersAcrossSmallTicks() {
        val state = TypewriterState(charsPerSecond = 10f)
        state.append("abcdef")

        assertFalse(state.advance(50))
        assertTrue(state.advance(50))
        assertEquals("a", state.visibleText)
        assertFalse(state.advance(50))
        assertTrue(state.advance(150))
        assertEquals("abc", state.visibleText)
    }

    @Test
    fun revealAllSkipsRemainingAnimation() {
        val state = TypewriterState(charsPerSecond = 10f)
        state.append("abcdef")
        state.revealAll()

        assertEquals("abcdef", state.visibleText)
        assertFalse(state.isRevealing)
    }

    @Test
    fun appendedTextAfterCompletionStartsRevealingAgain() {
        val state = TypewriterState(charsPerSecond = 100f)
        state.append("ab")
        state.revealAll()
        state.append("cd")

        assertTrue(state.isRevealing)
        assertEquals("ab", state.visibleText)
        assertTrue(state.advance(20))
        assertEquals("abcd", state.visibleText)
    }

    @Test
    fun resetClearsTargetAndProgress() {
        val state = TypewriterState(charsPerSecond = 100f)
        state.append("abcdef")
        state.advance(20)
        state.reset()

        assertEquals("", state.targetText)
        assertEquals("", state.visibleText)
        assertFalse(state.isRevealing)
    }

    @Test
    fun rejectsNonPositiveRevealRate() {
        assertFailsWith<IllegalArgumentException> { TypewriterState(charsPerSecond = 0f) }
        assertFailsWith<IllegalArgumentException> { TypewriterState(charsPerSecond = -1f) }
    }
}
