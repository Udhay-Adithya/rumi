package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ApprovalDecision
import io.github.udhayadithya.rumi.core.ApprovalRequest
import io.github.udhayadithya.rumi.core.ApprovalRisk
import io.github.udhayadithya.rumi.core.LocalRumiConfig

private val CardPadding = 16.dp
private val CardSpacing = 12.dp
private val CardTonalElevation = 1.dp
private val CardBorderWidth = 1.dp
private val ActionSpacing = 8.dp
private val TouchTargetSize = 48.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 4.dp
private val BadgeCornerRadius = 8.dp
private val BadgeSpacing = 4.dp
private val StatusPaddingHorizontal = 12.dp
private val StatusPaddingVertical = 10.dp

private const val APPROVED_LABEL = "Approved"
private const val ALWAYS_ALLOWED_LABEL = "Always allowed"
private const val DENIED_LABEL = "Denied"
private const val ALWAYS_ALLOW_LABEL = "Always allow"
private const val PENDING_STATE = "Pending"

/**
 * Card for a human approval request with the risk, summary, and available decisions.
 *
 * Pending requests show approve, deny, and optional "Always allow" actions. Resolved requests show their outcome
 * label and omit the decision actions.
 */
@Composable
public fun ApprovalCard(
    request: ApprovalRequest,
    modifier: Modifier = Modifier,
    onDecision: (ApprovalDecision, ApprovalRequest) -> Unit = { _, _ -> },
) {
    val decision = request.decision
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription =
                        if (decision == null) {
                            "Approval required: ${request.title}"
                        } else {
                            "Approval resolved: ${request.title}"
                        }
                    stateDescription = decision?.let(::decisionLabel) ?: PENDING_STATE
                },
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = CardTonalElevation,
        border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            ApprovalHeader(request = request)
            request.summary?.takeIf { it.isNotBlank() }?.let { summary ->
                Text(text = summary, style = MaterialTheme.typography.bodyMedium)
            }
            request.details?.takeIf { it.isNotBlank() }?.let { details ->
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            if (decision == null) {
                ApprovalActions(request = request, onDecision = onDecision)
            } else {
                ResolvedStatus(decision = decision)
            }
        }
    }
}

@Composable
private fun ApprovalHeader(request: ApprovalRequest) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CardSpacing),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BadgeSpacing),
        ) {
            Text(
                text = request.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            request.toolName?.takeIf { it.isNotBlank() }?.let { toolName ->
                ToolBadge(toolName = toolName)
            }
        }
        RiskBadge(risk = request.risk)
    }
}

@Composable
private fun ToolBadge(toolName: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Tool: $toolName" },
        shape = MaterialTheme.shapes.small,
        color = colorScheme.surfaceVariant,
        contentColor = colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = toolName,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
        )
    }
}

@Composable
private fun RiskBadge(risk: ApprovalRisk) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor =
        when (risk) {
            ApprovalRisk.Low -> colorScheme.tertiaryContainer
            ApprovalRisk.Medium -> colorScheme.secondaryContainer
            ApprovalRisk.High -> colorScheme.errorContainer
        }
    val contentColor =
        when (risk) {
            ApprovalRisk.Low -> colorScheme.onTertiaryContainer
            ApprovalRisk.Medium -> colorScheme.onSecondaryContainer
            ApprovalRisk.High -> colorScheme.onErrorContainer
        }
    val label = riskLabel(risk)
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Risk: $label" },
        shape = RoundedCornerShape(BadgeCornerRadius),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
        )
    }
}

@Composable
private fun ApprovalActions(
    request: ApprovalRequest,
    onDecision: (ApprovalDecision, ApprovalRequest) -> Unit,
) {
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val hapticFeedback = LocalHapticFeedback.current
    val decide: (ApprovalDecision) -> Unit = { decision ->
        if (hapticsEnabled) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        onDecision(decision, request)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ActionSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ActionSpacing),
        ) {
            OutlinedButton(
                onClick = { decide(ApprovalDecision.Deny) },
                modifier = Modifier.weight(1f).heightIn(min = TouchTargetSize),
            ) {
                Text(text = request.rejectLabel)
            }
            Button(
                onClick = { decide(ApprovalDecision.Approve) },
                modifier = Modifier.weight(1f).heightIn(min = TouchTargetSize),
            ) {
                Text(text = request.approveLabel)
            }
        }
        if (request.allowAlways) {
            OutlinedButton(
                onClick = { decide(ApprovalDecision.ApproveAlways) },
                modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargetSize),
            ) {
                Text(text = ALWAYS_ALLOW_LABEL)
            }
        }
    }
}

@Composable
private fun ResolvedStatus(decision: ApprovalDecision) {
    val colorScheme = MaterialTheme.colorScheme
    val denied = decision == ApprovalDecision.Deny
    val containerColor = if (denied) colorScheme.errorContainer else colorScheme.secondaryContainer
    val contentColor = if (denied) colorScheme.onErrorContainer else colorScheme.onSecondaryContainer
    val label = decisionLabel(decision)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = StatusPaddingHorizontal, vertical = StatusPaddingVertical),
        )
    }
}

private fun decisionLabel(decision: ApprovalDecision): String =
    when (decision) {
        ApprovalDecision.Approve -> APPROVED_LABEL
        ApprovalDecision.ApproveAlways -> ALWAYS_ALLOWED_LABEL
        ApprovalDecision.Deny -> DENIED_LABEL
    }

private fun riskLabel(risk: ApprovalRisk): String =
    when (risk) {
        ApprovalRisk.Low -> "Low"
        ApprovalRisk.Medium -> "Medium"
        ApprovalRisk.High -> "High"
    }
