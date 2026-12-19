package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Immutable

/** Who produced a message in a conversation. */
public enum class MessageRole { User, Assistant, System, Tool }

/** Lifecycle of a message as it moves from a backend into the UI. */
public enum class MessageStatus { Complete, Streaming, Error, Stopped }

/** Shared lifecycle for reasoning traces, tool calls, plan steps, and queued tasks. */
public enum class ActivityStatus { Pending, InProgress, WaitingForInput, Completed, Failed, Cancelled, Skipped }

/** Risk shown on a human approval request. */
public enum class ApprovalRisk { Low, Medium, High }

/** Choices available on a human approval request. */
public enum class ApprovalDecision { Approve, ApproveAlways, Deny }

/** Broad category used to pick an icon or preview for an artifact. */
public enum class ArtifactKind { Document, Code, Image, Data, Other }

/** Broad category used to pick an icon for an attachment in the composer. */
public enum class AttachmentKind { File, Image, Audio, Document, Data, Other }

/**
 * Provider-agnostic message model.
 *
 * Backends map their own response shapes into [MessagePart] values before handing them to Rumi components.
 */
@Immutable
public data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val parts: List<MessagePart> = emptyList(),
    val status: MessageStatus = MessageStatus.Complete,
    val timestampMillis: Long? = null,
    val authorName: String? = null,
) {
    /** Concatenated text parts, useful for copy actions and simple previews. */
    val textContent: String
        get() = parts.filterIsInstance<MessagePart.Text>().joinToString("\n") { it.text }
}

/** A rich piece of message content rendered inside a conversation thread. */
public sealed interface MessagePart {
    /** Plain or Markdown-capable text. Rumi leaves rendering to a content slot. */
    @Immutable
    public data class Text(
        val text: String,
    ) : MessagePart

    /** A reasoning or chain-of-thought trace. */
    @Immutable
    public data class Reasoning(
        val id: String,
        val text: String,
        val status: ActivityStatus = ActivityStatus.Completed,
        val durationMillis: Long? = null,
    ) : MessagePart

    /** A tool invocation, including input and optional output or error. */
    @Immutable
    public data class ToolCall(
        val id: String,
        val name: String,
        val input: String = "",
        val output: String? = null,
        val error: String? = null,
        val status: ActivityStatus = ActivityStatus.Pending,
        val durationMillis: Long? = null,
    ) : MessagePart

    /** A cited source attached to a message. */
    @Immutable
    public data class Source(
        val source: io.github.udhayadithya.rumi.core.Source,
        val citationIndex: Int? = null,
    ) : MessagePart

    /** A multi-step plan owned by an agent. */
    @Immutable
    public data class Plan(
        val id: String,
        val title: String? = null,
        val steps: List<PlanStep> = emptyList(),
    ) : MessagePart

    /** A request that must be approved or denied before work continues. */
    @Immutable
    public data class Approval(
        val request: ApprovalRequest,
    ) : MessagePart

    /** A question the agent needs answered before it can continue. */
    @Immutable
    public data class Clarification(
        val request: ClarificationRequest,
    ) : MessagePart

    /** A generated file, snippet, or other deliverable. */
    @Immutable
    public data class Artifact(
        val artifact: io.github.udhayadithya.rumi.core.Artifact,
    ) : MessagePart
}

/** A source backing an answer or a citation. */
@Immutable
public data class Source(
    val id: String,
    val title: String,
    val url: String,
    val domain: String? = null,
    val snippet: String? = null,
    val index: Int? = null,
)

/** Host part extracted from [Source.url] when no explicit domain is supplied. */
public fun Source.resolvedDomain(): String {
    val explicit = domain?.trim().orEmpty()
    if (explicit.isNotEmpty()) return explicit
    return url
        .substringAfter("://", url)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
}

/** A numbered inline reference to a source. */
@Immutable
public data class Citation(
    val index: Int,
    val sourceId: String? = null,
    val title: String? = null,
)

/** One step in an agent plan. */
@Immutable
public data class PlanStep(
    val id: String,
    val title: String,
    val description: String? = null,
    val status: ActivityStatus = ActivityStatus.Pending,
)

/** One item in an agent task queue. */
@Immutable
public data class TaskItem(
    val id: String,
    val title: String,
    val description: String? = null,
    val status: ActivityStatus = ActivityStatus.Pending,
    val progress: Float? = null,
    val meta: String? = null,
)

/** A pending or resolved action approval. A non-null [decision] marks the request resolved. */
@Immutable
public data class ApprovalRequest(
    val id: String,
    val title: String,
    val summary: String? = null,
    val details: String? = null,
    val risk: ApprovalRisk = ApprovalRisk.Medium,
    val approveLabel: String = "Approve",
    val rejectLabel: String = "Deny",
    val allowAlways: Boolean = false,
    val toolName: String? = null,
    val decision: ApprovalDecision? = null,
) {
    val isResolved: Boolean get() = decision != null
}

/** A selectable answer in a clarification request. */
@Immutable
public data class ClarificationOption(
    val id: String,
    val label: String,
    val description: String? = null,
)

/** A question from an agent with optional choices and free-text input. */
@Immutable
public data class ClarificationRequest(
    val id: String,
    val question: String,
    val context: String? = null,
    val options: List<ClarificationOption> = emptyList(),
    val allowMultiple: Boolean = false,
    val allowFreeText: Boolean = true,
    val answer: ClarificationAnswer? = null,
)

/** The user's response to a clarification request. */
@Immutable
public data class ClarificationAnswer(
    val selectedOptionIds: Set<String> = emptySet(),
    val text: String? = null,
)

/** A generated artifact referenced by a message. */
@Immutable
public data class Artifact(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val kind: ArtifactKind = ArtifactKind.Document,
    val description: String? = null,
    val content: String? = null,
    val language: String? = null,
    val mediaType: String? = null,
)

/** A saved point in a thread that can be restored or forked. */
@Immutable
public data class Checkpoint(
    val id: String,
    val label: String,
    val messageId: String,
    val messageIndex: Int,
    val timestampLabel: String? = null,
)

/** One alternative path through a conversation. */
@Immutable
public data class ConversationBranch(
    val id: String,
    val label: String? = null,
    val checkpointId: String? = null,
)
