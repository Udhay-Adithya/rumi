package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.Artifact
import io.github.udhayadithya.rumi.core.ArtifactKind

private const val ARTIFACT_DESCRIPTION_PREFIX = "Artifact: "
private val cardMinHeight = 48.dp
private val cardBorderWidth = 1.dp
private val cardPadding = 14.dp
private val badgeSpacing = 6.dp
private val badgeHorizontalPadding = 8.dp
private val badgeVerticalPadding = 2.dp
private val titleTopPadding = 8.dp
private val detailTopPadding = 4.dp
private val actionsTopPadding = 8.dp

/**
 * Card that summarizes a generated artifact such as a document, code file, image, or dataset.
 *
 * When [onClick] is provided the whole card is tappable and announced as "Artifact: <title>". [actions] renders at
 * the bottom of the card for secondary buttons.
 *
 * @param artifact Artifact to display.
 * @param modifier Modifier applied to the card surface.
 * @param onClick Optional click handler receiving [artifact].
 * @param actions Slot rendered below the artifact details.
 */
@Composable
public fun ArtifactCard(
    artifact: Artifact,
    modifier: Modifier = Modifier,
    onClick: ((Artifact) -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    val shape = MaterialTheme.shapes.medium
    val clickableModifier =
        if (onClick != null) {
            Modifier
                .clip(shape)
                .clickable(role = Role.Button) { onClick(artifact) }
                .semantics { contentDescription = "$ARTIFACT_DESCRIPTION_PREFIX${artifact.title}" }
        } else {
            Modifier
        }
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = cardMinHeight).then(clickableModifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(width = cardBorderWidth, color = MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(cardPadding)) {
            ArtifactBadges(artifact = artifact)
            ArtifactDetails(artifact = artifact)
            Box(modifier = Modifier.padding(top = actionsTopPadding)) {
                actions()
            }
        }
    }
}

@Composable
private fun ArtifactBadges(artifact: Artifact) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(badgeSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtifactBadge(
            text = artifactKindLabel(artifact.kind),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        val language = artifact.language?.takeIf { it.isNotBlank() }
        if (language != null) {
            ArtifactBadge(
                text = language,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                monospace = true,
            )
        }
    }
}

@Composable
private fun ArtifactDetails(artifact: Artifact) {
    Spacer(modifier = Modifier.height(titleTopPadding))
    Text(
        text = artifact.title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    val subtitle = artifact.subtitle?.takeIf { it.isNotBlank() }
    if (subtitle != null) {
        Spacer(modifier = Modifier.height(detailTopPadding))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val description = artifact.description?.takeIf { it.isNotBlank() }
    if (description != null) {
        Spacer(modifier = Modifier.height(detailTopPadding))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ArtifactBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    monospace: Boolean = false,
) {
    val textStyle =
        if (monospace) {
            MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
        } else {
            MaterialTheme.typography.labelSmall
        }
    Box(
        modifier =
            Modifier
                .clip(MaterialTheme.shapes.small)
                .background(containerColor)
                .padding(horizontal = badgeHorizontalPadding, vertical = badgeVerticalPadding),
    ) {
        Text(
            text = text,
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun artifactKindLabel(kind: ArtifactKind): String =
    when (kind) {
        ArtifactKind.Document -> "Document"
        ArtifactKind.Code -> "Code"
        ArtifactKind.Image -> "Image"
        ArtifactKind.Data -> "Data"
        ArtifactKind.Other -> "Other"
    }
