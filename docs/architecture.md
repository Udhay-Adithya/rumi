# Architecture and State Model

Rumi separates agent state and streaming rules from visual presentation. The core module is usable without Material 3, and the Material 3 module renders normalized models through slot-based, accessible Compose UI.

## Module Graph

```text
:sample ───────────────► :rumi-material3 ───────────────► :rumi-core
   │                              │                             │
   └──► :sample:androidApp        └── Material 3 + core         └── runtime, foundation,
        (thin launcher)                                             animation, UI
```

### `:rumi-core`

Allowed dependencies: Compose runtime, foundation, animation, UI, and Kotlin coroutines. Material 3 is intentionally absent.

| Area | Public API |
| --- | --- |
| Conversation | `ChatMessage`, `MessageRole`, `MessageStatus`, `MessagePart` |
| Human in the loop | `ApprovalRequest`, `ApprovalDecision`, `ApprovalRisk`, `ClarificationRequest`, `ClarificationAnswer`, `ClarificationOption` |
| Planning | `PlanStep`, `TaskItem`, `ActivityStatus` |
| Sources and artifacts | `Source`, `resolvedDomain()`, `Citation`, `Artifact`, `ArtifactKind` |
| Branching and prompts | `Checkpoint`, `ConversationBranch`, `ModelOption`, `ModelCapability`, `PromptAttachment`, `PromptSubmission`, `PromptSuggestion`, `PromptComposerState` |
| Context and voice | `ContextUsage`, `ContextLevel`, `VoiceSessionStatus`, `VoicePhase`, `clampAudioLevel()` |
| Graphs | `WorkflowGraph`, `GraphNode`, `GraphEdge`, `GraphNodeStatus`, `GraphLayout`, `WorkflowGraph.layout()` |
| Streaming | `ThinkTagStreamParser`, `ThinkStreamEvent`, `ChatStreamAccumulator`, `TypewriterState` |
| Scrolling | `MessageListState`, `rememberMessageListState()` |
| Primitives | `rememberShimmerBrush()`, `rememberPulseAlpha()`, `StreamingCursor()`, `RumiConfig`, `LocalRumiConfig`, `LocalRumiContentColor` |

### `:rumi-material3`

Depends on `:rumi-core` and Material 3. Contains `RumiTheme` and 31 component files. Each component keeps its private helpers in the same file so it can be copied into an app on its own.

### `:sample`

A Compose Multiplatform app shared by desktop, WasmJs, and Android. `:sample:androidApp` exists because AGP 9 separates Android application packaging from Kotlin Multiplatform modules.

## Normalized Models

All models are immutable data classes or enums annotated with `@Immutable` where appropriate. They contain no provider types or network clients.

### `ChatMessage` and `MessagePart`

`ChatMessage` holds an `id`, a `MessageRole`, a list of `MessagePart` values, a status, and optional metadata. `MessagePart` is a sealed interface with these variants:

- `Text(text)`
- `Reasoning(id, text, status, durationMillis)`
- `ToolCall(id, name, input, output, error, status, durationMillis)`
- `Source(source, citationIndex)`
- `Plan(id, title, steps)`
- `Approval(request)`
- `Clarification(request)`
- `Artifact(artifact)`

Nested part classes use fully qualified wrapper types where a part name matches a domain model, so `MessagePart.Source.source` is always the top-level `Source` domain model and `MessagePart.Artifact.artifact` is always the top-level `Artifact`.

`ActivityStatus` is shared by reasoning traces, tool calls, plan steps, and queued tasks: `Pending`, `InProgress`, `WaitingForInput`, `Completed`, `Failed`, `Cancelled`, `Skipped`. Components map these statuses to readable labels and accessible state descriptions.

### Context Window

`ContextUsage(usedTokens, capacityTokens)` validates non-negative usage and positive capacity, then exposes:

- `ratio`, clamped to `0f..1f`
- `percent`, rounded and clamped to `0..100`
- `remainingTokens`
- `level`: `Normal` below 75 percent, `Warning` at 75 percent, `Critical` at 90 percent

`ContextMeter` renders the usage with a merged semantics node containing description, state, and progress range information.

### Workflow Layout

`WorkflowGraph.layout()` produces a deterministic grid of columns and rows.

1. Explicit `GraphNode.column` values are preserved and negative columns are coerced to zero.
2. Other nodes are placed at least one column after their latest predecessor using a topological relaxation pass.
3. Edges with missing endpoints, self loops, and duplicate edges are ignored.
4. If cycles remain, unplaced nodes receive deterministic fallback columns in declaration order.
5. Rows are assigned in declaration order within each column.

`AgentGraph` renders this layout with nodes as real accessible surfaces placed over a Canvas that draws edges.

## Streaming Utilities

### `ThinkTagStreamParser`

`ThinkTagStreamParser` reads arbitrary chunk boundaries. It holds back only the longest suffix that could be a prefix of an opening or closing think tag, so no partial tag leaks into output. It emits:

