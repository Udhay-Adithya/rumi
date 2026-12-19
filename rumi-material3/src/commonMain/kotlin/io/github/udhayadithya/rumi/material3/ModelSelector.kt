package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.ModelOption

private val TriggerMinHeight = 48.dp
private val TriggerHorizontalPadding = 16.dp
private val TriggerVerticalPadding = 8.dp
private val TriggerSpacing = 8.dp
private val TriggerTextSpacing = 2.dp
private val TriggerLabelMaxWidth = 220.dp
private val ChevronSize = 16.dp
private val ChevronStrokeWidth = 2.dp
private val SheetHorizontalPadding = 16.dp
private val SheetBottomPadding = 24.dp
private val SheetTitleBottomPadding = 4.dp
private val SheetListMaxHeight = 420.dp
private val SheetSpacing = 8.dp
private val EmptyStateVerticalPadding = 16.dp
private val ModelRowMinHeight = 48.dp
private val ModelRowPadding = 12.dp
private val ModelRowSpacing = 12.dp
private val ModelRowBorderWidth = 1.dp
private val ModelTextSpacing = 2.dp
private val ModelLabelSpacing = 8.dp
private val CapabilitySpacing = 6.dp
private val CapabilityHorizontalPadding = 8.dp
private val CapabilityVerticalPadding = 2.dp

private const val TOKENS_PER_THOUSAND = 1000
private const val TOKENS_PER_MILLION = 1_000_000
private const val TENTHS = 10
private const val CAPABILITY_CORNER_PERCENT = 50
private const val TRIGGER_SECONDARY_ALPHA = 0.78f
private const val MODEL_SECONDARY_ALPHA = 0.78f
private const val CHEVRON_LEFT_FRACTION = 0.25f
private const val CHEVRON_RIGHT_FRACTION = 0.75f
private const val CHEVRON_CENTER_FRACTION = 0.5f
private const val CHEVRON_TOP_FRACTION = 0.38f
private const val CHEVRON_BOTTOM_FRACTION = 0.62f

/**
 * Compact model picker that opens a modal bottom sheet with model details and capabilities.
 *
 * The trigger shows the model matching [selectedModelId], or a "Select model" label when no match exists. Choosing a
 * model invokes [onModelSelected] and closes the sheet.
 */
@Suppress("LongParameterList")
@Composable
public fun ModelSelector(
    models: List<ModelOption>,
    selectedModelId: String? = null,
    modifier: Modifier = Modifier,
    onModelSelected: (ModelOption) -> Unit = {},
    title: String = "Choose a model",
    enabled: Boolean = true,
) {
    var sheetOpen by remember { mutableStateOf(false) }
    val selectedModel = models.firstOrNull { it.id == selectedModelId }
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val hapticFeedback = LocalHapticFeedback.current
    val triggerDescription = if (selectedModel != null) "Model: ${selectedModel.name}" else "Select model"
    ModelSelectorTrigger(
        selectedModel = selectedModel,
        description = triggerDescription,
        enabled = enabled,
        onClick = { sheetOpen = true },
        modifier = modifier,
    )
    if (sheetOpen) {
        ModelSheet(
            models = models,
            selectedModelId = selectedModel?.id,
            title = title,
            onDismissRequest = { sheetOpen = false },
            onSelect = { model ->
                sheetOpen = false
                if (hapticsEnabled) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onModelSelected(model)
            },
        )
    }
}

@Composable
private fun ModelSelectorTrigger(
    selectedModel: ModelOption?,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier
                .heightIn(min = TriggerMinHeight)
                .widthIn(min = TriggerMinHeight)
                .semantics { contentDescription = description },
        contentPadding = PaddingValues(horizontal = TriggerHorizontalPadding, vertical = TriggerVerticalPadding),
    ) {
        val secondaryColor = LocalContentColor.current.copy(alpha = TRIGGER_SECONDARY_ALPHA)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TriggerSpacing),
        ) {
            if (selectedModel != null) {
                Column(
                    modifier = Modifier.widthIn(max = TriggerLabelMaxWidth),
                    verticalArrangement = Arrangement.spacedBy(TriggerTextSpacing),
                ) {
                    Text(
                        text = selectedModel.name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedModel.provider,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(text = "Select model", style = MaterialTheme.typography.labelLarge)
            }
            DownwardChevron()
        }
    }
}

