package io.github.udhayadithya.rumi.sample

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.ApprovalDecision
import io.github.udhayadithya.rumi.core.ChatMessage
import io.github.udhayadithya.rumi.core.Checkpoint
import io.github.udhayadithya.rumi.core.MessagePart
import io.github.udhayadithya.rumi.core.MessageRole
import io.github.udhayadithya.rumi.core.MessageStatus
import io.github.udhayadithya.rumi.core.Source
import io.github.udhayadithya.rumi.core.rememberMessageListState
import io.github.udhayadithya.rumi.core.resolvedDomain
import io.github.udhayadithya.rumi.material3.ApprovalCard
import io.github.udhayadithya.rumi.material3.ArtifactCard
import io.github.udhayadithya.rumi.material3.BranchSwitcher
import io.github.udhayadithya.rumi.material3.CheckpointDivider
import io.github.udhayadithya.rumi.material3.ClarificationCard
import io.github.udhayadithya.rumi.material3.EmptyThread
import io.github.udhayadithya.rumi.material3.InlineCitation
import io.github.udhayadithya.rumi.material3.MessageActions
import io.github.udhayadithya.rumi.material3.MessageBubble
import io.github.udhayadithya.rumi.material3.MessageList
import io.github.udhayadithya.rumi.material3.ModelSelector
import io.github.udhayadithya.rumi.material3.PlanCard
import io.github.udhayadithya.rumi.material3.PromptComposer
import io.github.udhayadithya.rumi.material3.ReasoningAccordion
import io.github.udhayadithya.rumi.material3.SourceList
import io.github.udhayadithya.rumi.material3.StreamConnectionState
import io.github.udhayadithya.rumi.material3.StreamStatusBanner
import io.github.udhayadithya.rumi.material3.StreamingResponse
import io.github.udhayadithya.rumi.material3.ToolCallCard
import io.github.udhayadithya.rumi.material3.TypingIndicator
import kotlinx.coroutines.delay

private val ScreenPadding = 16.dp
private val ComposerPadding = 12.dp
private val BlockSpacing = 10.dp

@Composable
internal fun WorkbenchScreen(
    controller: WorkbenchController,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(controller) { controller.startIfNeeded() }
    val listState = rememberMessageListState()
    var selectedSource by remember { mutableStateOf<Source?>(null) }
    val latestAssistantId = controller.messages.lastOrNull { it.role == MessageRole.Assistant }?.id

    Column(modifier = modifier.fillMaxSize()) {
        if (controller.connection != StreamConnectionState.Connected) {
            StreamStatusBanner(
                state = controller.connection,
                retryAttempt = if (controller.connection == StreamConnectionState.Reconnecting) 1 else null,
                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp),
            )
        }
        MessageList(
            itemCount = controller.messages.size,
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentVersion = controller.messages.lastOrNull(),
            isStreaming = controller.isStreaming,
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            emptyContent = {
                EmptyThread(
                    title = "What should we work on?",
                    description = "Start a prompt or pick a suggestion to watch a live agent response.",
                    suggestions = SampleSuggestions,
                    onSuggestionClick = { controller.submitPrompt(it.prompt) },
                )
            },
        ) {
            itemsIndexed(items = controller.messages, key = { _, message -> message.id }) { index, message ->
                if (message.role == MessageRole.User) {
                    MessageBubble(
                        role = MessageRole.User,
                        authorName = "You",
                        content = {
                            Text(
                                text = message.textContent,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                    )
                } else {
                    val isLatest = message.id == latestAssistantId
                    if (isLatest && message.status != MessageStatus.Streaming && message.parts.isNotEmpty()) {
                        CheckpointDivider(
                            checkpoint =
                                Checkpoint(
                                    id = "checkpoint-${message.id}",
                                    label = "Draft preserved",
                                    messageId = message.id,
                                    messageIndex = index,
                                    timestampLabel = "Tap to restore",
                                ),
                            modifier = Modifier.fillMaxWidth(),
                            onRestore = { controller.retryLastPrompt() },
                        )
                    }
                    AssistantBubble(
                        message = message,
                        controller = controller,
                        isLatest = isLatest,
                        onOpenSource = { selectedSource = it },
                    )
                }
            }
        }
        ComposerDock(controller = controller)
    }

    selectedSource?.let { source ->
        SourceDetailSheet(source = source, onDismiss = { selectedSource = null })
    }
}

@Suppress("DEPRECATION")
@Composable
private fun AssistantBubble(
    message: ChatMessage,
    controller: WorkbenchController,
    isLatest: Boolean,
    onOpenSource: (Source) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var feedback by remember(message.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1_800)
            feedback = null
        }
    }
    val isActivelyStreaming = controller.isStreaming && message.status == MessageStatus.Streaming && isLatest
    MessageBubble(
        role = MessageRole.Assistant,
        authorName = "Rumi",
        timestampLabel = if (isActivelyStreaming) "Streaming" else null,
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isLatest && !controller.isStreaming && controller.branchCount > 1) {
                    BranchSwitcher(
                        branchIndex = controller.branchIndex,
                        branchCount = controller.branchCount,
                        label =
                            "Branch ${controller.branchIndex + 1} of ${controller.branchCount}: " +
                                controller.branchLabels.getOrElse(controller.branchIndex) { "Response" },
                        onPrevious = { controller.selectBranch(controller.branchIndex - 1) },
                        onNext = { controller.selectBranch(controller.branchIndex + 1) },
                    )
                }
                if (message.status != MessageStatus.Streaming) {
                    MessageActions(
                        canCopy = true,
                        canRetry = isLatest && !controller.isStreaming,
                        canLike = true,
                        canDislike = true,
                        onCopy = {
                            clipboard.setText(AnnotatedString(message.textContent))
                            feedback = "Copied to clipboard"
                        },
                        onRetry = { controller.retryLastPrompt() },
                        onLike = { feedback = "Marked as helpful" },
                        onDislike = { feedback = "Feedback noted" },
                    )
                }
                feedback?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        content = {
            StreamingResponse(
                isStreaming = isActivelyStreaming,
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(BlockSpacing)) {
                        if (message.parts.isEmpty()) {
                            TypingIndicator(label = "Rumi is preparing a response")
                        } else {
                            AssistantParts(
                                message = message,
                                isActivelyStreaming = isActivelyStreaming,
                                onDecision = controller::decide,
                                onOpenSource = onOpenSource,
                            )
                        }
                    }
                },
            )
        },
    )
}

