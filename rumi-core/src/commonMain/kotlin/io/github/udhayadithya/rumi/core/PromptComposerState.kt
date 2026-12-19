package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Draft text and attachments for a prompt composer.
 *
 * [submit] returns an immutable [PromptSubmission] and clears the draft when the text is not blank. UI components
 * stay stateless by reading this holder and passing submitted values to their callbacks.
 */
@Stable
public class PromptComposerState(
    initialText: String = "",
) {
    /** Current draft text. */
    public var text: String by mutableStateOf(initialText)

    private val attachmentItems = mutableStateListOf<PromptAttachment>()

    /** Immutable snapshot of attachments currently staged for the next prompt. */
    public val attachments: List<PromptAttachment>
        get() = attachmentItems.toList()

    /** True when the draft has non-whitespace text. */
    public val canSend: Boolean
        get() = text.isNotBlank()

    /** Replace the draft text. */
    public fun updateText(value: String) {
        text = value
    }

    /** Stage an attachment. Returns false when an attachment with the same id is already present. */
    public fun addAttachment(attachment: PromptAttachment): Boolean {
        if (attachmentItems.any { it.id == attachment.id }) return false
        attachmentItems.add(attachment)
        return true
    }

    /** Remove the attachment with [id]. Returns true when an attachment was removed. */
    public fun removeAttachment(id: String): Boolean {
        val index = attachmentItems.indexOfFirst { it.id == id }
        if (index < 0) return false
        attachmentItems.removeAt(index)
        return true
    }

    /** Remove all attachments. */
    public fun clearAttachments() {
        attachmentItems.clear()
    }

    /** Clear the draft text and all attachments. */
    public fun clear() {
        text = ""
        attachmentItems.clear()
    }

    /**
     * Build a submission from the current draft and clear it.
     *
     * @return null when [canSend] is false.
     */
    public fun submit(): PromptSubmission? {
        if (!canSend) return null
        val submission = PromptSubmission(text = text.trim(), attachments = attachmentItems.toList())
        clear()
        return submission
    }
}

/** Remember a [PromptComposerState] for the lifetime of a composition. */
@Composable
public fun rememberPromptComposerState(initialText: String = ""): PromptComposerState =
    remember(initialText) { PromptComposerState(initialText) }
