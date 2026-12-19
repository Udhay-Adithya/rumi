package io.github.udhayadithya.rumi.sample

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.ApprovalRequest
import io.github.udhayadithya.rumi.core.ApprovalRisk
import io.github.udhayadithya.rumi.core.Artifact
import io.github.udhayadithya.rumi.core.ArtifactKind
import io.github.udhayadithya.rumi.core.Checkpoint
import io.github.udhayadithya.rumi.core.ClarificationOption
import io.github.udhayadithya.rumi.core.ClarificationRequest
import io.github.udhayadithya.rumi.core.ContextUsage
import io.github.udhayadithya.rumi.core.rememberPromptComposerState
import io.github.udhayadithya.rumi.material3.ApprovalCard
import io.github.udhayadithya.rumi.material3.ArtifactCard
import io.github.udhayadithya.rumi.material3.AttachmentChip
import io.github.udhayadithya.rumi.material3.BranchSwitcher
import io.github.udhayadithya.rumi.material3.CheckpointDivider
import io.github.udhayadithya.rumi.material3.ClarificationCard
import io.github.udhayadithya.rumi.material3.CodeBlock
import io.github.udhayadithya.rumi.material3.ContextMeter
import io.github.udhayadithya.rumi.material3.DiffBlock
import io.github.udhayadithya.rumi.material3.DiffLine
import io.github.udhayadithya.rumi.material3.DiffLineKind
import io.github.udhayadithya.rumi.material3.ErrorCard
import io.github.udhayadithya.rumi.material3.InlineCitation
import io.github.udhayadithya.rumi.material3.MessageActions
import io.github.udhayadithya.rumi.material3.ModelSelector
import io.github.udhayadithya.rumi.material3.PlanCard
import io.github.udhayadithya.rumi.material3.PromptComposer
import io.github.udhayadithya.rumi.material3.SourceList
import io.github.udhayadithya.rumi.material3.StreamConnectionState
import io.github.udhayadithya.rumi.material3.StreamStatusBanner
import io.github.udhayadithya.rumi.material3.SuggestionChips
import io.github.udhayadithya.rumi.material3.TaskQueue
import io.github.udhayadithya.rumi.material3.TerminalBlock
import io.github.udhayadithya.rumi.material3.TypingIndicator

private val GalleryPadding = 16.dp
private val SectionSpacing = 24.dp
private val ItemSpacing = 12.dp
private val CompactSpacing = 8.dp

private val GalleryArtifact =
    Artifact(
        id = "artifact-gallery",
        title = "Sprint brief",
        subtitle = "Markdown, 3 sections",
        kind = ArtifactKind.Document,
        description = "A generated brief with a source log and risk table.",
        language = "markdown",
    )

private val GalleryCode =
    """
    suspend fun runAgent(prompt: PromptSubmission) {
        val plan = planner.create(prompt)
        render(PlanCard(plan.steps))
        val result = tools.execute(plan.next()) { request ->
            ApprovalCard(request, onDecision = decisions::resolve)
        }
        render(StreamingResponse(isStreaming = result.isStreaming) {
            Markdown(result.markdown)
        })
    }
    """.trimIndent()

private val GalleryDiff =
    listOf(
        DiffLine(DiffLineKind.Hunk, "@@ -12,4 +12,6 @@", oldLineNumber = 12, newLineNumber = 12),
        DiffLine(DiffLineKind.Context, "val plan = planner.next()", oldLineNumber = 13, newLineNumber = 13),
        DiffLine(DiffLineKind.Deletion, "launch { tools.run(plan) }", oldLineNumber = 14),
        DiffLine(DiffLineKind.Addition, "val approval = awaitApproval(plan)", newLineNumber = 14),
        DiffLine(DiffLineKind.Addition, "if (approval.approved) launch { tools.run(plan) }", newLineNumber = 15),
        DiffLine(DiffLineKind.Context, "}", oldLineNumber = 15, newLineNumber = 16),
    )

