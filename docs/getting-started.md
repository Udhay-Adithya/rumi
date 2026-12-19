# Getting Started

Rumi is a Compose Multiplatform component library for agentic interfaces. This guide takes you from dependencies to a working streaming conversation.

## Requirements

- Kotlin `2.5.0` or newer with the Compose compiler plugin applied
- Compose Multiplatform `1.13.0` for the Material 3 module
- JDK 17 or newer for desktop and Android builds (CI uses JDK 21)
- Android SDK Platform `37.1` for Android targets
- Xcode and an iOS simulator runtime for iOS targets
- A Chromium-based browser for WasmJs UI tests

Rumi is designed for Compose Multiplatform. Apps that only use the UI toolkit on Android can consume it as a regular Compose library.

## Add the Dependency

Rumi is published to Maven Central under `io.github.udhay-adithya`. Replace `VERSION` with the release version you want to use.

```toml
[versions]
rumi = "VERSION"

[libraries]
rumi-core = { module = "io.github.udhay-adithya:rumi-core", version.ref = "rumi" }
rumi-material3 = { module = "io.github.udhay-adithya:rumi-material3", version.ref = "rumi" }
```

```kotlin
commonMain.dependencies {
    implementation(libs.rumi.material3)
}
```

`rumi-material3` exposes `rumi-core` transitively. Depend on `rumi-core` alone when you only need normalized models, state holders, streaming utilities, and unstyled primitives.

The library is currently developed as `0.1.0-SNAPSHOT`. Until a release is published, you can build it locally:

```bash
./gradlew publishToMavenLocal
```

## Wrap Your UI

`RumiTheme` preserves the enclosing `MaterialTheme` values unless you pass overrides, then provides `LocalRumiConfig` and `LocalRumiContentColor`.

```kotlin
@Composable
fun App() {
    MaterialTheme {
        RumiTheme(
            config = RumiConfig(
                animationsEnabled = true,
                hapticsEnabled = true,
            ),
        ) {
            ChatScreen()
        }
    }
}
```

`RumiTheme` is optional for components that do not read Rumi configuration, but placing it near the root keeps motion and haptics controllable in one place.

## Build a Conversation

Rumi components are stateless where possible. You own the message list and pass normalized models in.

```kotlin
@Composable
fun ChatScreen() {
    val listState = rememberMessageListState()
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                id = "u1",
                role = MessageRole.User,
                parts = listOf(MessagePart.Text("Draft a launch checklist for a research agent.")),
            ),
            ChatMessage(
                id = "a1",
                role = MessageRole.Assistant,
                parts = listOf(
                    MessagePart.Reasoning(
                        id = "r1",
                        text = "Group the checklist by launch gate, then order by risk.",
                    ),
                    MessagePart.Text("Here is the first draft of the launch checklist."),
                ),
            ),
        )
    }

    MessageList(
        itemCount = messages.size,
        state = listState,
        modifier = Modifier.fillMaxSize(),
    ) {
        items(messages, key = { it.id }) { message ->
            when (message.role) {
                MessageRole.User -> MessageBubble(
                    role = MessageRole.User,
                    content = { Text(message.textContent) },
                )
                else -> MessageBubble(
                    role = MessageRole.Assistant,
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            message.parts.forEach { part ->
                                when (part) {
                                    is MessagePart.Text -> StreamingResponse(isStreaming = false) {
                                        Text(part.text)
                                    }
                                    is MessagePart.Reasoning -> ReasoningAccordion(
                                        text = part.text,
                                        status = part.status,
                                    )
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
```

## Use a Markdown Renderer in Content Slots

Rumi does not build a Markdown parser. Text components take composable content slots, so any renderer that emits Compose UI can be used:

```kotlin
MessageBubble(
    role = MessageRole.Assistant,
    content = {
        StreamingResponse(isStreaming = message.status == MessageStatus.Streaming) {
            Markdown(
                content = message.textContent,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    },
)
```

