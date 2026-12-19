package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

private val CardPadding = 16.dp
private val CardSpacing = 8.dp
private val ActionSpacing = 8.dp
private val ActionsTopPadding = 4.dp
private val TouchTargetSize = 48.dp
private val DetailsPadding = 12.dp
private val DetailsSpacing = 4.dp
private val ButtonHorizontalPadding = 12.dp

private const val DETAILS_CONTAINER_ALPHA = 0.08f

/**
 * Card for presenting an error with an optional expandable details block and recovery actions.
 *
 * Retry and dismiss actions are only rendered when their callbacks are provided.
 */
@Suppress("LongParameterList")
@Composable
public fun ErrorCard(
    message: String,
    modifier: Modifier = Modifier,
    title: String = "Something went wrong",
    details: String? = null,
    retryLabel: String = "Try again",
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val detailsText = details?.takeIf { it.isNotBlank() }
    var detailsExpanded by remember(detailsText) { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.errorContainer,
        contentColor = colorScheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
            if (detailsText != null) {
                DetailsSection(
                    details = detailsText,
                    expanded = detailsExpanded,
                    onToggle = { detailsExpanded = !detailsExpanded },
                )
            }
            if (onRetry != null || onDismiss != null) {
                ErrorActions(retryLabel = retryLabel, onRetry = onRetry, onDismiss = onDismiss)
            }
        }
    }
}

@Composable
private fun DetailsSection(
    details: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DetailsSpacing)) {
        TextButton(
            onClick = onToggle,
            modifier =
                Modifier
                    .heightIn(min = TouchTargetSize)
                    .widthIn(min = TouchTargetSize)
                    .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
            contentPadding = PaddingValues(horizontal = ButtonHorizontalPadding),
            colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
        ) {
            Text(text = if (expanded) "Hide details" else "Show details")
        }
        if (expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = DETAILS_CONTAINER_ALPHA),
                contentColor = LocalContentColor.current,
            ) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(DetailsPadding),
                )
            }
        }
    }
}

@Composable
private fun ErrorActions(
    retryLabel: String,
    onRetry: (() -> Unit)?,
    onDismiss: (() -> Unit)?,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = ActionsTopPadding),
        horizontalArrangement = Arrangement.spacedBy(ActionSpacing, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onDismiss != null) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = TouchTargetSize),
                colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.onErrorContainer),
            ) {
                Text(text = "Dismiss")
            }
        }
        if (onRetry != null) {
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = TouchTargetSize),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
            ) {
                Text(text = retryLabel)
            }
        }
    }
}