@Composable
internal fun GalleryScreen(
    animationsEnabled: Boolean,
    hapticsEnabled: Boolean,
    onAnimationsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            androidx.compose.foundation.layout
                .PaddingValues(GalleryPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item {
            GalleryHeader()
        }
        item {
            RuntimeSection(
                animationsEnabled = animationsEnabled,
                hapticsEnabled = hapticsEnabled,
                onAnimationsChange = onAnimationsChange,
                onHapticsChange = onHapticsChange,
            )
        }
        item { ConversationSection() }
        item { HumanInLoopSection() }
        item { PlanningSection() }
        item { SourcesAndCodeSection() }
        item { BranchingSection() }
        item { ComposerSection() }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun GalleryHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Component gallery", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Every Rumi component in isolation. Tap controls to inspect states, sheets, and feedback.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    description: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RuntimeSection(
    animationsEnabled: Boolean,
    hapticsEnabled: Boolean,
    onAnimationsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CompactSpacing)) {
        SectionHeader("Runtime options", "RumiConfig can pause motion or haptics for every component at once.")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
        ) {
            Column {
                ToggleRow(
                    title = "Animations",
                    description = "Shimmer, pulse, cursors, and expand transitions.",
                    checked = animationsEnabled,
                    onCheckedChange = onAnimationsChange,
                )
                ToggleRow(
                    title = "Haptics",
                    description = "Touch feedback on primary actions where the device supports it.",
                    checked = hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ConversationSection() {
    var lastAction by remember { mutableStateOf<String?>(null) }
    var pickedSuggestion by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionHeader("Conversation", "Streaming indicators, suggestions, and message actions.")
        TypingIndicator(label = "Rumi is composing an answer")
        SuggestionChips(
            suggestions = SampleSuggestions,
            onSuggestionClick = { pickedSuggestion = it.label },
        )
        MessageActions(
            canCopy = true,
            canRetry = true,
            canLike = true,
            canDislike = true,
            canShare = true,
            onCopy = { lastAction = "Copy" },
            onRetry = { lastAction = "Retry" },
            onLike = { lastAction = "Like" },
            onDislike = { lastAction = "Dislike" },
            onShare = { lastAction = "Share" },
        )
        pickedSuggestion?.let { GalleryFeedback("Picked suggestion: $it") }
        lastAction?.let { GalleryFeedback("Last action: $it") }
    }
}

@Composable
private fun HumanInLoopSection() {
    var approval by remember {
        mutableStateOf(
            ApprovalRequest(
                id = "gallery-approval",
                title = "Send the summary email?",
                summary = "Share the draft brief with three reviewers.",
                details = "Recipients: research team. The message includes the source log and open questions.",
                risk = ApprovalRisk.Medium,
                toolName = "mailer",
                allowAlways = true,
            ),
        )
    }
    var clarification by remember {
        mutableStateOf(
            ClarificationRequest(
                id = "gallery-clarify",
                question = "Which electrolyte chemistry should lead the comparison?",
                context = "Pick up to two options, or add a note below.",
                options =
                    listOf(
                        ClarificationOption("sulfide", "Sulfide", "Higher conductivity, tighter handling constraints."),
                        ClarificationOption("oxide", "Oxide", "More mature handling, higher interface resistance."),
                        ClarificationOption(
                            "polymer",
                            "Polymer",
                            "Flexible and easier to process at lower temperatures.",
                        ),
                    ),
                allowMultiple = true,
            ),
        )
    }
    var retryCount by remember { mutableIntStateOf(0) }
    var showError by remember { mutableStateOf(true) }
    var bannerRetries by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionHeader(
            "Human in the loop",
            "Approval gates, clarifying questions, error recovery, and connection state.",
        )
        ApprovalCard(
            request = approval,
            onDecision = { decision, request -> approval = request.copy(decision = decision) },
        )
        if (approval.isResolved) {
            TextButton(onClick = { approval = approval.copy(decision = null) }) {
                Text("Reset approval")
            }
        }
        ClarificationCard(
            request = clarification,
            onSubmit = { answer, request -> clarification = request.copy(answer = answer) },
        )
        if (clarification.answer != null) {
            TextButton(onClick = { clarification = clarification.copy(answer = null) }) {
                Text("Ask again")
            }
        }
        if (showError) {
            ErrorCard(
                title = "Search index unavailable",
                message = "The index did not answer before the retry budget ran out.",
                details = "upstream: 3 timeouts in 30 seconds",
                onRetry = {
                    retryCount += 1
                    showError = false
                },
                onDismiss = { showError = false },
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showError = true }) { Text("Show error again") }
                if (retryCount > 0) GalleryFeedback("Retries requested: $retryCount")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(CompactSpacing)) {
            StreamConnectionState.entries.forEach { state ->
                StreamStatusBanner(
                    state = state,
                    retryAttempt = if (state == StreamConnectionState.Reconnecting) 2 else null,
                    retryInSeconds = if (state == StreamConnectionState.RateLimited) 12 else null,
                    onRetry =
                        if (state == StreamConnectionState.Connected || state == StreamConnectionState.Paused) {
                            null
                        } else {
                            { bannerRetries += 1 }
                        },
                )
            }
            if (bannerRetries > 0) GalleryFeedback("Banner retries: $bannerRetries")
        }
    }
}

@Composable
private fun PlanningSection() {
    var steps by remember { mutableStateOf(SamplePlanSteps) }
    var clickedTask by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionHeader("Plans and context", "Step progress, queued work, and context window pressure.")
        PlanCard(
            steps = steps,
            title = "Research sprint plan",
            onStepClick = { step ->
                steps = steps.map { if (it.id == step.id) it.copy(status = nextStepStatus(it.status)) else it }
            },
        )
        TaskQueue(
            tasks = SampleTasks,
            title = "Background tasks",
            onTaskClick = { clickedTask = "${it.title} (${it.status.name})" },
        )
        clickedTask?.let { GalleryFeedback("Selected task: $it") }
        ContextMeter(usage = ContextUsage(9_600, 32_000), title = "Session context")
        ContextMeter(usage = ContextUsage(24_000, 32_000), title = "Long research session")
        ContextMeter(usage = ContextUsage(30_400, 32_000), title = "Nearly full context")
    }
}

