package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.AttachmentKind
import io.github.udhayadithya.rumi.core.PromptAttachment

private val ChipMinHeight = 48.dp
private val ChipStartPadding = 12.dp
private val ChipEndPadding = 12.dp
private val ChipEndPaddingWithRemove = 4.dp
private val ChipVerticalPadding = 4.dp
private val ChipSpacing = 8.dp
private val SummaryTextSpacing = 2.dp
private val SummaryMaxWidth = 200.dp
private val RemoveMinSize = 48.dp
private val RemoveHorizontalPadding = 8.dp

private const val SECONDARY_TEXT_ALPHA = 0.8f

/**
 * Tonal chip for a prompt attachment showing its name and a secondary size, media type, or kind label.
 *
 * When [onRemove] is provided a trailing remove button with a description naming the attachment is rendered.
 */
@Composable
public fun AttachmentChip(
    attachment: PromptAttachment,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.heightIn(min = ChipMinHeight),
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
            AttachmentSummary(attachment = attachment)
            if (onRemove != null) {
                TextButton(
                    onClick = onRemove,
                    modifier =
                        Modifier
                            .heightIn(min = RemoveMinSize)
                            .widthIn(min = RemoveMinSize)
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
private fun AttachmentSummary(attachment: PromptAttachment) {
    val secondaryColor = LocalContentColor.current.copy(alpha = SECONDARY_TEXT_ALPHA)
    Column(
        modifier =
            Modifier
                .widthIn(max = SummaryMaxWidth)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Attachment: ${attachment.name}"
                },
        verticalArrangement = Arrangement.spacedBy(SummaryTextSpacing),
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

private fun secondaryAttachmentLabel(attachment: PromptAttachment): String =
    attachment.sizeLabel?.takeIf { it.isNotBlank() }
        ?: attachment.mediaType?.takeIf { it.isNotBlank() }
        ?: attachmentKindLabel(attachment.kind)

private fun attachmentKindLabel(kind: AttachmentKind): String =
    when (kind) {
        AttachmentKind.File -> "File"
        AttachmentKind.Image -> "Image"
        AttachmentKind.Audio -> "Audio"
        AttachmentKind.Document -> "Document"
        AttachmentKind.Data -> "Data"
        AttachmentKind.Other -> "Other"
    }
