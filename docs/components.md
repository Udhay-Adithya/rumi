# Component Guide

All components live in `io.github.udhayadithya.rumi.material3`. Each file is self-contained: public composable, private helpers, and constants in one `.kt` file. Import only the components you use, or copy a single file into your project.

Common conventions:

- Every component accepts a trailing or early `modifier: Modifier = Modifier`.
- Interactive targets are at least 48dp tall or wide where Material allows.
- Button labels and custom descriptions are plain English strings.
- Status and expansion state are exposed through semantics (`stateDescription`, merged descriptions, or live regions).
- Motion primitives respect `LocalRumiConfig.current.animationsEnabled`; actions respect `LocalRumiConfig.current.hapticsEnabled`.

## Conversation and Streaming

### `MessageList`

```kotlin
MessageList(
    itemCount = messages.size,
    state = rememberMessageListState(),
    modifier = Modifier.fillMaxSize(),
    contentVersion = messages.lastOrNull(),
    isStreaming = isStreaming,
    emptyContent = { EmptyThread(suggestions = suggestions, onSuggestionClick = ::prompt) },
) {
    items(messages, key = { it.id }) { message -> MessageBubble(role = message.role) { ... } }
}
```

Follows the newest item while `state.isPinnedToBottom` is true. Report streaming growth by passing a changing `contentVersion` (for example, the latest `ChatMessage` instance). When the user scrolls away, new content marks `hasUnreadContent` and a "New messages" or "Jump to latest" button appears. The list handles tall streaming items that exceed the viewport by measuring overflow across frames.

### `MessageBubble`

```kotlin
MessageBubble(
    role = MessageRole.Assistant,
    authorName = "Rumi",
    timestampLabel = "Now",
    actions = { MessageActions(canRetry = true) },
    content = { Text("Hello") },
)
```

User messages align to the end with a `primaryContainer` surface. Assistant, system, and tool messages align to the start with tonal surfaces. Supplying `header` replaces the default author and timestamp row. `actions` renders below the bubble. The bubble caps width at about 88 percent so it stays readable on tablets.

### `StreamingResponse`

```kotlin
StreamingResponse(isStreaming = message.status == MessageStatus.Streaming) {
    Markdown(content = part.text, modifier = Modifier.fillMaxWidth())
}
```

Adds a pulsing `StreamingCursor` while `isStreaming` is true and exposes `stateDescription` values "Responding" and "Response complete" on a container described as "Assistant response". `footer` is an optional slot rendered after the content. Both `content` and `footer` are named composable slots.

### `MessageActions`

```kotlin
MessageActions(
    canRetry = true,
    canLike = true,
    canDislike = true,
    onCopy = ::copyMessage,
    onRetry = ::retry,
)
```

Shows horizontally scrollable text actions for copy, retry, like, dislike, and share based on their `can*` flags. Each click invokes the matching callback; the component does not touch the clipboard itself, which lets the host choose its own clipboard abstraction.

### `TypingIndicator`

```kotlin
TypingIndicator(label = "Rumi is typing")
```

Three pulsing dots with a polite live region and a single content description. When animations are disabled, the dots render at fixed opacity.

### `SuggestionChips`

```kotlin
SuggestionChips(
    suggestions = suggestions,
    onSuggestionClick = { promptSuggestion -> composer.text = promptSuggestion.prompt },
)
```

Renders `PromptSuggestion` items in a horizontally scrollable row by default, or a wrapping layout with `scrollable = false`. Renders nothing when the list is empty.

### `EmptyThread`

```kotlin
EmptyThread(
    title = "What should we work on?",
    description = "Pick a starting point or write your own prompt.",
    suggestions = suggestions,
    onSuggestionClick = { ... },
)
```

A centered welcome state with an optional leading slot and wrapping suggestion chips. The title uses heading semantics.

## Reasoning, Tools, Sources, and Artifacts

### `ReasoningAccordion`

```kotlin
ReasoningAccordion(
    text = reasoning.text,
    status = reasoning.status,
    durationMillis = reasoning.durationMillis,
    initiallyExpanded = reasoning.status == ActivityStatus.InProgress,
    content = { Markdown(content = reasoning.text) },
)
```

