package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.MessageRole

private const val MAX_BUBBLE_WIDTH_FRACTION = 0.88f
private val bubblePaddingHorizontal = 14.dp
private val bubblePaddingVertical = 10.dp
private val metaBottomPadding = 4.dp
private val metaHorizontalPadding = 4.dp
private val metaSpacing = 8.dp
private val actionsTopPadding = 4.dp

/**
 * Conversation bubble for a single message.
 *
 * User messages align to the end on a primary container surface. Assistant, system, and tool messages align to the
 * start on tonal surfaces. [content] is a slot so callers can render plain text, Markdown, or rich layouts.
 *
 * @param role Author of the message, which controls alignment and colors.
 * @param modifier Modifier applied to the outer container.
 * @param authorName Optional display name that replaces the default role label.
 * @param timestampLabel Optional time label shown next to the author label.
 * @param avatar Optional leading or trailing avatar. Pass null to omit it.
 * @param header Optional custom header that replaces the default author and timestamp row.
 * @param actions Slot rendered below the bubble, typically a [MessageActions] row.
 * @param content Bubble content slot.
 */
@Composable
public fun MessageBubble(
    role: MessageRole,
    modifier: Modifier = Modifier,
    authorName: String? = null,
    timestampLabel: String? = null,
    avatar: @Composable (() -> Unit)? = null,
    header: @Composable (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val isUser = role == MessageRole.User
    val colors = bubbleColors(role)
    val roleLabel = authorName?.takeIf { it.isNotBlank() } ?: defaultRoleLabel(role)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxBubbleWidth = maxWidth * MAX_BUBBLE_WIDTH_FRACTION
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top,
        ) {
            if (!isUser && avatar != null) {
                avatar()
                Spacer(modifier = Modifier.width(metaSpacing))
            }
            MessageBubbleColumn(
                modifier = Modifier.weight(1f, fill = false).widthIn(max = maxBubbleWidth),
                isUser = isUser,
                colors = colors,
                roleLabel = roleLabel,
                timestampLabel = timestampLabel,
                header = header,
                actions = actions,
                content = content,
            )
            if (isUser && avatar != null) {
                Spacer(modifier = Modifier.width(metaSpacing))
                avatar()
            }
        }
    }
}

@Composable
private fun MessageBubbleColumn(
    modifier: Modifier,
    isUser: Boolean,
    colors: BubbleColors,
    roleLabel: String,
    timestampLabel: String?,
    header: (@Composable () -> Unit)?,
    actions: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier, horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Row(
            modifier = Modifier.padding(horizontal = metaHorizontalPadding, vertical = metaBottomPadding),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (header != null) {
                header()
            } else {
                MessageMetaRow(label = roleLabel, timestampLabel = timestampLabel)
            }
        }
        Surface(
            color = colors.container,
            contentColor = colors.content,
            shape = MaterialTheme.shapes.large,
        ) {
            Box(
                modifier =
                    Modifier.padding(
                        horizontal = bubblePaddingHorizontal,
                        vertical = bubblePaddingVertical,
                    ),
            ) {
                content()
            }
        }
        Box(modifier = Modifier.padding(top = actionsTopPadding)) {
            actions()
        }
    }
}

@Composable
private fun MessageMetaRow(
    label: String,
    timestampLabel: String?,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val timestamp = timestampLabel?.takeIf { it.isNotBlank() }
    if (timestamp != null) {
        Spacer(modifier = Modifier.width(metaSpacing))
        Text(
            text = timestamp,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun bubbleColors(role: MessageRole): BubbleColors =
    when (role) {
        MessageRole.User ->
            BubbleColors(
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        MessageRole.Assistant ->
            BubbleColors(
                container = MaterialTheme.colorScheme.surfaceContainerLow,
                content = MaterialTheme.colorScheme.onSurface,
            )
        MessageRole.System, MessageRole.Tool ->
            BubbleColors(
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }

private data class BubbleColors(
    val container: Color,
    val content: Color,
)

private fun defaultRoleLabel(role: MessageRole): String =
    when (role) {
        MessageRole.User -> "You"
        MessageRole.Assistant -> "Assistant"
        MessageRole.System -> "System"
        MessageRole.Tool -> "Tool"
    }
