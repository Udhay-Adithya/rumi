package io.github.udhayadithya.rumi.core

/** Event emitted while normalizing think-tagged token streams. */
public sealed interface ThinkStreamEvent {
    /** Regular assistant text outside a reasoning block. */
    public data class TextDelta(
        val text: String,
    ) : ThinkStreamEvent

    /** A reasoning block has started. */
    public data object ReasoningStart : ThinkStreamEvent

    /** More reasoning text arrived. */
    public data class ReasoningDelta(
        val text: String,
    ) : ThinkStreamEvent

    /** The current reasoning block has ended. */
    public data object ReasoningEnd : ThinkStreamEvent
}

/**
 * Incrementally separates think-tagged reasoning from answer text.
 *
 * Tags may arrive split across any number of chunks. Text that could be the start of a tag is held until the next
 * chunk, or until [finish] is called, so no partial tag leaks into rendered output.
 */
public class ThinkTagStreamParser {
    private var buffer: String = ""
    private var inReasoning: Boolean = false

    /** Feed the next token or chunk and return every event completed by it. */
    public fun feed(chunk: String): List<ThinkStreamEvent> {
        if (chunk.isEmpty()) return emptyList()
        buffer += chunk
        return drain(final = false)
    }

    /** Flush held text and close an open reasoning block. Safe to call more than once. */
    public fun finish(): List<ThinkStreamEvent> {
        val events = drain(final = true)
        if (inReasoning) {
            inReasoning = false
            return events + ThinkStreamEvent.ReasoningEnd
        }
        return events
    }

    /** Clear all buffered text and state so the parser can be reused. */
    public fun reset() {
        buffer = ""
        inReasoning = false
    }

    private fun drain(final: Boolean): List<ThinkStreamEvent> {
        val events = mutableListOf<ThinkStreamEvent>()
        while (buffer.isNotEmpty()) {
            val progressed =
                if (inReasoning) {
                    consumeReasoning(events, final)
                } else {
                    consumeText(events, final)
                }
            if (!progressed) break
        }
        return events
    }

    private fun consumeText(
        events: MutableList<ThinkStreamEvent>,
        final: Boolean,
    ): Boolean {
        val openIndex = buffer.indexOf(OPEN_TAG)
        val progressed: Boolean
        if (openIndex >= 0) {
            progressed = beginReasoning(openIndex, events)
        } else if (final) {
            events += ThinkStreamEvent.TextDelta(buffer)
            buffer = ""
            progressed = true
        } else {
            progressed = emitSafeText(events)
        }
        return progressed
    }

    private fun beginReasoning(
        openIndex: Int,
        events: MutableList<ThinkStreamEvent>,
    ): Boolean {
        if (openIndex > 0) events += ThinkStreamEvent.TextDelta(buffer.substring(0, openIndex))
        buffer = buffer.substring(openIndex + OPEN_TAG.length)
        inReasoning = true
        events += ThinkStreamEvent.ReasoningStart
        return true
    }

    private fun emitSafeText(events: MutableList<ThinkStreamEvent>): Boolean {
        val emitLength = buffer.length - longestSuffixThatIsPrefix(buffer, OPEN_TAG)
        if (emitLength > 0) {
            events += ThinkStreamEvent.TextDelta(buffer.substring(0, emitLength))
            buffer = buffer.substring(emitLength)
        }
        return false
    }

    private fun consumeReasoning(
        events: MutableList<ThinkStreamEvent>,
        final: Boolean,
    ): Boolean {
        val closeIndex = buffer.indexOf(CLOSE_TAG)
        val progressed: Boolean
        if (closeIndex >= 0) {
            progressed = endReasoning(closeIndex, events)
        } else if (final) {
            if (buffer.isNotEmpty()) events += ThinkStreamEvent.ReasoningDelta(buffer)
            buffer = ""
            inReasoning = false
            events += ThinkStreamEvent.ReasoningEnd
            progressed = true
        } else {
            progressed = emitSafeReasoning(events)
        }
        return progressed
    }

    private fun endReasoning(
        closeIndex: Int,
        events: MutableList<ThinkStreamEvent>,
    ): Boolean {
        if (closeIndex > 0) events += ThinkStreamEvent.ReasoningDelta(buffer.substring(0, closeIndex))
        buffer = buffer.substring(closeIndex + CLOSE_TAG.length)
        inReasoning = false
        events += ThinkStreamEvent.ReasoningEnd
        return true
    }

    private fun emitSafeReasoning(events: MutableList<ThinkStreamEvent>): Boolean {
        val emitLength = buffer.length - longestSuffixThatIsPrefix(buffer, CLOSE_TAG)
        if (emitLength > 0) {
            events += ThinkStreamEvent.ReasoningDelta(buffer.substring(0, emitLength))
            buffer = buffer.substring(emitLength)
        }
        return false
    }

    private fun longestSuffixThatIsPrefix(
        text: String,
        tag: String,
    ): Int {
        val max = minOf(tag.length - 1, text.length)
        for (length in max downTo 1) {
            if (text.endsWith(tag.substring(0, length))) return length
        }
        return 0
    }

    private companion object {
        const val OPEN_TAG = "\u003Cthink>"
        const val CLOSE_TAG = "\u003C/think>"
    }
}
