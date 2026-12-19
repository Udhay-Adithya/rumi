# Rumi

[![CI](https://github.com/Udhay-Adithya/rumi/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Udhay-Adithya/rumi/actions/workflows/ci.yml)
[![Live demo](https://img.shields.io/badge/demo-live%20web%20sample-4B41C8)](https://udhay-adithya.github.io/rumi/)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF.svg)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.13.0-4285F4.svg)](https://www.jetbrains.com/compose-multiplatform/)

Rumi is an open-source, Kotlin Multiplatform component library for agentic interfaces, built with Compose Multiplatform. It provides headless state models, streaming utilities, and an accessible Material 3 component suite for conversational agents, reasoning traces, tool calls, approvals, plans, citations, branching, code and terminal output, workflow graphs, and voice sessions.

Rumi targets Android, iOS, desktop JVM, and WasmJs from one codebase. The API is original and SDK-agnostic: map any model provider or agent runtime into Rumi's normalized models, and own the transport layer.

- **Live playground:** [udhay-adithya.github.io/rumi](https://udhay-adithya.github.io/rumi/)
- **License:** [Apache License 2.0](LICENSE)
- **Changelog:** [CHANGELOG.md](CHANGELOG.md)
- **Documentation:** [docs/getting-started.md](docs/getting-started.md)

## Why Rumi

- **Provider and SDK agnostic.** No vendor SDK is required. Normalized `ChatMessage` and `MessagePart` models cover text, reasoning, tool calls, sources, plans, approvals, clarifications, and artifacts.
- **Headless core, opinionated UI.** `rumi-core` has no Material dependency. `rumi-material3` adds adaptive, touch-first Material 3 components that inherit your `MaterialTheme`.
- **Bring your own text rendering.** Rumi does not bundle a Markdown parser. Text-rendering components accept `@Composable` content slots, so standard `Text`, rich Markdown, or custom renderers all fit. The sample app integrates a Compose Markdown renderer through these slots.
- **Mobile first.** Touch targets are at least 48dp, selectors use bottom sheets, dense rows scroll horizontally, and the sample adapts between bottom navigation and a navigation rail.
- **Accessible by default.** Interactive elements expose button, radio, and switch semantics; status surfaces use `stateDescription` and polite live regions; decorative visuals are cleared from the semantics tree.
- **Copy, paste, own.** Every Material 3 component lives in one self-contained `.kt` file with its private helpers, so a component can be lifted directly into an app without dragging in the rest of the library.
- **Streaming aware.** `MessageList` follows the newest content while pinned, pauses following when the reader scrolls away, and surfaces new content with an accessible "New messages" action.

## Platform Support

| Target | Support | Notes |
| --- | --- | --- |
| Android | Yes | `minSdk 24`, compiled with `compileSdk 37.1`, JVM 17 bytecode |
| iOS | Yes | `iosArm64` and `iosSimulatorArm64` |
| Desktop JVM | Yes | JVM 17 bytecode, Linux, macOS, and Windows packaging |
| WasmJs | Yes | Modern browsers with WasmGC and WebGL support |

Built with Kotlin `2.5.0`, Compose Multiplatform `1.13.0`, Material 3 `1.9.0`, AGP `9.4.1`, and Gradle `9.7.0`.

## Modules

| Module | Maven artifact | Purpose |
| --- | --- | --- |
| `:rumi-core` | `rumi-core` | Normalized models, state holders, streaming parsers, graph layout, and unstyled primitives. Depends only on Compose runtime, foundation, animation, and UI. |
| `:rumi-material3` | `rumi-material3` | Self-contained Material 3 components, theme entry point, and component tests. Depends on `rumi-core` and Material 3. |
| `:sample` | Not published | Multiplatform showcase with a live Workbench, component gallery, workflow graph, and voice session. |
| `:sample:androidApp` | Not published | Thin Android launcher for the AGP 9 sample build. |

## Installation

Rumi is published to Maven Central under the `io.github.udhay-adithya` group. Replace `VERSION` with the release version you want to use.

### Version catalog

```toml
[versions]
rumi = "VERSION"

[libraries]
rumi-core = { module = "io.github.udhay-adithya:rumi-core", version.ref = "rumi" }
rumi-material3 = { module = "io.github.udhay-adithya:rumi-material3", version.ref = "rumi" }
```

```kotlin
commonMain.dependencies {
    implementation(libs.rumi.material3) // includes rumi-core transitively
    // or use only the headless layer:
    // implementation(libs.rumi.core)
}
```

### Direct dependency

```kotlin
commonMain.dependencies {
    implementation("io.github.udhay-adithya:rumi-material3:VERSION")
}
```

Android packages live under `io.github.udhayadithya.rumi.*`. Maven coordinates use the hyphenated GitHub owner group `io.github.udhay-adithya`.

## Quickstart

Wrap your UI in your app's `MaterialTheme`, then add `RumiTheme`. `RumiTheme` preserves the enclosing color scheme, shapes, and typography unless you override them, and seeds Rumi's runtime config.

```kotlin
@Composable
fun AssistantTurn() {
    val listState = rememberMessageListState()
    val messages = listOf(
        ChatMessage(
            id = "u1",
            role = MessageRole.User,
            parts = listOf(MessagePart.Text("Plan a launch checklist.")),
        ),
        ChatMessage(
            id = "a1",
            role = MessageRole.Assistant,
            parts = listOf(
                MessagePart.Reasoning(
                    id = "r1",
                    text = "List the launch gates, then order them by risk.",
                ),
                MessagePart.Text("Here is the **first draft** of the launch checklist."),
            ),
        ),
    )

    MaterialTheme {
        RumiTheme {
            MessageList(
                itemCount = messages.size,
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageBubble(
                        role = message.role,
                        content = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                message.parts.forEach { part ->
                                    when (part) {
                                        is MessagePart.Text -> Text(part.text)
                                        is MessagePart.Reasoning ->
                                            ReasoningAccordion(text = part.text, status = part.status)
                                        else -> Unit
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
```

### Use any Markdown renderer

Text components stay slot-based. Pass whatever composable renders your Markdown:

```kotlin
MessageBubble(
    role = MessageRole.Assistant,
    content = {
        StreamingResponse(isStreaming = message.status == MessageStatus.Streaming) {
            AnyMarkdownComposable(content = part.text, modifier = Modifier.fillMaxWidth())
        }
    },
)
```

### Normalize streaming chunks

`ThinkTagStreamParser` extracts reasoning blocks from raw token streams even when tags are split across chunks. `ChatStreamAccumulator` applies those events to immutable `ChatMessage` snapshots.

```kotlin
val accumulator = remember { ChatStreamAccumulator(messageId = "assistant-1") }
var message by remember { mutableStateOf(accumulator.snapshot()) }

LaunchedEffect(streamId) {
    tokenFlow.collect { chunk ->
        message = accumulator.accept(chunk)
    }
    message = accumulator.complete()
}
```

Any transport can drive this: server-sent events, WebSockets, a local model, or a scripted demo such as the sample app.

### Runtime options

```kotlin
RumiTheme(
    config = RumiConfig(
        animationsEnabled = true,
        hapticsEnabled = true,
    ),
) {
    AssistantTurn()
}
```

`LocalRumiConfig.current.animationsEnabled` disables shimmer, pulse, and cursor motion in core primitives. Material 3 components skip custom infinite animations and haptic ticks when the matching option is disabled.

## Component Catalog

Rumi ships 31 Material 3 components plus theme and config entry points. See [docs/components.md](docs/components.md) for usage notes.

### Conversation and streaming

| Component | What it does |
| --- | --- |
| `MessageList` | Lazy conversation list with follow-latest streaming scroll, unread tracking, and jump-to-latest action. |
| `MessageBubble` | Role-aware message surface with author, timestamp, actions, and content slots. |
| `StreamingResponse` | Marks a response as responding or complete and renders the streaming cursor. |
| `MessageActions` | Copy, retry, like, dislike, and share actions with horizontal scrolling. |
| `TypingIndicator` | Polite live-region pulse dots with configurable label. |
| `SuggestionChips` | Scrollable or wrapping prompt suggestions. |
| `EmptyThread` | Centered empty state with optional suggestions and leading content. |

### Reasoning, tools, sources, and artifacts

| Component | What it does |
| --- | --- |
| `ReasoningAccordion` | Expandable reasoning trace with live, duration, and completed states. |
| `ToolCallCard` | Tool name, input, output, error, status, and duration with expandable details. |
| `SourceList` | Collapsible numbered sources with domain, snippet, and optional click actions. |
| `InlineCitation` | Tappable numbered citation pill with optional source detail. |
| `ArtifactCard` | Generated document, code, or data summary card with optional actions. |

### Human in the loop and status

| Component | What it does |
| --- | --- |
| `ApprovalCard` | Approve, always allow, or deny a pending action, then reflect the resolved decision. |
| `ClarificationCard` | Single or multi-select options plus optional free-text answer and resolved state. |
| `ErrorCard` | Error summary, collapsible details, retry, and dismiss actions. |
| `StreamStatusBanner` | Connected, reconnecting, offline, rate limited, and paused stream states. |

### Plans, context, and prompting

| Component | What it does |
| --- | --- |
| `PlanCard` | Multi-step plan with progress, status labels, expansion, and step actions. |
| `TaskQueue` | Queue of background tasks with status, progress, metadata, and empty state. |
| `ContextMeter` | Accessible token usage meter with normal, warning, and critical levels. |
| `PromptComposer` | Multiline composer with attachments, send, stop, and surrounding slots. |
| `ModelSelector` | Selected model trigger and bottom-sheet model picker with capability labels. |
| `AttachmentChip` | Staged attachment chip with optional remove action. |

### Code, branching, workflow, and voice

| Component | What it does |
| --- | --- |
| `CodeBlock` | Monospace code surface with line numbers, collapse, copy, and custom highlighted content slot. |
| `TerminalBlock` | Dark terminal surface with command, output, status, exit code, and copy. |
| `DiffBlock` | Normalized diff rows for additions, deletions, context, and hunks. |
| `CheckpointDivider` | Checkpoint divider with inline restore and fork actions. |
| `BranchSwitcher` | Previous and next response branch navigation with disabled bounds. |
| `AgentGraph` | Layered workflow graph with accessible nodes, edge drawing, and zoom controls. |
| `VoiceSessionBar` | Voice phase, elapsed time, transcript, waveform accent, and session actions. |
| `VoiceOrb` | Phase-aware animated orb for listening, thinking, speaking, and muted states. |
| `AudioWaveform` | Clamped or synthetic waveform bars with active and inactive semantics. |

### Entry points and primitives

- `RumiTheme` provides runtime config and inherits the host Material 3 theme.
- `RumiConfig`, `LocalRumiConfig`, and `LocalRumiContentColor` control motion, haptics, and unstyled primitive color.
- Core primitives include `rememberShimmerBrush`, `rememberPulseAlpha`, and `StreamingCursor`.

## Sample App

The `:sample` module is a working playground for every component, with scripted streaming simulations that use the same public APIs as a production app.

- **Workbench:** a live agent turn with streamed reasoning, plan updates, a tool call, Markdown streaming, citations, sources, an approval gate, a follow-up stream, an artifact, branch switching, checkpoints, message actions, model selection, attachments, and context usage.
- **Gallery:** isolated interactive examples of every component and all five stream connection states, plus motion and haptics toggles.
- **Workflow:** an animated agent graph with parallel branches, a human review wait state, plan progress, a task queue, and context usage.
- **Voice:** an interactive orb, waveform, and session bar covering idle, listening, thinking, speaking, muted, ended, and error phases.

Run it locally:

```bash
# Desktop
./gradlew :sample:run

# Wasm in a development server
./gradlew :sample:wasmJsBrowserDevelopmentRun

# Production Wasm distribution
./gradlew :sample:wasmJsBrowserDistribution

# Android debug APK
./gradlew :sample:androidApp:assembleDebug
```

The production web build is deployed to GitHub Pages from `main`: [udhay-adithya.github.io/rumi](https://udhay-adithya.github.io/rumi/). See [docs/sample.md](docs/sample.md) for details.

## Architecture at a Glance

```text
:rumi-core
  models      ChatMessage, MessagePart, Source, PlanStep, TaskItem, ApprovalRequest
              ClarificationRequest, Artifact, Checkpoint, ModelOption, ContextUsage
              WorkflowGraph with deterministic layered layout, VoiceSessionStatus
  streaming   ThinkTagStreamParser, ChatStreamAccumulator, TypewriterState
  state       MessageListState, PromptComposerState, RumiConfig
  primitives  Shimmer, pulse, and streaming cursor (Compose foundation, animation, UI only)

:rumi-material3
  theme       RumiTheme
  components  31 self-contained component files with pairing tests
  tests       runComposeUiTest interaction and semantics coverage

:sample
  workbench, gallery, workflow, voice screens
  :sample:androidApp launcher for Android packaging
```

- Dependencies flow in one direction: `sample -> rumi-material3 -> rumi-core`.
- `rumi-core` never depends on Material 3.
- Components receive normalized models and expose slots for icons, content, and actions.
- Animation and haptic behavior can be disabled globally without changing component APIs.
- Read [docs/architecture.md](docs/architecture.md) for the model and streaming design.

## Development

Requirements: JDK 17 or newer (CI uses 21), Android SDK Platform 37.1 for Android targets, Xcode for iOS tasks, and Node for Wasm tests (Gradle downloads its own Node distribution). Chromium is used for Wasm browser tests; the build script discovers a system Chrome/Chromium or Playwright cache automatically, or you can set `CHROME_BIN`.

```bash
./gradlew check                       # tests, lint, Detekt, Android lint, API checks
./gradlew ktlintFormat                # format Kotlin sources and build scripts
./gradlew apiDump                     # refresh ABI dumps after public API changes
./gradlew publishToMavenLocal         # verify Maven publications locally
```

Quality gates run on every pull request:

- Ktlint with the official code style
- Detekt for core, Material 3, sample, and Android app
- Unit tests and Compose UI tests on JVM desktop, WasmJs browser, and iOS simulator
- Android compilation and lint
- Binary compatibility validation against committed API dumps

## Versioning, Changelog, and Releases

Rumi follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html), [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and [Conventional Commits](https://www.conventionalcommits.org/).

- The unreleased line is tracked in [CHANGELOG.md](CHANGELOG.md).
- `feat` commits prepare a minor bump, `fix`, `perf`, and maintenance commits prepare a patch bump, and `!` or `BREAKING CHANGE` prepares a major bump. Before `1.0.0`, breaking changes may land in a minor release.
- A release bumps `VERSION_NAME` in `gradle.properties` and `CHANGELOG.md` in one `chore(release): X.Y.Z` commit, then tags `vX.Y.Z`.
- Pushing a `v*.*.*` tag runs [`.github/workflows/release.yml`](.github/workflows/release.yml), verifies the tag against `VERSION_NAME`, runs checks, signs artifacts, publishes `rumi-core` and `rumi-material3` to Maven Central, and creates a GitHub release.

Maintainer setup and secret names are documented in [docs/releasing.md](docs/releasing.md).

## Documentation

- [Getting started](docs/getting-started.md)
- [Architecture and state model](docs/architecture.md)
- [Component guide](docs/components.md)
- [Theming and accessibility](docs/theming-accessibility.md)
- [Sample app](docs/sample.md)
- [Release process](docs/releasing.md)
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

## License

Rumi is licensed under the [Apache License, Version 2.0](LICENSE).

Copyright 2026 Udhay Adithya J.