@Composable
private fun DownwardChevron() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(ChevronSize).clearAndSetSemantics {}) {
        val path = Path()
        path.moveTo(size.width * CHEVRON_LEFT_FRACTION, size.height * CHEVRON_TOP_FRACTION)
        path.lineTo(size.width * CHEVRON_CENTER_FRACTION, size.height * CHEVRON_BOTTOM_FRACTION)
        path.lineTo(size.width * CHEVRON_RIGHT_FRACTION, size.height * CHEVRON_TOP_FRACTION)
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = ChevronStrokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelSheet(
    models: List<ModelOption>,
    selectedModelId: String?,
    title: String,
    onDismissRequest: () -> Unit,
    onSelect: (ModelOption) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        ModelSheetContent(
            models = models,
            selectedModelId = selectedModelId,
            title = title,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun ModelSheetContent(
    models: List<ModelOption>,
    selectedModelId: String?,
    title: String,
    onSelect: (ModelOption) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = SheetHorizontalPadding, end = SheetHorizontalPadding, bottom = SheetBottomPadding),
        verticalArrangement = Arrangement.spacedBy(SheetSpacing),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = SheetTitleBottomPadding).semantics { heading() },
        )
        if (models.isEmpty()) {
            Text(
                text = "No models available",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = EmptyStateVerticalPadding),
            )
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = SheetListMaxHeight)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SheetSpacing),
            ) {
                models.forEach { model ->
                    ModelOptionRow(
                        model = model,
                        selected = model.id == selectedModelId,
                        onSelect = { onSelect(model) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelOptionRow(
    model: ModelOption,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (selected) colorScheme.secondaryContainer else colorScheme.surface
    val contentColor = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurface
    val borderColor = if (selected) colorScheme.primary else colorScheme.outlineVariant
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(ModelRowBorderWidth, borderColor),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ModelRowMinHeight)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = onSelect,
                    ).padding(ModelRowPadding),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ModelRowSpacing),
        ) {
            RadioButton(selected = selected, onClick = null)
            ModelOptionDetails(model = model, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ModelOptionDetails(
    model: ModelOption,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val secondaryColor = LocalContentColor.current.copy(alpha = MODEL_SECONDARY_ALPHA)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ModelTextSpacing),
    ) {
        ModelOptionHeading(model = model)
        Text(
            text = model.provider,
            style = MaterialTheme.typography.labelMedium,
            color = secondaryColor,
        )
        model.description?.takeIf { it.isNotBlank() }?.let { description ->
            Text(text = description, style = MaterialTheme.typography.bodySmall)
        }
        if (model.capabilities.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(CapabilitySpacing),
            ) {
                model.capabilities.forEach { capability ->
                    Surface(
                        shape = RoundedCornerShape(percent = CAPABILITY_CORNER_PERCENT),
                        color = colorScheme.surfaceContainerHighest,
                        contentColor = colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = capability.name,
                            style = MaterialTheme.typography.labelSmall,
                            modifier =
                                Modifier.padding(
                                    horizontal = CapabilityHorizontalPadding,
                                    vertical = CapabilityVerticalPadding,
                                ),
                        )
                    }
                }
            }
        }
        model.contextWindowTokens?.takeIf { it > 0 }?.let { tokens ->
            Text(
                text = "${formatTokenCount(tokens)} context",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
            )
        }
    }
}

@Composable
private fun ModelOptionHeading(model: ModelOption) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ModelLabelSpacing),
    ) {
        Text(
            text = model.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        model.badge?.takeIf { it.isNotBlank() }?.let { badge ->
            Surface(
                shape = RoundedCornerShape(percent = CAPABILITY_CORNER_PERCENT),
                color = colorScheme.tertiaryContainer,
                contentColor = colorScheme.onTertiaryContainer,
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    modifier =
                        Modifier.padding(
                            horizontal = CapabilityHorizontalPadding,
                            vertical = CapabilityVerticalPadding,
                        ),
                )
            }
        }
    }
}

private fun formatTokenCount(tokens: Int): String {
    val safeTokens = tokens.coerceAtLeast(0)
    return when {
        safeTokens < TOKENS_PER_THOUSAND -> safeTokens.toString()
        else -> {
            val unit = if (safeTokens >= TOKENS_PER_MILLION) TOKENS_PER_MILLION else TOKENS_PER_THOUSAND
            val suffix = if (unit == TOKENS_PER_MILLION) "M" else "k"
            val whole = safeTokens / unit
            val remainder = safeTokens % unit
            val tenths = (remainder * TENTHS + unit / 2) / unit
            when {
                tenths == 0 -> "$whole$suffix"
                tenths >= TENTHS -> "${whole + 1}$suffix"
                else -> "$whole.$tenths$suffix"
            }
        }
    }
}
