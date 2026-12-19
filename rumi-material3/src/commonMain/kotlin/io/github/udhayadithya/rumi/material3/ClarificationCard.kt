package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ClarificationAnswer
import io.github.udhayadithya.rumi.core.ClarificationOption
import io.github.udhayadithya.rumi.core.ClarificationRequest
import io.github.udhayadithya.rumi.core.LocalRumiConfig

private val CardPadding = 16.dp
private val CardSpacing = 12.dp
private val CardTonalElevation = 1.dp
private val CardBorderWidth = 1.dp
private val OptionSpacing = 8.dp
private val OptionMinHeight = 48.dp
private val OptionBorderWidth = 1.dp
private val OptionHorizontalPadding = 12.dp
private val OptionVerticalPadding = 8.dp
private val OptionContentSpacing = 12.dp
private val OptionTextSpacing = 2.dp
private val SubmitHeight = 48.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 4.dp
private val FieldVerticalPadding = 4.dp

private const val ANSWER_MIN_LINES = 2
private const val ANSWER_MAX_LINES = 4
private const val DISABLED_CONTENT_ALPHA = 0.38f
private const val DISABLED_BORDER_ALPHA = 0.5f

/**
 * Card showing a clarification question with optional single-select, multi-select, and free-text answers.
 *
 * Selection and draft state are remembered per [ClarificationRequest.id]. When [ClarificationRequest.answer] is
 * present the card shows an answered state with its controls disabled.
 */
@Composable
public fun ClarificationCard(
    request: ClarificationRequest,
    modifier: Modifier = Modifier,
    onSubmit: (ClarificationAnswer, ClarificationRequest) -> Unit = { _, _ -> },
) {
    val answer = request.answer
    val resolved = answer != null
    val selection = rememberClarificationSelection(request.id)
    val visibleSelection = answer?.selectedOptionIds ?: selection.selectedIds
    val visibleText = if (answer != null) answer.text.orEmpty() else selection.freeText
    val canSubmit = !resolved && (selection.selectedIds.isNotEmpty() || selection.freeText.isNotBlank())
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val hapticFeedback = LocalHapticFeedback.current
    val submitAnswer: () -> Unit = {
        if (canSubmit) {
            val trimmedText = selection.freeText.trim()
            val clarificationAnswer =
                ClarificationAnswer(
                    selectedOptionIds = selection.selectedIds,
                    text = trimmedText.takeIf { it.isNotEmpty() },
                )
            if (hapticsEnabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onSubmit(clarificationAnswer, request)
        }
    }
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = CardTonalElevation,
        border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
    ) {
        ClarificationBody(
            request = request,
            answer = answer,
            selectedIds = visibleSelection,
            freeText = visibleText,
            canSubmit = canSubmit,
            onOptionClick = { optionId -> selection.toggle(optionId, request.allowMultiple) },
            onTextChange = { value -> selection.freeText = value },
            onSubmit = submitAnswer,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun ClarificationBody(
    request: ClarificationRequest,
    answer: ClarificationAnswer?,
    selectedIds: Set<String>,
    freeText: String,
    canSubmit: Boolean,
    onOptionClick: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val resolved = answer != null
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(CardPadding),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        ClarificationQuestion(request = request)
        if (resolved) {
            AnsweredBadge()
        }
        if (request.options.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(OptionSpacing)) {
                request.options.forEach { option ->
                    ClarificationOptionRow(
                        option = option,
                        selected = option.id in selectedIds,
                        multiple = request.allowMultiple,
                        enabled = !resolved,
                        onClick = { onOptionClick(option.id) },
                    )
                }
            }
        }
        if (request.allowFreeText) {
            ClarificationTextField(
                value = freeText,
                enabled = !resolved,
                onValueChange = onTextChange,
            )
        }
        Button(
            onClick = onSubmit,
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth().heightIn(min = SubmitHeight),
        ) {
            Text(text = "Submit answer")
        }
    }
}

@Composable
private fun ClarificationTextField(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { newValue -> if (enabled) onValueChange(newValue) },
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = FieldVerticalPadding)
                .semantics { contentDescription = "Answer" },
        enabled = enabled,
        label = { Text(text = "Answer") },
        placeholder = { Text(text = "Type your answer") },
        minLines = ANSWER_MIN_LINES,
        maxLines = ANSWER_MAX_LINES,
        shape = MaterialTheme.shapes.large,
    )
}

@Composable
private fun ClarificationQuestion(request: ClarificationRequest) {
    Column(verticalArrangement = Arrangement.spacedBy(OptionTextSpacing)) {
        Text(
            text = request.question,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        request.context?.takeIf { it.isNotBlank() }?.let { context ->
            Text(
                text = context,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AnsweredBadge() {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) { stateDescription = "Answered" },
        shape = MaterialTheme.shapes.small,
        color = colorScheme.secondaryContainer,
        contentColor = colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = "Answered",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
        )
    }
}

@Composable
private fun ClarificationOptionRow(
    option: ClarificationOption,
    selected: Boolean,
    multiple: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor =
        when {
            selected && enabled -> colorScheme.secondaryContainer
            selected -> colorScheme.surfaceVariant
            else -> colorScheme.surface
        }
    val contentColor =
        when {
            !enabled -> colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
            selected -> colorScheme.onSecondaryContainer
            else -> colorScheme.onSurface
        }
    val borderColor =
        when {
            selected && enabled -> colorScheme.primary
            !enabled -> colorScheme.outlineVariant.copy(alpha = DISABLED_BORDER_ALPHA)
            else -> colorScheme.outlineVariant
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(OptionBorderWidth, borderColor),
    ) {
        ClarificationOptionContent(
            option = option,
            selected = selected,
            multiple = multiple,
            enabled = enabled,
            onClick = onClick,
        )
    }
}

@Composable
private fun ClarificationOptionContent(
    option: ClarificationOption,
    selected: Boolean,
    multiple: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val secondaryColor =
        if (enabled) {
            colorScheme.onSurfaceVariant
        } else {
            colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = OptionMinHeight)
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = if (multiple) Role.Checkbox else Role.RadioButton,
                    onClick = onClick,
                ).padding(horizontal = OptionHorizontalPadding, vertical = OptionVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OptionContentSpacing),
    ) {
        if (multiple) {
            Checkbox(checked = selected, onCheckedChange = null, enabled = enabled)
        } else {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(OptionTextSpacing),
        ) {
            Text(text = option.label, style = MaterialTheme.typography.bodyLarge)
            option.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = secondaryColor)
            }
        }
    }
}

@Composable
private fun rememberClarificationSelection(requestId: String): ClarificationSelectionState =
    remember(requestId) { ClarificationSelectionState() }

@Stable
private class ClarificationSelectionState {
    var selectedIds: Set<String> by mutableStateOf(emptySet<String>())
    var freeText: String by mutableStateOf("")

    fun toggle(
        optionId: String,
        allowMultiple: Boolean,
    ) {
        selectedIds =
            when {
                !allowMultiple -> setOf(optionId)
                optionId in selectedIds -> selectedIds - optionId
                else -> selectedIds + optionId
            }
    }
}