The sample app uses `multiplatform-markdown-renderer` inside `StreamingResponse` slots. Replace it with your own renderer if you prefer.

## Stream Raw Chunks

`ChatStreamAccumulator` turns raw text chunks into immutable `ChatMessage` snapshots. Blocks wrapped in think tags are split into `MessagePart.Reasoning` parts, while answer text becomes `MessagePart.Text`.

```kotlin
@Composable
fun StreamingTurn(streamId: String, chunks: Flow<String>) {
    val accumulator = remember(streamId) { ChatStreamAccumulator(messageId = "assistant-$streamId") }
    var message by remember(streamId) { mutableStateOf(accumulator.snapshot()) }

    LaunchedEffect(streamId) {
        chunks.collect { chunk ->
            message = accumulator.accept(chunk)
        }
        message = accumulator.complete()
    }

    MessageBubble(
        role = MessageRole.Assistant,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                message.parts.forEach { part ->
                    when (part) {
                        is MessagePart.Text -> StreamingResponse(
                            isStreaming = message.status == MessageStatus.Streaming,
                            content = { Text(part.text) },
                        )
                        is MessagePart.Reasoning -> ReasoningAccordion(
                            text = part.text,
                            status = part.status,
                        )
                        else -> Unit
                    }
                }
            }
        },
    )
}
```

Call `stop()` instead of `complete()` when the user cancels, or feed structured events and build `MessagePart.ToolCall`, `MessagePart.Plan`, and `MessagePart.Approval` values yourself.

## Add the Prompt Composer

```kotlin
val composer = rememberPromptComposerState()

PromptComposer(
    state = composer,
    isStreaming = isStreaming,
    onSend = { submission -> viewModel.send(submission) },
    onStop = { viewModel.stop() },
    onAttachClick = { viewModel.pickAttachment() },
)
```

`PromptComposer` clears the draft through `PromptComposerState.submit()` only when the draft has non-whitespace text. When `isStreaming` is true and `onStop` is provided, the send button becomes a Stop button and the text field is disabled.

## Map Provider Events

Rumi does not ship network or provider clients. Map your backend events into Rumi models:

| Provider event | Rumi model or component |
| --- | --- |
| User prompt | `ChatMessage(role = MessageRole.User, parts = listOf(MessagePart.Text(...)))` |
| Raw text token deltas | `ChatStreamAccumulator.accept(chunk)` |
| Reasoning summary or trace | `MessagePart.Reasoning` and `ReasoningAccordion` |
| Tool start, arguments, result | `MessagePart.ToolCall` and `ToolCallCard` |
| Plan update | `MessagePart.Plan` with `PlanStep` values and `PlanCard` |
| Source or citation | `Source`, `MessagePart.Source`, `SourceList`, `InlineCitation` |
| Human approval request | `MessagePart.Approval` with `ApprovalRequest` and `ApprovalCard` |
| Structured question | `MessagePart.Clarification` with `ClarificationRequest` and `ClarificationCard` |
| Generated file or deliverable | `MessagePart.Artifact` with `Artifact` and `ArtifactCard` |
| Token accounting | `ContextUsage` and `ContextMeter` |
| Workflow nodes and edges | `WorkflowGraph`, `GraphNode`, `GraphEdge`, and `AgentGraph` |
| Voice turn state | `VoiceSessionStatus`, `VoiceSessionBar`, `VoiceOrb`, `AudioWaveform` |

## Run the Sample

```bash
./gradlew :sample:run
./gradlew :sample:wasmJsBrowserDevelopmentRun
./gradlew :sample:androidApp:assembleDebug
```

The sample starts in the Workbench tab with a scripted response that streams reasoning, a plan, a tool call, Markdown text, sources, an artifact, and an approval request. See [sample.md](sample.md) for a full tour.

## Next Steps

- [Architecture and state model](architecture.md)
- [Component guide](components.md)
- [Theming and accessibility](theming-accessibility.md)
- [Sample app](sample.md)
