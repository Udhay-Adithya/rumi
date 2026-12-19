package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Immutable

/** Capabilities a model can advertise in a picker. */
public enum class ModelCapability { Reasoning, Tools, Vision, Audio, Streaming }

/** A selectable model in a prompt composer. */
@Immutable
public data class ModelOption(
    val id: String,
    val name: String,
    val provider: String,
    val description: String? = null,
    val contextWindowTokens: Int? = null,
    val capabilities: Set<ModelCapability> = emptySet(),
    val badge: String? = null,
)

/** A file or media item attached to an outgoing prompt. */
@Immutable
public data class PromptAttachment(
    val id: String,
    val name: String,
    val mediaType: String? = null,
    val sizeLabel: String? = null,
    val kind: AttachmentKind = AttachmentKind.File,
)

/** The payload emitted when a composer submits a prompt. */
@Immutable
public data class PromptSubmission(
    val text: String,
    val attachments: List<PromptAttachment> = emptyList(),
)

/** A suggested prompt shown before or after a conversation turn. */
@Immutable
public data class PromptSuggestion(
    val id: String,
    val label: String,
    val prompt: String = label,
    val description: String? = null,
)
