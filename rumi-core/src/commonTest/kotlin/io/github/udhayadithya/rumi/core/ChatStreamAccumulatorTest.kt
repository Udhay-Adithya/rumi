package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ChatStreamAccumulatorTest {
    @Test
    fun mergesTextChunksIntoOnePart() {
        val accumulator = ChatStreamAccumulator("m1")
        val first = accumulator.accept("Hello")
        val streaming = accumulator.accept(" there")
        val final = accumulator.complete()

        assertEquals("Hello", first.textContent)
        assertEquals(MessageStatus.Streaming, streaming.status)
        assertEquals("Hello there", streaming.textContent)
        assertEquals(1, streaming.parts.size)
        assertEquals(MessageStatus.Complete, final.status)
        assertEquals("Hello there", final.textContent)
    }

    @Test
    fun separatesReasoningAndMarksItInProgressUntilItCloses() {
        val accumulator = ChatStreamAccumulator("m1")
        val first = accumulator.accept("A ${OPEN_THINK}plan")
        val second = accumulator.accept(" more$CLOSE_THINK B")

        val openReasoning = assertIs<MessagePart.Reasoning>(first.parts[1])
        assertEquals(ActivityStatus.InProgress, openReasoning.status)
        assertEquals("plan", openReasoning.text)

        val closedReasoning = assertIs<MessagePart.Reasoning>(second.parts[1])
        assertEquals(ActivityStatus.Completed, closedReasoning.status)
        assertEquals("plan more", closedReasoning.text)
        assertEquals(" B", assertIs<MessagePart.Text>(second.parts[2]).text)
    }

    @Test
    fun stopKeepsPartialContentAndMarksMessageStopped() {
        val accumulator = ChatStreamAccumulator("m1")
        accumulator.accept("partial ${OPEN_THINK}unfinished")

        val stopped = accumulator.stop()

        assertEquals(MessageStatus.Stopped, stopped.status)
        assertEquals(2, stopped.parts.size)
        val reasoning = assertIs<MessagePart.Reasoning>(stopped.parts[1])
        assertEquals(ActivityStatus.Completed, reasoning.status)
        assertEquals("unfinished", reasoning.text)
    }

    @Test
    fun snapshotsAreImmutableAndResetClearsState() {
        val accumulator = ChatStreamAccumulator("m1", MessageRole.Assistant)
        val first = accumulator.accept("hello")
        accumulator.accept(" world")
        assertEquals("hello", first.textContent)

        accumulator.reset()
        val fresh = accumulator.accept("new")

        assertEquals(MessageStatus.Streaming, fresh.status)
        assertEquals("new", fresh.textContent)
        assertTrue(fresh.parts.all { it is MessagePart.Text })
    }
}
