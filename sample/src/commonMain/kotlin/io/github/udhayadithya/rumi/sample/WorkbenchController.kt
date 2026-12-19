package io.github.udhayadithya.rumi.sample

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.ApprovalDecision
import io.github.udhayadithya.rumi.core.ApprovalRequest
import io.github.udhayadithya.rumi.core.ApprovalRisk
import io.github.udhayadithya.rumi.core.Artifact
import io.github.udhayadithya.rumi.core.ArtifactKind
import io.github.udhayadithya.rumi.core.ChatMessage
import io.github.udhayadithya.rumi.core.ContextUsage
import io.github.udhayadithya.rumi.core.MessagePart
import io.github.udhayadithya.rumi.core.MessageRole
import io.github.udhayadithya.rumi.core.MessageStatus
import io.github.udhayadithya.rumi.core.PlanStep
import io.github.udhayadithya.rumi.core.PromptComposerState
import io.github.udhayadithya.rumi.core.PromptSubmission
import io.github.udhayadithya.rumi.material3.StreamConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val DEFAULT_WORKBENCH_PROMPT =
    "Plan a three-day research sprint on solid-state batteries and draft a short brief."

private const val REASONING_TEXT =
    "The request needs a clear sequence, credible sources, and a deliverable short enough to review quickly. " +
        "First I will map pilot-line announcements, then compare cost and readiness, then draft a brief with citations."

private val ANSWER_MARKDOWN =
    """
    ### Three-day research sprint

    **Goal:** turn a broad question into a cited brief the team can act on.

    1. **Day 1, map the landscape.** List the top pilot-line announcements and note capacity, timing, and chemistry.
    2. **Day 2, test the claims.** Compare cost per kWh, cycle life, and manufacturing readiness.
       Flag anything that is only a press release.
    3. **Day 3, write the brief.** Lead with three findings, add a risk table, and attach a source for every number.

    | Day | Output | Quality check |
    | --- | --- | --- |
    | 1 | Source log | Primary sources only |
    | 2 | Comparison grid | Units normalized |
    | 3 | Decision brief | Claims cited |

    Cite sources `[1]`, `[2]`, and `[3]` beside factual claims, then list the questions that still need an owner.
    """.trimIndent()

private val TOOL_OUTPUT =
    """
    3 sources found
    1. Pilot-line tracker, 2026 update
    2. Electrolyte cost curve
    3. Pack validation roundup
    """.trimIndent()

private const val TOOL_INPUT = "query: solid-state battery pilot lines 2026"

private val CONCISE_APPROVED =
    """
    ### Sprint plan, short version

    - **Day 1:** source log of pilot lines.
    - **Day 2:** normalize cost, cycle life, and readiness.
    - **Day 3:** two-page brief with three findings.

    The validation run is scheduled.
    """.trimIndent()

private val CONCISE_SKIPPED =
    """
    ### Sprint plan, short version

    - **Day 1:** source log of pilot lines.
    - **Day 2:** normalize cost, cycle life, and readiness.
    - **Day 3:** two-page brief with three findings.

    The validation run remains optional.
    """.trimIndent()

/**
 * State and scripted streaming simulation behind the Workbench screen.
 *
 * Every delay and state transition mirrors what a real agent transport would report, so the sample exercises the same
 * public Rumi APIs that an app would use in production.
 */
