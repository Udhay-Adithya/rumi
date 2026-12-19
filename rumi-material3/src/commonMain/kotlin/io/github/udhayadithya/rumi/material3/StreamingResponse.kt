package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.StreamingCursor
import io.github.udhayadithya.rumi.core.rememberPulseAlpha

private const val RESPONSE_DESCRIPTION = "Assistant response"
private const val STATE_RESPONDING = "Responding"
private const val STATE_COMPLETE = "Response complete"
private const val STATUS_LABEL = "Responding"
private val cursorSpacing = 4.dp
private val cursorBottomPadding = 2.dp
private val statusTopPadding = 4.dp
private val statusDotSize = 6.dp
private val statusDotSpacing = 6.dp
private val footerTopPadding = 8.dp

/**
 * Assistant response container that shows a streaming cursor and status while tokens arrive.
 *
 * The container exposes its state as "Responding" or "Response complete". While streaming, a compact "Responding"
 * label is announced through a polite live region so assistive technology can follow progress.
 *
 * @param isStreaming Whether the response is still receiving content.
 * @param modifier Modifier applied to the outer column.
 * @param content Content slot for the response body, such as text or Markdown.
 * @param footer Optional slot rendered below the response, such as a [MessageActions] row.
 */
@Composable
public fun StreamingResponse(
    isStreaming: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
    footer: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier.semantics {
                contentDescription = RESPONSE_DESCRIPTION
                stateDescription = if (isStreaming) STATE_RESPONDING else STATE_COMPLETE
            },
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Box(modifier = Modifier.weight(1f, fill = false)) {
                content()
            }
            if (isStreaming) {
                StreamingCursor(
                    modifier = Modifier.padding(start = cursorSpacing, bottom = cursorBottomPadding),
                    color = LocalContentColor.current,
                )
            }
        }
        if (isStreaming) {
            StreamingStatusLabel()
        }
        if (footer != null) {
            Box(modifier = Modifier.padding(top = footerTopPadding)) {
                footer()
            }
        }
    }
}

@Composable
private fun StreamingStatusLabel() {
    val pulseAlpha = rememberPulseAlpha()
    Row(
        modifier =
            Modifier
                .padding(top = statusTopPadding)
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(statusDotSize)
                    .clearAndSetSemantics {}
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha), CircleShape),
        )
        Spacer(modifier = Modifier.width(statusDotSpacing))
        Text(
            text = STATUS_LABEL,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