Header toggles content with a 48dp target and `stateDescription` "Expanded"/"Collapsed". Active statuses show a pulsing indicator and "Thinking" label; completed traces with a duration show "Thought for 1.2s" style summaries. `content` overrides the default text body.

### `ToolCallCard`

```kotlin
ToolCallCard(
    toolCall = MessagePart.ToolCall(
        id = "tool-1",
        name = "web_search",
        input = "query: solid-state batteries",
        status = ActivityStatus.InProgress,
    ),
    initiallyExpanded = true,
)
```

Shows tool name, status label, optional duration, and expandable input/output sections. Active calls use pulsing accents; failures use `errorContainer`. `inputContent` and `outputContent` let you render syntax-highlighted JSON or Markdown.

### `SourceList`

```kotlin
SourceList(
    sources = sources,
    title = "Sources",
    onSourceClick = { source -> openSource(source) },
)
```

Collapsible list of numbered sources with title, resolved domain, and optional snippet. Rows become clickable only when `onSourceClick` is provided. Renders nothing for an empty list. `Source.resolvedDomain()` extracts the host from the URL when `domain` is absent.

### `InlineCitation`

```kotlin
InlineCitation(
    index = 1,
    source = sources.first(),
    onClick = { source -> openSource(source) },
)
```

Compact citation pill with a 48dp minimum touch target, an accessible description such as "Citation 1: Source title", and a button role only when clickable. Omit `onClick` for a static reference.

### `ArtifactCard`

```kotlin
ArtifactCard(
    artifact = Artifact(
        id = "a1",
        title = "Launch brief",
        kind = ArtifactKind.Document,
        description = "Three sections with a risk table.",
    ),
    onClick = { artifact -> preview(artifact) },
)
```

Displays kind label, title, subtitle, description, and optional language badge, with an `actions` slot. Clickable when `onClick` is provided.

## Human in the Loop and Status

### `ApprovalCard`

```kotlin
ApprovalCard(
    request = approvalRequest,
    onDecision = { decision, request -> viewModel.resolveApproval(request.id, decision) },
)
```

Pending requests show risk badge, tool name, summary, details, Deny, Approve, and an optional Always allow button when `request.allowAlways` is true. Decisions map to `ApprovalDecision.Deny`, `Approve`, and `ApproveAlways`. When `request.decision` is non-null, the card shows the resolved label and hides the action buttons. Hosts update the request with the chosen decision after receiving the callback.

### `ClarificationCard`

```kotlin
ClarificationCard(
    request = ClarificationRequest(
        id = "q1",
        question = "Which regions should the brief cover?",
        options = listOf(
            ClarificationOption("eu", "Europe"),
            ClarificationOption("apac", "Asia Pacific"),
        ),
        allowMultiple = true,
    ),
    onSubmit = { answer, request -> viewModel.answer(request.id, answer) },
)
```

Options behave as single-select or multi-select controls according to `allowMultiple`. Free-text input appears when `allowFreeText` is true. Submit is enabled when at least one option is selected or text is non-blank. A request with an existing `answer` renders the resolved state.

### `ErrorCard`

```kotlin
ErrorCard(
    title = "Search unavailable",
    message = "The index did not respond before the retry budget ran out.",
    details = "upstream: 3 timeouts",
    onRetry = ::retry,
    onDismiss = ::dismiss,
)
```

Uses `errorContainer` colors, an expandable details section, and optional Retry and Dismiss actions.

### `StreamStatusBanner`

```kotlin
StreamStatusBanner(
    state = StreamConnectionState.Reconnecting,
    retryAttempt = 2,
    onRetry = ::reconnectNow,
)
```

`StreamConnectionState` is declared in `StreamStatusBanner.kt`: `Connected`, `Reconnecting`, `Offline`, `RateLimited`, and `Paused`. Each state has its own label, tonal color, and optional retry visibility. The banner exposes a polite live region. It animates in when motion is enabled and renders directly when disabled.

## Plans, Context, and Prompting

### `PlanCard`

