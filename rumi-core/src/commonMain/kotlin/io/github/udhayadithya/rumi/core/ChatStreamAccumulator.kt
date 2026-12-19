package io.github.udhayadithya.rumi.core

/**
 * Builds immutable [ChatMessage] snapshots from raw text chunks.
 *
 * The accumulator separates think-tagged reasoning from answer text and merges adjacent deltas of the same kind.
 * Feed each chunk with [accept], then call [complete] or [stop] once the stream ends.
 */
public class ChatStreamAccumulator(
    private val messageId: String,
    private val role: MessageRole = MessageRole.Assistant,
) {
    private val parser = ThinkTagStreamParser()
    private val parts = mutableListOf<MessagePart>()
    private var status: MessageStatus = MessageStatus.Streaming
    private var reasoningCount: Int = 0

    /** Feed a raw text chunk and return the updated snapshot. */
    public fun accept(chunk: String): ChatMessage {
        applyEvents(parser.feed(chunk))
        return snapshot()
    }

    /** Finish the stream successfully, flushing any held text. */
    public fun complete(): ChatMessage {
        applyEvents(parser.finish())
        status = MessageStatus.Complete
        return snapshot()
    }

    /** End the stream early while keeping already received content. */
    public fun stop(): ChatMessage {
        applyEvents(parser.finish())
        status = MessageStatus.Stopped
        return snapshot()
    }

    /** Return the current immutable snapshot without changing accumulator state. */
    public fun snapshot(): ChatMessage =
        ChatMessage(
            id = messageId,
            role = role,
            parts = parts.toList(),
            status = status,
        )

    /** Clear accumulated content so the accumulator can be reused. */
    public fun reset() {
        parser.reset()
        parts.clear()
        status = MessageStatus.Streaming
        reasoningCount = 0
    }

    private fun applyEvents(events: List<ThinkStreamEvent>) {
        events.forEach(::applyEvent)
    }

    private fun applyEvent(event: ThinkStreamEvent) {
        when (event) {
            is ThinkStreamEvent.TextDelta -> appendText(event.text)
            is ThinkStreamEvent.ReasoningDelta -> appendReasoning(event.text)
            ThinkStreamEvent.ReasoningStart -> {
                reasoningCount += 1
                parts +=
                    MessagePart.Reasoning(
                        id = "reasoning-$reasoningCount",
                        text = "",
                        status = ActivityStatus.InProgress,
                    )
            }
            ThinkStreamEvent.ReasoningEnd -> {
                val index = parts.indexOfLast { it is MessagePart.Reasoning }
                if (index >= 0) {
                    val reasoning = parts[index] as MessagePart.Reasoning
                    parts[index] = reasoning.copy(status = ActivityStatus.Completed)
                }
            }
        }
    }

    private fun appendText(delta: String) {
        if (delta.isEmpty()) return
        val last = parts.lastOrNull()
        if (last is MessagePart.Text) {
            parts[parts.lastIndex] = MessagePart.Text(last.text + delta)
        } else {
            parts += MessagePart.Text(delta)
        }
    }

    private fun appendReasoning(delta: String) {
        if (delta.isEmpty()) return
        val index = parts.indexOfLast { it is MessagePart.Reasoning }
        val reasoning = parts.getOrNull(index) as? MessagePart.Reasoning ?: return
        parts[index] = reasoning.copy(text = reasoning.text + delta)
    }
}