private fun nextStepStatus(status: ActivityStatus): ActivityStatus =
    when (status) {
        ActivityStatus.Completed -> ActivityStatus.Pending
        ActivityStatus.Pending -> ActivityStatus.InProgress
        else -> ActivityStatus.Completed
    }

@Composable
private fun SourcesAndCodeSection() {
    var openedSource by remember { mutableStateOf<String?>(null) }
    var openedArtifact by remember { mutableStateOf<String?>(null) }
    var attachments by remember { mutableStateOf(SampleAttachments) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionHeader(
            "Sources, code, and terminal",
            "Citations, source lists, artifacts, attachments, and technical output.",
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SampleSources.forEach { source ->
                InlineCitation(
                    index = source.index ?: 1,
                    source = source,
                    onClick = { openedSource = "Citation: ${source.title}" },
                )
            }
        }
        openedSource?.let { GalleryFeedback(it) }
        SourceList(
            sources = SampleSources,
            title = "Sources",
            onSourceClick = { openedSource = "Source: ${it.title}" },
        )
        ArtifactCard(
            artifact = GalleryArtifact,
            onClick = { openedArtifact = "Artifact: ${it.title}" },
        )
        openedArtifact?.let { GalleryFeedback(it) }
        Column(verticalArrangement = Arrangement.spacedBy(CompactSpacing)) {
            if (attachments.isEmpty()) {
                TextButton(onClick = { attachments = SampleAttachments }) { Text("Restore attachments") }
            } else {
                attachments.forEach { attachment ->
                    AttachmentChip(
                        attachment = attachment,
                        onRemove = { attachments = attachments.filterNot { it.id == attachment.id } },
                    )
                }
            }
        }
        CodeBlock(
            code = GalleryCode,
            language = "kotlin",
            title = "AgentLoop.kt",
            initiallyExpanded = true,
        )
        TerminalBlock(
            output =
                """
                PlanCardTest  PASSED
                ToolCallCardTest  PASSED
                ApprovalCardTest  PASSED

                42 tests, 0 failures
                """.trimIndent(),
            command = "./gradlew :rumi-material3:desktopTest",
            title = "Test run",
            status = ActivityStatus.Completed,
            exitCode = 0,
            onCopy = { copiedLabel = "Terminal output copied" },
        )
        DiffBlock(
            lines = GalleryDiff,
            filePath = "AgentLoop.kt",
            title = "Review diff",
            onCopy = { copiedLabel = "Diff copied" },
        )
        copiedLabel?.let { GalleryFeedback(it) }
    }
}

@Composable
private fun BranchingSection() {
    var branchIndex by remember { mutableIntStateOf(0) }
    var selectedModelId by remember { mutableStateOf(SampleModels.first().id) }
    var checkpointAction by remember { mutableStateOf<String?>(null) }
    val selectedModel = SampleModels.firstOrNull { it.id == selectedModelId }

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionHeader("Branching and models", "Checkpoint actions, response versions, and a mobile model sheet.")
        CheckpointDivider(
            checkpoint =
                Checkpoint(
                    id = "gallery-checkpoint",
                    label = "Before the second draft",
                    messageId = "message-4",
                    messageIndex = 3,
                    timestampLabel = "2 min ago",
                ),
            onRestore = { checkpointAction = "Restored checkpoint" },
            onFork = { checkpointAction = "Forked from checkpoint" },
        )
        checkpointAction?.let { GalleryFeedback(it) }
        BranchSwitcher(
            branchIndex = branchIndex,
            branchCount = 3,
            onPrevious = { branchIndex = (branchIndex - 1).coerceAtLeast(0) },
            onNext = { branchIndex = (branchIndex + 1).coerceAtMost(2) },
        )
        ModelSelector(
            models = SampleModels,
            selectedModelId = selectedModelId,
            onModelSelected = { selectedModelId = it.id },
        )
        selectedModel?.let { GalleryFeedback("Selected model: ${it.name} by ${it.provider}") }
    }
}

@Composable
private fun ComposerSection() {
    val composer = rememberPromptComposerState()
    var streaming by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionHeader("Prompt composer", "Type a draft, add an attachment, send, and stop the simulated stream.")
        PromptComposer(
            state = composer,
            placeholder = "Try the composer here...",
            isStreaming = streaming,
            onSend = { submission ->
                submitted = "\"${submission.text}\" with ${submission.attachments.size} attachment(s)"
                streaming = true
            },
            onStop = { streaming = false },
            onAttachClick = {
                composer.addAttachment(
                    SampleAttachments[
                        composer.attachments.size %
                            SampleAttachments.size,
                    ],
                )
            },
        )
        if (streaming) {
            GalleryFeedback("Simulated response streaming. Tap Stop to end it.")
        }
        submitted?.let { GalleryFeedback("Submitted: $it") }
        if (!streaming && submitted != null) {
            OutlinedButton(onClick = { streaming = true }) { Text("Resume simulated stream") }
        }
    }
}

@Composable
private fun GalleryFeedback(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
