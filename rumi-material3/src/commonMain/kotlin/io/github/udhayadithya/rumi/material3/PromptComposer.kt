package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.AttachmentKind
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.PromptAttachment
import io.github.udhayadithya.rumi.core.PromptComposerState
import io.github.udhayadithya.rumi.core.PromptSubmission
import io.github.udhayadithya.rumi.core.rememberPromptComposerState

private val ComposerCornerRadius = 24.dp
private val ComposerBorderWidth = 1.dp
private val ComposerTonalElevation = 2.dp
private val ComposerHorizontalPadding = 12.dp
private val ComposerTopPadding = 12.dp
private val ComposerBottomPadding = 8.dp
private val ComposerContentPadding =
    PaddingValues(
        start = ComposerHorizontalPadding,
        end = ComposerHorizontalPadding,
        top = ComposerTopPadding,
        bottom = ComposerBottomPadding,
    )
private val ComposerSectionSpacing = 8.dp
private val TouchTargetSize = 48.dp
private val ActionSpacing = 4.dp
private val AttachHorizontalPadding = 12.dp
private val AttachmentSpacing = 8.dp
private val ChipMaxWidth = 200.dp
private val ChipStartPadding = 12.dp
private val ChipEndPadding = 12.dp
private val ChipEndPaddingWithRemove = 4.dp
private val ChipVerticalPadding = 4.dp
private val ChipSpacing = 8.dp
private val ChipTextSpacing = 2.dp
private val RemoveHorizontalPadding = 8.dp

private const val SECONDARY_TEXT_ALPHA = 0.8f

/**
 * Message composer with staged attachments, optional leading and trailing slots, and send or stop actions.
 *
 * The draft and attachments live in [state]. Submitting through the send button or the keyboard send action clears
 * [state] and forwards the resulting [PromptSubmission] to [onSend]. While [isStreaming] is true and [onStop] is
 * provided, the primary action becomes a stop button and editing is disabled.
 */
@Suppress("LongParameterList")
@Composable
public fun PromptComposer(
    state: PromptComposerState = rememberPromptComposerState(),
    modifier: Modifier = Modifier,
    placeholder: String = "Message Rumi...",
    isStreaming: Boolean = false,
    enabled: Boolean = true,
    maxLines: Int = 6,
    onSend: (PromptSubmission) -> Unit = {},
    onStop: (() -> Unit)? = null,
    onAttachClick: (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val editEnabled = enabled && !isStreaming
    val submitDraft = rememberDraftSubmitter(state = state, enabled = editEnabled, onSend = onSend)
    val stopStreaming = rememberStopAction(isStreaming = isStreaming, enabled = enabled, onStop = onStop)
    val removeAttachment: ((String) -> Unit)? =
        if (editEnabled) {
            { attachmentId -> state.removeAttachment(attachmentId) }
        } else {
            null
        }
    ComposerContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ComposerContentPadding),
            verticalArrangement = Arrangement.spacedBy(ComposerSectionSpacing),
        ) {
            if (state.attachments.isNotEmpty()) {
                ComposerAttachmentRow(attachments = state.attachments, onRemove = removeAttachment)
            }
            ComposerTextField(
                value = state.text,
                onValueChange = state::updateText,
                placeholder = placeholder,
                maxLines = maxLines,
                enabled = editEnabled,
                onSubmit = submitDraft,
            )
            ComposerActionRow(
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                onAttachClick = onAttachClick,
                enabled = enabled,
                isStreaming = isStreaming,
                onStopClick = stopStreaming,
                onSendClick = submitDraft,
                sendEnabled = editEnabled && state.canSend,
            )
        }
    }
}

