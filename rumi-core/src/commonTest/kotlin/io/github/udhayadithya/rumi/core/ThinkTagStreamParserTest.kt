package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThinkTagStreamParserTest {
    @Test
    fun passesPlainTextThroughUnchanged() {
        val parser = ThinkTagStreamParser()
        val events = parser.feed("hello ") + parser.feed("world") + parser.finish()

        assertEquals(listOf(ThinkStreamEvent.TextDelta("hello "), ThinkStreamEvent.TextDelta("world")), events)
    }

    @Test
    fun extractsReasoningBetweenTags() {
        val parser = ThinkTagStreamParser()
        val events = parser.feed("Before ${OPEN_THINK}plan and check$CLOSE_THINK After") + parser.finish()

        assertEquals(
            listOf(
                ThinkStreamEvent.TextDelta("Before "),
                ThinkStreamEvent.ReasoningStart,
                ThinkStreamEvent.ReasoningDelta("plan and check"),
                ThinkStreamEvent.ReasoningEnd,
                ThinkStreamEvent.TextDelta(" After"),
            ),
            events,
        )
    }

    @Test
    fun holdsPartialOpeningTagUntilTheNextChunk() {
        val parser = ThinkTagStreamParser()

        assertEquals(listOf(ThinkStreamEvent.TextDelta("hello ")), parser.feed("hello <thi"))
        val events = parser.feed("nk>secret plan")

        assertEquals(
            listOf(
                ThinkStreamEvent.ReasoningStart,
                ThinkStreamEvent.ReasoningDelta("secret plan"),
            ),
            events,
        )
    }

    @Test
    fun emitsTextWhenAPartialOpeningTagTurnsOutNotToBeATag() {
        val parser = ThinkTagStreamParser()

        assertEquals(listOf(ThinkStreamEvent.TextDelta("1 < 2 and ")), parser.feed("1 < 2 and <thi"))
        val events = parser.feed("s is text")

        assertEquals(listOf(ThinkStreamEvent.TextDelta("<this is text")), events)
    }

    @Test
    fun handlesEveryTagSplitAtEveryPossibleBoundary() {
        val input = "A ${OPEN_THINK} first step ${CLOSE_THINK} middle ${OPEN_THINK} second step $CLOSE_THINK B"
        val expectedText = "A  middle  B"
        val expectedReasoning = " first step  second step "
        for (split in 1 until input.length) {
            val parser = ThinkTagStreamParser()
            val events = parser.feed(input.substring(0, split)) + parser.feed(input.substring(split)) + parser.finish()
            val (text, reasoning) = summarize(events)

            assertEquals(expectedText, text, "text for split at $split")
            assertEquals(expectedReasoning, reasoning, "reasoning for split at $split")
        }
    }

    @Test
    fun handlesSingleCharacterChunksAndMultipleReasoningBlocks() {
        val input = "one two ${OPEN_THINK} alpha ${CLOSE_THINK} beta three ${OPEN_THINK} gamma $CLOSE_THINK four"
        val parser = ThinkTagStreamParser()
        val events = input.flatMap { char -> parser.feed(char.toString()) } + parser.finish()
        val (text, reasoning) = summarize(events)

        assertEquals("one two  beta three  four", text)
        assertEquals(" alpha  gamma ", reasoning)
        assertEquals(2, events.count { it == ThinkStreamEvent.ReasoningStart })
        assertEquals(2, events.count { it == ThinkStreamEvent.ReasoningEnd })
    }

    @Test
    fun closesUnfinishedReasoningBlockOnFinish() {
        val parser = ThinkTagStreamParser()
        val events = parser.feed("${OPEN_THINK}still thinking") + parser.finish()

        assertEquals(
            listOf(
                ThinkStreamEvent.ReasoningStart,
                ThinkStreamEvent.ReasoningDelta("still thinking"),
                ThinkStreamEvent.ReasoningEnd,
            ),
            events,
        )
        assertTrue(parser.finish().isEmpty())
    }

    @Test
    fun releasesPartialTagAsTextOnFinish() {
        val parser = ThinkTagStreamParser()

        assertEquals(listOf(ThinkStreamEvent.TextDelta("leftover ")), parser.feed("leftover <thi"))
        assertEquals(listOf(ThinkStreamEvent.TextDelta("<thi")), parser.finish())
    }

    @Test
    fun closingPartialTagFlushesAsReasoningTextOnFinish() {
        val parser = ThinkTagStreamParser()

        assertEquals(
            listOf(
                ThinkStreamEvent.TextDelta(" "),
                ThinkStreamEvent.ReasoningStart,
                ThinkStreamEvent.ReasoningDelta("value "),
            ),
            parser.feed(" ${OPEN_THINK}value </th"),
        )
        assertEquals(
            listOf(ThinkStreamEvent.ReasoningDelta("</th"), ThinkStreamEvent.ReasoningEnd),
            parser.finish(),
        )
    }

    @Test
    fun resetClearsBufferedTagText() {
        val parser = ThinkTagStreamParser()
        parser.feed("hello <thi")
        parser.reset()

        assertEquals(listOf(ThinkStreamEvent.TextDelta("fresh")), parser.feed("fresh") + parser.finish())
    }

    private fun summarize(events: List<ThinkStreamEvent>): Pair<String, String> {
        val text = StringBuilder()
        val reasoning = StringBuilder()
        events.forEach { event ->
            when (event) {
                is ThinkStreamEvent.TextDelta -> text.append(event.text)
                is ThinkStreamEvent.ReasoningDelta -> reasoning.append(event.text)
                ThinkStreamEvent.ReasoningStart, ThinkStreamEvent.ReasoningEnd -> Unit
            }
        }
        return text.toString() to reasoning.toString()
    }
}