@Stable
internal class WorkbenchController(
    private val scope: CoroutineScope,
) {
    val messages = mutableStateListOf<ChatMessage>()
    val composer = PromptComposerState()
    val branchLabels = listOf("Detailed", "Concise")

    var isStreaming by mutableStateOf(false)
        private set
    var connection by mutableStateOf(StreamConnectionState.Connected)
        private set
    var selectedModelId by mutableStateOf(SampleModels.first().id)
        private set
    var usage by mutableStateOf(ContextUsage(INITIAL_SESSION_TOKENS, SESSION_CONTEXT_CAPACITY))
        private set
    var branchIndex by mutableStateOf(0)
        private set
    var branchCount by mutableStateOf(1)
        private set

    private var started = false
    private var job: Job? = null
    private var activeRunId = 0
    private var messageCounter = 0
    private var attachmentCounter = 0
    private var lastPrompt = DEFAULT_WORKBENCH_PROMPT
    private var approvalGate: CompletableDeferred<ApprovalDecision>? = null
    private val workingParts = mutableListOf<MessagePart>()
    private var detailedParts: List<MessagePart> = emptyList()
    private var conciseParts: List<MessagePart> = emptyList()

    /** Start the scripted opening conversation once. */
    fun startIfNeeded() {
        if (started) return
        started = true
        submit(DEFAULT_WORKBENCH_PROMPT, clearComposer = false)
    }

    /** Submit the current composer draft. The composer clears itself before invoking this callback. */
    fun submitFromComposer(submission: PromptSubmission) {
        submit(submission.text, clearComposer = false)
    }

    /** Submit a suggestion or another complete prompt. */
    fun submitPrompt(prompt: String) {
        submit(prompt, clearComposer = true)
    }

    /** Retry the most recent prompt as a new turn. */
    fun retryLastPrompt() {
        if (!isStreaming) submit(lastPrompt, clearComposer = false)
    }

    /** Stop the active response and keep the partial content. */
    fun stop() {
        if (isStreaming) job?.cancel()
    }

    /** Select a model from the model picker. */
    fun selectModel(modelId: String) {
        selectedModelId = modelId
    }

    /** Attach the next sample file to the composer draft. */
    fun attachSample() {
        val sample = SampleAttachments[attachmentCounter % SampleAttachments.size]
        attachmentCounter += 1
        composer.addAttachment(sample.copy(id = "${sample.id}-$attachmentCounter"))
    }

    /** Resolve the pending approval request and let the script continue. */
    fun decide(
        requestId: String,
        decision: ApprovalDecision,
    ) {
        var resolved = false
        editWorking { parts ->
            val index =
                parts.indexOfFirst { part ->
                    part is MessagePart.Approval && part.request.id == requestId && !part.request.isResolved
                }
            if (index >= 0) {
                val request = (parts[index] as MessagePart.Approval).request
                parts[index] = MessagePart.Approval(request.copy(decision = decision))
                resolved = true
            }
        }
        if (resolved) approvalGate?.complete(decision)
    }

    /** Switch between generated response branches. */
    fun selectBranch(index: Int) {
        if (isStreaming || branchCount <= 1) return
        branchIndex = index.coerceIn(0, branchCount - 1)
        val parts = if (branchIndex == 0) detailedParts else conciseParts
        if (parts.isEmpty()) return
        workingParts.clear()
        workingParts.addAll(parts)
        updateAssistant(MessageStatus.Complete)
    }

    private fun submit(
        rawPrompt: String,
        clearComposer: Boolean,
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || isStreaming) return
        if (clearComposer) composer.clear()
        lastPrompt = prompt
        messageCounter += 2
        messages +=
            ChatMessage(
                id = "user-$messageCounter",
                role = MessageRole.User,
                parts = listOf(MessagePart.Text(prompt)),
            )
        messages +=
            ChatMessage(
                id = "assistant-$messageCounter",
                role = MessageRole.Assistant,
                status = MessageStatus.Streaming,
            )
        workingParts.clear()
        detailedParts = emptyList()
        conciseParts = emptyList()
        branchIndex = 0
        branchCount = 1
        connection = StreamConnectionState.Connected
        isStreaming = true
        addUsage(prompt.length / 4 + 16)
        activeRunId += 1
        val runId = activeRunId
        job = scope.launch { runScript(runId) }
    }

    @Suppress("LongMethod")
    private suspend fun runScript(runId: Int) {
        try {
            streamReasoning()
            addPlan()
            streamToolCall()
            streamAnswer()
            addDeliverables()
            val decision = awaitApproval()
            if (decision != null) {
                streamFollowUp(decision)
            }
            finishRun(decision)
        } catch (error: CancellationException) {
            if (runId == activeRunId) finalizeStopped()
            throw error
        }
    }

    private suspend fun streamReasoning() {
        editWorking { parts ->
            parts +=
                MessagePart.Reasoning(id = "reasoning-1", text = "", status = ActivityStatus.InProgress)
        }
        val builder = StringBuilder()
        streamTokens(REASONING_TEXT, tokensPerTick = 2, delayMillis = 20) { piece ->
            builder.append(piece)
            editReasoning(builder.toString(), ActivityStatus.InProgress, durationMillis = null)
            addUsage(1)
        }
        editReasoning(builder.toString(), ActivityStatus.Completed, durationMillis = 1_400L)
        delay(220)
    }

    private suspend fun addPlan() {
        editWorking { parts ->
            parts +=
                MessagePart.Plan(
                    id = "plan-1",
                    title = "Research sprint plan",
                    steps =
                        listOf(
                            PlanStep(
                                "step-1",
                                "Define the question",
                                "Agree on scope and success criteria.",
                                ActivityStatus.Completed,
                            ),
                            PlanStep(
                                "step-2",
                                "Gather sources",
                                "Prefer primary sources and recent filings.",
                                ActivityStatus.InProgress,
                            ),
                            PlanStep(
                                "step-3",
                                "Synthesize findings",
                                "Cluster evidence into themes.",
                                ActivityStatus.Pending,
                            ),
                            PlanStep(
                                "step-4",
                                "Draft the brief",
                                "Lead with decisions, then evidence.",
                                ActivityStatus.Pending,
                            ),
                        ),
                )
        }
        delay(450)
        updatePlanSteps { steps ->
            steps[1] = steps[1].copy(status = ActivityStatus.Completed)
            steps[2] = steps[2].copy(status = ActivityStatus.InProgress)
        }
    }

    private suspend fun streamToolCall() {
        editWorking { parts ->
            parts +=
                MessagePart.ToolCall(
                    id = "tool-1",
                    name = "web_search",
                    input = TOOL_INPUT,
                    status = ActivityStatus.InProgress,
                )
        }
        delay(900)
        editWorking { parts ->
            val index = parts.indexOfFirst { it is MessagePart.ToolCall }
            if (index >= 0) {
                val call = parts[index] as MessagePart.ToolCall
                parts[index] =
                    call.copy(
                        output = TOOL_OUTPUT,
                        status = ActivityStatus.Completed,
                        durationMillis = 1_800L,
                    )
            }
        }
        updatePlanSteps { steps ->
            steps[2] = steps[2].copy(status = ActivityStatus.Completed)
            steps[3] = steps[3].copy(status = ActivityStatus.InProgress)
        }
        delay(240)
    }

    private suspend fun streamAnswer() {
        editWorking { parts -> parts += MessagePart.Text("") }
        val builder = StringBuilder()
        var reconnected = false
        streamTokens(ANSWER_MARKDOWN, tokensPerTick = 2, delayMillis = 26) { piece ->
            builder.append(piece)
            editLastText(builder.toString())
            addUsage(1)
            if (!reconnected && builder.length > 190) {
                reconnected = true
                connection = StreamConnectionState.Reconnecting
                delay(800)
                connection = StreamConnectionState.Connected
            }
        }
        delay(180)
    }

    private fun addDeliverables() {
        editWorking { parts ->
            SampleSources.forEachIndexed { index, source ->
                parts += MessagePart.Source(source, citationIndex = index + 1)
            }
            parts +=
                MessagePart.Artifact(
                    Artifact(
                        id = "artifact-1",
                        title = "Solid-state battery sprint brief",
                        subtitle = "Markdown, 3 sections",
                        kind = ArtifactKind.Document,
                        description = "A one-page brief with a source log, comparison table, and open questions.",
                        language = "markdown",
                    ),
                )
        }
        updatePlanSteps { steps ->
            steps[3] = steps[3].copy(status = ActivityStatus.Completed)
        }
        addUsage(320)
    }

    private suspend fun awaitApproval(): ApprovalDecision? {
        val request =
            ApprovalRequest(
                id = "approval-1",
                title = "Schedule the validation run?",
                summary = "Run a 30-minute follow-up task that checks the comparison grid against primary sources.",
                details = "The run reads the three saved sources, flags stale figures, and posts a diff to the brief.",
                risk = ApprovalRisk.Medium,
                toolName = "scheduler",
                allowAlways = true,
            )
        val gate = CompletableDeferred<ApprovalDecision>()
        approvalGate = gate
        editWorking { parts -> parts += MessagePart.Approval(request) }
        val decision = gate.await()
        approvalGate = null
        return decision
    }

    private suspend fun streamFollowUp(decision: ApprovalDecision) {
        val text =
            when (decision) {
                ApprovalDecision.Approve ->
                    "**Validation run approved.** The 30-minute check is scheduled and linked to the sprint brief. " +
                        "Expect a source diff when it completes."
                ApprovalDecision.ApproveAlways ->
                    "**Validation run approved for future replies.** The check is scheduled automatically, " +
                        "and the sprint brief stays first in the review queue."
                ApprovalDecision.Deny ->
                    "**Validation run skipped.** The brief remains a draft, and the validation task is parked " +
                        "in the queue so it can be started later."
            }
        delay(260)
        editWorking { parts -> parts += MessagePart.Text("") }
        val builder = StringBuilder()
        streamTokens(text, tokensPerTick = 2, delayMillis = 24) { piece ->
            builder.append(piece)
            editLastText(builder.toString())
            addUsage(1)
        }
        addUsage(24)
    }

    private fun finishRun(decision: ApprovalDecision?) {
        detailedParts = workingParts.toList()
        conciseParts = buildConciseParts(decision)
        branchCount = 2
        branchIndex = 0
        updateAssistant(MessageStatus.Complete)
        connection = StreamConnectionState.Connected
        isStreaming = false
    }

    private fun buildConciseParts(decision: ApprovalDecision?): List<MessagePart> {
        val approved = decision != null && !isNegative(decision)
        val parts =
            mutableListOf<MessagePart>(
                MessagePart.Text(if (approved) CONCISE_APPROVED else CONCISE_SKIPPED),
                MessagePart.Artifact(
                    Artifact(
                        id = "artifact-2",
                        title = "Sprint brief, short version",
                        subtitle = "One paragraph",
                        kind = ArtifactKind.Document,
                        description = "A compact version of the research sprint for quick sharing.",
                    ),
                ),
            )
        SampleSources.forEachIndexed { index, source ->
            parts += MessagePart.Source(source, citationIndex = index + 1)
        }
        return parts
    }

    private fun finalizeStopped() {
        isStreaming = false
        connection = StreamConnectionState.Connected
        approvalGate = null
        val cleaned =
            workingParts.mapNotNull { part ->
                when (part) {
                    is MessagePart.Reasoning ->
                        if (part.status == ActivityStatus.InProgress) {
                            part.copy(
                                status = ActivityStatus.Completed,
                                text = part.text.ifBlank { "Reasoning stopped." },
                            )
                        } else {
                            part
                        }
                    is MessagePart.ToolCall ->
                        if (part.status == ActivityStatus.Pending ||
                            part.status == ActivityStatus.InProgress
                        ) {
                            part.copy(status = ActivityStatus.Cancelled)
                        } else {
                            part
                        }
                    is MessagePart.Plan ->
                        part.copy(
                            steps =
                                part.steps.map { step ->
                                    if (step.status ==
                                        ActivityStatus.InProgress
                                    ) {
                                        step.copy(status = ActivityStatus.Cancelled)
                                    } else {
                                        step
                                    }
                                },
                        )
                    is MessagePart.Approval -> if (part.request.isResolved) part else null
                    else -> part
                }
            }
        workingParts.clear()
        workingParts.addAll(cleaned)
        updateAssistant(MessageStatus.Stopped)
        branchCount = 1
        branchIndex = 0
    }

    private fun editReasoning(
        text: String,
        status: ActivityStatus,
        durationMillis: Long?,
    ) {
        editWorking { parts ->
            val index = parts.indexOfFirst { it is MessagePart.Reasoning }
            if (index >= 0) {
                val reasoning = parts[index] as MessagePart.Reasoning
                parts[index] = reasoning.copy(text = text, status = status, durationMillis = durationMillis)
            }
        }
    }

    private fun editLastText(text: String) {
        editWorking { parts ->
            val index = parts.indexOfLast { it is MessagePart.Text }
            if (index >= 0) parts[index] = MessagePart.Text(text)
        }
    }

    private fun updatePlanSteps(transform: (MutableList<PlanStep>) -> Unit) {
        editWorking { parts ->
            val index = parts.indexOfFirst { it is MessagePart.Plan }
            if (index >= 0) {
                val plan = parts[index] as MessagePart.Plan
                val updated = plan.steps.toMutableList()
                transform(updated)
                parts[index] = plan.copy(steps = updated.toList())
            }
        }
    }

    private fun editWorking(block: (MutableList<MessagePart>) -> Unit) {
        block(workingParts)
        updateAssistant(MessageStatus.Streaming)
    }

    private fun updateAssistant(status: MessageStatus) {
        val index = messages.indexOfLast { it.role == MessageRole.Assistant }
        if (index >= 0) {
            messages[index] = messages[index].copy(parts = workingParts.toList(), status = status)
        }
    }

    private fun addUsage(tokens: Int) {
        val next = (usage.usedTokens + tokens).coerceAtMost(usage.capacityTokens)
        usage = usage.copy(usedTokens = next)
    }

    private fun isNegative(decision: ApprovalDecision): Boolean = decision == ApprovalDecision.Deny

    private suspend fun streamTokens(
        fullText: String,
        tokensPerTick: Int,
        delayMillis: Long,
        onAppend: suspend (String) -> Unit,
    ) {
        val tokens = fullText.split(" ")
        var index = 0
        while (index < tokens.size) {
            val end = minOf(index + tokensPerTick, tokens.size)
            val piece =
                buildString {
                    if (index > 0) append(' ')
                    append(tokens.subList(index, end).joinToString(" "))
                }
            onAppend(piece)
            index = end
            if (index < tokens.size) delay(delayMillis)
        }
    }
}