- `ThinkStreamEvent.TextDelta`
- `ThinkStreamEvent.ReasoningStart`
- `ThinkStreamEvent.ReasoningDelta`
- `ThinkStreamEvent.ReasoningEnd`

Call `feed(chunk)` for each token chunk and `finish()` at the end of the stream. Unclosed reasoning blocks are closed on `finish()`, and partial tags are flushed as their literal text.

### `ChatStreamAccumulator`

`ChatStreamAccumulator` applies parser events to an immutable message snapshot:

- Adjacent text deltas merge into one `MessagePart.Text`.
- Each reasoning block becomes a `MessagePart.Reasoning` with status `InProgress` until its closing tag, then `Completed`.
- `accept(chunk)` returns a `Streaming` snapshot.
- `complete()` flushes and returns a `Complete` snapshot.
- `stop()` flushes and returns a `Stopped` snapshot.
- `snapshot()` returns the current immutable copy without changing state.

### `TypewriterState`

`TypewriterState` is a clock-agnostic reveal controller. Call `append(text)` with tokens, `advance(deltaMillis)` from your frame loop, and read `visibleText` or `visibleCharacterCount`. `revealAll()` handles reduced-motion flows. The class is deterministic, so it is tested with plain unit tests rather than real timers.

## Scroll Controller

`MessageListState` owns a `LazyListState` plus three observable flags:

- `isPinnedToBottom`: follow new content while true
- `hasUnreadContent`: content arrived while the reader was scrolled away
- `itemCount`: reported item total

`MessageList` coordinates the controller:

1. Item count and `contentVersion` changes are reported to the state.
2. When pinned, the list scrolls to the newest item and then measures up to three frames to absorb late size changes, such as trailing action rows or streaming text. Any remaining overflow is scrolled into view.
3. Programmatic scrolls are tagged with a generation counter. The auto-scroll flag is released only after the scroll state is idle, so transient scroll activity is never mistaken for user intent.
4. User scrolls update the pinned state. When the reader is not at the bottom, a "New messages" or "Jump to latest" button appears.
5. Jump actions animate when motion is enabled and not streaming, and jump immediately otherwise.

## Slot-Based Rendering

Components expose composable slots rather than rendering rich text themselves:

- `MessageBubble(content = ...)` and `StreamingResponse(content = ...)` own layout, status, and cursor behavior.
- `ReasoningAccordion(content = ...)` can show a custom renderer instead of its default `Text`.
- `CodeBlock(content = ...)` and `TerminalBlock(outputContent = ...)` can receive syntax-highlighted output.
- `AgentGraph` nodes and edges are normalized data; click handling stays in the host.

This keeps Rumi independent from Markdown parsers, code highlighters, and icon packs. Text slots are plain `@Composable () -> Unit`, so any Compose library works, including on WasmJs and iOS.

## Platform Targets and Build

| Target | Configuration |
| --- | --- |
| Android | `com.android.kotlin.multiplatform.library`, namespace per module, `minSdk 24`, `compileSdk 37.1`, JVM 17 |
| Desktop | `jvm("desktop")`, JVM 17, Compose desktop application plugin in `:sample` |
| iOS | `iosArm64` and `iosSimulatorArm64` |
| WasmJs | `wasmJs { browser(); binaries.executable() }`; the executable binary is required for Compose UI tests and for the sample |

Compose dependencies are declared directly through the version catalog rather than the deprecated `compose.*` accessors. Browser tests locate Chrome through `CHROME_BIN`, standard system paths, or the Playwright browser cache.

## Quality Gates

- **Unit tests:** `kotlin.test` in `commonTest` cover models, parsers, state holders, layout, and platform-independent helpers.
- **UI tests:** `runComposeUiTest` from `androidx.compose.ui.test.v2` covers interaction, callbacks, disabled states, and accessibility semantics.
- **Shared test source:** common tests execute on desktop JVM, WasmJs browser, and iOS simulator. CI runs Wasm tests on Linux and iOS tests on macOS.
- **Static analysis:** Ktlint and Detekt run for every Kotlin module. The sample uses a small Detekt overlay for declarative Compose UI style rules such as `MagicNumber` and `LongMethod`; core and Material 3 use the base config.
- **Binary compatibility:** `org.jetbrains.kotlinx.binary-compatibility-validator` checks committed API dumps under `api/desktop` in both library modules. Run `./gradlew apiDump` after intentional public API changes.
- **Android lint:** `:sample:androidApp:lint` runs as part of `check`.

## Deliberate Non-Goals

- No Markdown parser. Use content slots.
- No network, authentication, provider SDKs, or model clients.
- No persistence layer. Models are plain values you can serialize with your preferred library.
- No URL fetching or HTML rendering for sources. `SourceList` displays normalized metadata and delegates opening to callbacks.
- No automatic diff computation. `DiffBlock` renders `DiffLine` values produced by your diff engine.