@Composable
private fun AssistantParts(
    message: ChatMessage,
    isActivelyStreaming: Boolean,
    onDecision: (String, ApprovalDecision) -> Unit,
    onOpenSource: (Source) -> Unit,
) {
    var sourcesRendered = false
    message.parts.forEachIndexed { index, part ->
        key(index) {
            when (part) {
                is MessagePart.Text ->
                    Markdown(
                        content = part.text,
                        modifier = Modifier.fillMaxWidth(),
                    )
                is MessagePart.Reasoning ->
                    ReasoningAccordion(
                        text = part.text.ifBlank { "Inspecting the request and planning the next steps." },
                        title = if (part.status == ActivityStatus.InProgress) "Reasoning live" else "Reasoning",
                        status = part.status,
                        durationMillis = part.durationMillis,
                        initiallyExpanded = true,
                    )
                is MessagePart.ToolCall -> ToolCallCard(toolCall = part, initiallyExpanded = true)
                is MessagePart.Plan ->
                    PlanCard(
                        steps = part.steps,
                        title = part.title ?: "Plan",
                        initiallyExpanded = true,
                    )
                is MessagePart.Approval ->
                    ApprovalCard(
                        request = part.request,
                        onDecision = { decision, request -> onDecision(request.id, decision) },
                    )
                is MessagePart.Artifact -> ArtifactCard(artifact = part.artifact)
                is MessagePart.Source -> {
                    if (!sourcesRendered) {
                        sourcesRendered = true
                        SourceBlock(
                            sourceParts = message.parts.filterIsInstance<MessagePart.Source>(),
                            onOpenSource = onOpenSource,
                        )
                    }
                }
                is MessagePart.Clarification -> ClarificationCard(request = part.request)
            }
        }
    }
    if (isActivelyStreaming && message.parts.none { it is MessagePart.Text }) {
        Text(
            text = "Building the response...",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourceBlock(
    sourceParts: List<MessagePart.Source>,
    onOpenSource: (Source) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            sourceParts.forEachIndexed { index, part ->
                InlineCitation(
                    index = part.citationIndex ?: (index + 1),
                    source = part.source,
                    onClick = { onOpenSource(part.source) },
                )
            }
        }
        SourceList(
            sources = sourceParts.map { it.source },
            title = "Sources",
            onSourceClick = onOpenSource,
        )
    }
}

@Composable
private fun ComposerDock(controller: WorkbenchController) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = ComposerPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModelSelector(
                    models = SampleModels,
                    selectedModelId = controller.selectedModelId,
                    onModelSelected = { controller.selectModel(it.id) },
                    title = "Choose a model",
                    enabled = !controller.isStreaming,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Context ${controller.usage.percent}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PromptComposer(
                state = controller.composer,
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Ask Rumi to plan, research, or build...",
                isStreaming = controller.isStreaming,
                onSend = controller::submitFromComposer,
                onStop = controller::stop,
                onAttachClick = controller::attachSample,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceDetailSheet(
    source: Source,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Source ${source.index ?: ""}".trim(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(text = source.title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = source.resolvedDomain(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            source.snippet?.let { snippet ->
                Text(text = snippet, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = source.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                Text(text = "Close")
            }
            Spacer(modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}
