# Sample App

The `:sample` module is a multiplatform playground built with the public Rumi APIs. It runs on desktop JVM, WasmJs, and Android from shared Compose UI code.

## Running the Sample

```bash
# Desktop window
./gradlew :sample:run

# Wasm development server
./gradlew :sample:wasmJsBrowserDevelopmentRun

# Production Wasm bundle in sample/build/dist/wasmJs/productionExecutable
./gradlew :sample:wasmJsBrowserDistribution

# Android debug APK
./gradlew :sample:androidApp:assembleDebug
```

The Android launcher lives in `sample/androidApp` because AGP 9 requires `com.android.application` and the Kotlin Multiplatform library plugin to live in separate modules. The launcher contains only `MainActivity`, the manifest, and launch themes.

## Screens

### Workbench

The default tab runs a live scripted agent response using the same model and state APIs available to apps:

1. The prompt appears as a `MessageBubble` from the user.
2. Reasoning streams into `ReasoningAccordion` with a live status and pulsing indicator.
3. A `PlanCard` appears and advances steps as work proceeds.
4. A `ToolCallCard` moves from running to completed with input and output.
5. Markdown streams through `StreamingResponse` using `multiplatform-markdown-renderer` inside a content slot.
6. A brief disconnect shows `StreamStatusBanner` in `Reconnecting` and then `Connected`.
7. Sources arrive as `InlineCitation` pills and a collapsible `SourceList`. Tapping a citation or source opens a Material 3 bottom sheet with source details.
8. An `ArtifactCard` summarizes the generated brief.
9. An `ApprovalCard` pauses the script. Approve, Always allow, or Deny resolves the card and continues with a different follow-up stream.
10. After completion, `CheckpointDivider`, `BranchSwitcher` (Detailed and Concise), and `MessageActions` appear.
11. `ModelSelector`, a context percentage, and `PromptComposer` stay docked at the bottom. The composer supports send, stop, simulated stream, sample attachments, and removal.

The Workbench owns its state in `WorkbenchController`, which streams scripted tokens with coroutine delays. The controller records partial content when Stop is pressed and marks in-flight tool calls or plan steps as cancelled.

### Gallery

The Gallery tab presents components in isolation with interactive state:

- Motion and haptics switches wired to `RumiTheme(config = ...)`
- `TypingIndicator`, `SuggestionChips`, and `MessageActions`
- `ApprovalCard` and `ClarificationCard` with reset controls
- `ErrorCard` with retry and reset
- All five `StreamStatusBanner` states
- Tappable `PlanCard` steps and `TaskQueue` rows
- Normal, warning, and critical `ContextMeter` examples
- `InlineCitation`, `SourceList`, `ArtifactCard`, removable `AttachmentChip` items
- `CodeBlock`, `TerminalBlock`, and `DiffBlock`
- `CheckpointDivider`, `BranchSwitcher`, and `ModelSelector`
- Standalone `PromptComposer` with simulated streaming and Stop behavior

### Workflow

The Workflow tab animates a six-node graph through completion:

- `Intake` feeds parallel `Research` and `Source audit` branches.
- Both branches join at `Synthesize`.
- `Synthesize` feeds `Draft brief`, then `Human review`, which waits for a person before completing.
- `AgentGraph` shows zoom controls, active edges, and node status colors.
- Tapping a node or matching task shows its current status.
- Pause, Resume, Run again, and Reset control the simulation.
- The screen also shows a synced `PlanCard`, `TaskQueue`, and `ContextMeter`.

### Voice

The Voice tab drives `VoiceOrb`, `AudioWaveform`, and `VoiceSessionBar` through session phases:

- Ready with Start session
- Listening, Thinking, and Speaking, with elapsed time and level-driven orb and waveform
- Muted with an Unmute action
- Ended with Start session
- Error with Retry and an error message

Tap the orb to cycle through the main phases, or use the horizontally scrollable state buttons.

## Layout and Navigation

The root app uses `BoxWithConstraints` and switches at 760dp:

- Compact widths use a Material 3 `NavigationBar` with four destinations.
- Expanded widths use a `NavigationRail`.
- The top bar shows the app name, subtitle, and a theme toggle.
- The sample uses custom light and dark color schemes to demonstrate that components adapt to the host `MaterialTheme`.
- The Workbench controller lives at the root, so a streaming response continues while you visit another tab.

## Markdown Slot Integration

`sample/build.gradle.kts` adds `multiplatform-markdown-renderer-m3` only to the sample module. The library itself has no Markdown dependency. In `WorkbenchScreen.kt`, each `MessagePart.Text` renders through:

```kotlin
Markdown(
    content = part.text,
    modifier = Modifier.fillMaxWidth(),
)
```

inside the `StreamingResponse` content slot. This demonstrates how any Compose Markdown renderer plugs into Rumi's text surfaces.

## Web Build and GitHub Pages

The Wasm entry point calls `ComposeViewport(document.body!!) { App() }`. A static `sample/src/wasmJsMain/resources/index.html` provides:

- A mobile viewport with viewport-fit cover
- Zero body margin and hidden overflow
- Light and dark background colors that match the app's initial theme
- The `sample.js` script tag

`./gradlew :sample:wasmJsBrowserDistribution` writes the deployable site, including hashed Wasm files and `index.html`, to:

```text
sample/build/dist/wasmJs/productionExecutable
```

The CI workflow builds this directory on `main` and deploys it with GitHub Pages actions. Enable deployment once in the repository settings by selecting **GitHub Actions** as the Pages source. The deployed site uses relative asset URLs, so it works under `https://udhay-adithya.github.io/rumi/`.

## Testing the Sample

`AppTest.kt` runs with `runComposeUiTest` on desktop JVM and in the Wasm browser:

- Brand and all four destinations are present.
- Gallery navigation renders the component gallery.
- The theme toggle changes the visible light or dark label.
- Workflow and Voice destinations render their primary content.

The browser test task discovers Chrome from `CHROME_BIN`, standard installation paths, or the Playwright cache. To run a manual smoke test of the production bundle:

```bash
python3 -m http.server 8765 --directory sample/build/dist/wasmJs/productionExecutable
```

Open `http://127.0.0.1:8765/` in a browser with WebGL and WasmGC enabled.