```kotlin
PlanCard(
    steps = plan.steps,
    title = plan.title ?: "Plan",
    onStepClick = { step -> toggleStep(step.id) },
    onExpandedChange = { expanded -> ... },
)
```

Shows a completion summary, progress bar, and expandable steps with status labels. Steps become clickable when `onStepClick` is provided. The header reports its expanded or collapsed state to accessibility services.

### `TaskQueue`

```kotlin
TaskQueue(
    tasks = tasks,
    title = "Background tasks",
    emptyText = "No tasks yet",
    onTaskClick = { task -> selectTask(task.id) },
)
```

Lists tasks with status, optional description or metadata, and an optional progress bar when `task.progress` is set. Progress values are clamped. Rows are clickable only when `onTaskClick` is provided.

### `ContextMeter`

```kotlin
ContextMeter(
    usage = ContextUsage(usedTokens = 24_000, capacityTokens = 32_000),
    title = "Session context",
)
```

Displays used percentage, token counts, and a progress bar colored by `ContextUsage.level`. The card merges semantics into one node with a description, level state, and progress range. `ContextUsage` validates inputs in its constructor.

### `PromptComposer`

```kotlin
val composer = rememberPromptComposerState()

PromptComposer(
    state = composer,
    isStreaming = isStreaming,
    placeholder = "Ask Rumi to plan, research, or build...",
    onSend = { submission -> send(submission.text, submission.attachments) },
    onStop = ::stop,
    onAttachClick = ::pickAttachment,
    leadingContent = { ModelSelector(...) },
    trailingContent = { ... },
)
```

Stages attachments from `PromptComposerState.attachments` in a scrollable row with Remove buttons. Sending trims text, collects attachments, clears the draft, and emits a `PromptSubmission`. When `isStreaming` is true and `onStop` is provided, the send button becomes Stop and editing is disabled. `leadingContent`, `trailingContent`, and `onAttachClick` are optional.

### `ModelSelector`

```kotlin
ModelSelector(
    models = models,
    selectedModelId = selectedId,
    onModelSelected = { model -> selectModel(model.id) },
)
```

The trigger shows the selected model name and provider, or "Select model". Tapping opens a Material 3 `ModalBottomSheet` that lists models with provider, description, capability labels, context window, and a selected indicator. Selection invokes the callback and closes the sheet.

### `AttachmentChip`

```kotlin
AttachmentChip(
    attachment = PromptAttachment(id = "f1", name = "notes.md", sizeLabel = "12 KB"),
    onRemove = { remove("f1") },
)
```

A tonal chip with name and a secondary size, media type, or kind label. A Remove button with a description naming the attachment appears when `onRemove` is provided.

## Code, Diff, Branching, and Workflow

### `CodeBlock`

```kotlin
CodeBlock(
    code = sourceCode,
    language = "kotlin",
    title = "AgentLoop.kt",
    maxCollapsedLines = 12,
    onCopy = { text -> ... },
    content = { SyntaxHighlighted(code = sourceCode) },
)
```

Long code collapses to `maxCollapsedLines` lines with a Show all / Collapse control. Line numbers are optional. The header Copy button copies using the platform clipboard and shows brief "Copied" feedback. When custom `content` is supplied it renders expanded; collapsed custom content falls back to the default first lines so overflow stays predictable.

### `TerminalBlock`

```kotlin
TerminalBlock(
    command = "./gradlew check",
    output = "BUILD SUCCESSFUL",
    title = "Test run",
    status = ActivityStatus.Completed,
    exitCode = 0,
    onCopy = { ... },
)
```

Dark terminal surface with command prompt line, monospace output, status label, optional exit code, and a Copy button. `InProgress` shows a running indicator. `outputContent` can replace the default output text.

### `DiffBlock`

```kotlin
DiffBlock(
    lines = listOf(
        DiffLine(DiffLineKind.Hunk, "@@ -1,2 +1,3 @@", 1, 1),
        DiffLine(DiffLineKind.Context, "val plan = planner.next()", 2, 2),
        DiffLine(DiffLineKind.Deletion, "launch { tools.run(plan) }", 3),
        DiffLine(DiffLineKind.Addition, "val approval = awaitApproval(plan)", 3),
    ),
    filePath = "AgentLoop.kt",
    onCopy = { plainDiff -> ... },
)
```

