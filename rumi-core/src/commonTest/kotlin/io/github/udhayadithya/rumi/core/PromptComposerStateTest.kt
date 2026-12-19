package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PromptComposerStateTest {
    @Test
    fun blankDraftCannotBeSubmitted() {
        val state = PromptComposerState("   ")

        assertFalse(state.canSend)
        assertNull(state.submit())
        assertEquals("   ", state.text)
    }

    @Test
    fun submitTrimsTextIncludesAttachmentsAndClearsDraft() {
        val state = PromptComposerState("  Summarize this  ")
        val file = PromptAttachment(id = "f1", name = "notes.md")
        assertTrue(state.addAttachment(file))

        val submission = assertNotNull(state.submit())

        assertEquals("Summarize this", submission.text)
        assertEquals(listOf(file), submission.attachments)
        assertEquals("", state.text)
        assertTrue(state.attachments.isEmpty())
    }

    @Test
    fun duplicateAttachmentsAreRejectedAndRemovalByIdWorks() {
        val state = PromptComposerState()
        val first = PromptAttachment(id = "f1", name = "a.txt")
        val second = PromptAttachment(id = "f2", name = "b.txt")

        assertTrue(state.addAttachment(first))
        assertFalse(state.addAttachment(first.copy(name = "duplicate.txt")))
        assertTrue(state.addAttachment(second))
        assertTrue(state.removeAttachment("f1"))
        assertFalse(state.removeAttachment("missing"))

        assertEquals(listOf(second), state.attachments)
    }

    @Test
    fun updateTextEnablesSend() {
        val state = PromptComposerState()
        assertFalse(state.canSend)

        state.updateText("hello")

        assertTrue(state.canSend)
        assertEquals("hello", state.text)
    }
}