@Composable
private fun ComposerContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ComposerCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = ComposerTonalElevation,
        border = BorderStroke(ComposerBorderWidth, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

@Composable
private fun rememberDraftSubmitter(
    state: PromptComposerState,
    enabled: Boolean,
    onSend: (PromptSubmission) -> Unit,
): () -> Unit {
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val hapticFeedback = LocalHapticFeedback.current
    return {
        val submission = if (enabled) state.submit() else null
        if (submission != null) {
            if (hapticsEnabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onSend(submission)
        }
    }
}

@Composable
private fun rememberStopAction(
    isStreaming: Boolean,
    enabled: Boolean,
    onStop: (() -> Unit)?,
): (() -> Unit)? {
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val hapticFeedback = LocalHapticFeedback.current
    return if (isStreaming && onStop != null) {
        {
            if (enabled && hapticsEnabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onStop()
        }
    } else {
        null
    }
}

@Suppress("LongParameterList")
@Composable
private fun ComposerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLines: Int,
    enabled: Boolean,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Message input" },
        enabled = enabled,
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        textStyle = MaterialTheme.typography.bodyLarge,
        maxLines = maxLines.coerceAtLeast(1),
        keyboardOptions = KeyboardOptions(imeAction = if (enabled) ImeAction.Send else ImeAction.Default),
        keyboardActions = KeyboardActions(onSend = { if (enabled) onSubmit() }),
        shape = MaterialTheme.shapes.large,
    )
}

@Composable
private fun ComposerAttachmentRow(
    attachments: List<PromptAttachment>,
    onRemove: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AttachmentSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        attachments.forEach { attachment ->
            key(attachment.id) {
                StagedAttachmentChip(
                    attachment = attachment,
                    onRemove = onRemove?.let { remove -> { remove(attachment.id) } },
                )
            }
        }
    }
}

@Composable
private fun StagedAttachmentChip(
    attachment: PromptAttachment,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.heightIn(min = TouchTargetSize),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.secondaryContainer,
        contentColor = colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier =
                Modifier.padding(
                    start = ChipStartPadding,
                    end = if (onRemove != null) ChipEndPaddingWithRemove else ChipEndPadding,
                    top = ChipVerticalPadding,
                    bottom = ChipVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        ) {
            StagedAttachmentSummary(attachment = attachment)
            if (onRemove != null) {
                TextButton(
                    onClick = onRemove,
                    modifier =
                        Modifier
                            .heightIn(min = TouchTargetSize)
                            .widthIn(min = TouchTargetSize)
                            .semantics { contentDescription = "Remove ${attachment.name}" },
                    contentPadding = PaddingValues(horizontal = RemoveHorizontalPadding),
                    colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.onSecondaryContainer),
                ) {
                    Text(text = "Remove")
                }
            }
        }
    }
}

@Composable
private fun StagedAttachmentSummary(attachment: PromptAttachment) {
    val secondaryColor = LocalContentColor.current.copy(alpha = SECONDARY_TEXT_ALPHA)
    Column(
        modifier =
            Modifier
                .widthIn(max = ChipMaxWidth)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Attachment: ${attachment.name}"
                },
        verticalArrangement = Arrangement.spacedBy(ChipTextSpacing),
    ) {
        Text(
            text = attachment.name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = secondaryAttachmentLabel(attachment),
            style = MaterialTheme.typography.labelSmall,
            color = secondaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun ComposerActionRow(
    leadingContent: @Composable (() -> Unit)?,
    trailingContent: @Composable (() -> Unit)?,
    onAttachClick: (() -> Unit)?,
    enabled: Boolean,
    isStreaming: Boolean,
    onStopClick: (() -> Unit)?,
    onSendClick: () -> Unit,
    sendEnabled: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ActionSpacing),
    ) {
        leadingContent?.invoke()
        if (onAttachClick != null) {
            TextButton(
                onClick = onAttachClick,
                enabled = enabled && !isStreaming,
                modifier =
                    Modifier
                        .heightIn(min = TouchTargetSize)
                        .widthIn(min = TouchTargetSize)
                        .semantics { contentDescription = "Add attachment" },
                contentPadding = PaddingValues(horizontal = AttachHorizontalPadding),
            ) {
                Text(text = "Attach")
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        trailingContent?.invoke()
        if (isStreaming && onStopClick != null) {
            FilledTonalButton(
                onClick = onStopClick,
                enabled = enabled,
                modifier =
                    Modifier
                        .heightIn(min = TouchTargetSize)
                        .widthIn(min = TouchTargetSize)
                        .semantics { contentDescription = "Stop generating" },
            ) {
                Text(text = "Stop")
            }
        } else {
            Button(
                onClick = onSendClick,
                enabled = sendEnabled,
                modifier = Modifier.heightIn(min = TouchTargetSize).widthIn(min = TouchTargetSize),
            ) {
                Text(text = "Send")
            }
        }
    }
}

private fun secondaryAttachmentLabel(attachment: PromptAttachment): String =
    attachment.sizeLabel?.takeIf { it.isNotBlank() }
        ?: attachment.mediaType?.takeIf { it.isNotBlank() }
        ?: when (attachment.kind) {
            AttachmentKind.File -> "File"
            AttachmentKind.Image -> "Image"
            AttachmentKind.Audio -> "Audio"
            AttachmentKind.Document -> "Document"
            AttachmentKind.Data -> "Data"
            AttachmentKind.Other -> "Other"
        }