`DiffLineKind` and `DiffLine` are defined in `DiffBlock.kt`. Rows show old/new line numbers, signs, and tonal backgrounds for additions, deletions, and hunks. The optional Copy action produces unified-diff-style text.

### `CheckpointDivider`

```kotlin
CheckpointDivider(
    checkpoint = Checkpoint(
        id = "c1",
        label = "Before draft two",
        messageId = "m4",
        messageIndex = 3,
        timestampLabel = "2 min ago",
    ),
    onRestore = ::restore,
    onFork = ::fork,
)
```

A divider with a centered checkpoint pill. When Restore or Fork callbacks are provided, the pill toggles an inline action row and reports expanded or collapsed state. Without callbacks it is static.

### `BranchSwitcher`

```kotlin
BranchSwitcher(
    branchIndex = branchIndex,
    branchCount = 3,
    onPrevious = { branchIndex -= 1 },
    onNext = { branchIndex += 1 },
)
```

Previous and Next buttons disable at the bounds. Out-of-range indices are displayed safely and disable both buttons. The center label reports "Branch 2 of 3" or a custom `label` in a polite live region.

### `AgentGraph`

```kotlin
AgentGraph(
    graph = WorkflowGraph(nodes = nodes, edges = edges),
    onNodeClick = { node -> selectNode(node.id) },
    initialZoom = 1f,
)
```

Renders nodes by `WorkflowGraph.layout()`. Each node is a real clickable surface with label, subtitle, status color, and description. Edges are drawn on a Canvas behind the nodes, with active edges tinted by the primary color. Zoom out, zoom in, and reset controls are always visible; the graph viewport supports horizontal and vertical scrolling. `nodeWidth` is clamped to at least 48dp, and zoom is clamped between 60 and 160 percent.

## Voice and Audio

### `VoiceSessionBar`

```kotlin
VoiceSessionBar(
    status = VoiceSessionStatus(phase = VoicePhase.Listening, elapsedSeconds = 12),
    title = "Rumi voice",
    onStart = ::start,
    onToggleMute = ::toggleMute,
    onEnd = ::end,
    onRetry = ::retry,
)
```

Shows phase label, elapsed time, optional transcript or error message, a pulsing orb accent, and actions appropriate to the phase. Idle and Ended offer Start session when `onStart` is provided. Active phases offer Mute/Unmute and End. Error offers Retry. Haptics follow runtime config.

### `VoiceOrb`

```kotlin
VoiceOrb(
    phase = VoicePhase.Listening,
    inputLevel = 0.8f,
    outputLevel = 0.1f,
    size = 112.dp,
    onClick = ::advancePhase,
)
```

Canvas-drawn radial orb with pulsing rings driven by phase and audio levels. Motion stops when animations are disabled or the phase is idle, ended, or failed. The orb exposes a description, phase state, and optional button role.

### `AudioWaveform`

```kotlin
AudioWaveform(
    levels = recentLevels,
    active = true,
    barCount = 24,
)
```

Bars clamp provided levels with `clampAudioLevel` and resample or pad them to `barCount`. Without levels, synthetic bars animate while `active` and animations are enabled, otherwise they stay at a steady low pattern. The outer node exposes "Audio waveform" and an active or inactive state description.

## Theme and Primitives

- `RumiTheme(config, colorScheme, shapes, typography, content)` provides `LocalRumiConfig`, seeds `LocalRumiContentColor` from Material 3's `LocalContentColor`, and applies `MaterialTheme` with default-inherited values.
- `rememberShimmerBrush(color, durationMillis)` returns a sweeping highlight brush or a static low-alpha color when motion is disabled.
- `rememberPulseAlpha(minAlpha, maxAlpha, durationMillis)` returns an animated alpha value or `maxAlpha` when motion is disabled.
- `StreamingCursor(modifier, color, width, height)` renders a decorative pulsing block cursor with semantics cleared.
