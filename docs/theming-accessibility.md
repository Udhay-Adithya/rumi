# Theming and Accessibility

Rumi components are designed to look native inside a host app's Material 3 theme and to remain usable with touch, keyboards, screen readers, and reduced motion.

## Theming

### `RumiTheme`

```kotlin
MaterialTheme(colorScheme = appColorScheme) {
    RumiTheme {
        AppContent()
    }
}
```

`RumiTheme` parameters:

| Parameter | Default | Behavior |
| --- | --- | --- |
| `config` | `LocalRumiConfig.current` | Runtime options for motion and haptics |
| `colorScheme` | `MaterialTheme.colorScheme` | Inherits the enclosing Material 3 theme unless overridden |
| `shapes` | `MaterialTheme.shapes` | Inherits the enclosing shapes |
| `typography` | `MaterialTheme.typography` | Inherits the enclosing typography |

Use it inside an existing `MaterialTheme` to preserve brand colors. Use it at the root with explicit values if the app relies on Material defaults.

### Color roles

Components use Material 3 color roles rather than fixed brand colors:

- `primary`, `primaryContainer`, and `onPrimaryContainer` for selected, active, and user-owned surfaces
- `secondaryContainer` and `onSecondaryContainer` for tonal cards and chips
- `tertiaryContainer` for low-risk or positive accents
- `error` and `errorContainer` for failures, critical context levels, high-risk approvals, and destructive states
- `surfaceContainerLow`, `surfaceVariant`, `outlineVariant`, and `onSurfaceVariant` for layered surfaces and borders

`TerminalBlock` intentionally uses a fixed dark terminal palette, and `DiffBlock` blends theme colors with low-alpha red, green, and primary tints. Override surrounding `MaterialTheme` values to tune everything else.

### `RumiConfig`

```kotlin
@Immutable
data class RumiConfig(
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)
```

- `animationsEnabled = false` makes `rememberShimmerBrush` return a static tint, makes `rememberPulseAlpha` return its maximum alpha, freezes `StreamingCursor`, and stops custom infinite animations in Material 3 components. Components still render their complete state.
- `hapticsEnabled = false` suppresses Rumi's optional haptic ticks. Haptics are only requested on primary actions such as send, stop, approve, deny, expand a reasoning trace, copy code, resolve a node, or end a voice session.

The config is provided through `LocalRumiConfig`:

```kotlin
val config = LocalRumiConfig.current
```

Material components that have internal `AnimatedVisibility` transitions use Compose animation APIs and naturally honor the platform's animator duration scale. Pair `RumiConfig(animationsEnabled = false)` with an app-level motion policy when you need a single switch.

### Core-only content color

`LocalRumiContentColor` lets core-only consumers theme unstyled primitives without Material 3. `RumiTheme` seeds it from Material 3's `LocalContentColor`. Material 3 components normally pass explicit theme colors to primitives, so the primitive picks the right color even inside a `Surface`.

```kotlin
CompositionLocalProvider(LocalRumiContentColor provides Color(0xFF334155)) {
    val brush = rememberShimmerBrush()
}
```

### Copy-paste components

Every Material 3 component file includes its private helpers, constants, and Canvas-drawn glyphs. Copying `ApprovalCard.kt`, for example, gives you a complete approval card that needs only `:rumi-core` and Material 3. Shared runtime types such as `ApprovalRequest`, `RumiConfig`, and `LocalHapticFeedback` usage stay explicit and easy to trace.

## Accessibility Contract

### Semantics

| Pattern | Implementation |
| --- | --- |
| Expandable headers | Clickable header with `Role.Button`, visible title, and `stateDescription` of "Expanded" or "Collapsed" |
| Custom clickable cards | Only clickable when a callback exists; otherwise plain content without a button role |
| Selection controls | `ClarificationCard` options expose radio or checkbox semantics; `ModelSelector` rows expose radio selection state |
| Toggles | Gallery-style switches use `toggleable(role = Role.Switch)` with a non-interactive visual `Switch` |
| Streaming status | `StreamingResponse` and `TypingIndicator` expose descriptions and state; `StreamingResponse` uses "Responding"/"Response complete" |
| Live updates | Connection banners, typing dots, branch labels, and status messages use `LiveRegionMode.Polite` |
| Decorative visuals | Canvas glyphs, waveform internals, shimmer layers, and cursors clear semantics so they do not add noise |
| Progress | `ContextMeter` publishes `ProgressBarRangeInfo` and a merged description; `LinearProgressIndicator` is used for plan and task progress |
| Headings | Empty-state and section titles use heading or title semantics appropriate to their component |

### Touch targets

Buttons, chips, list rows with actions, icon-only custom targets, and citation pills keep a minimum 48dp target where the interaction is primary. Compact visuals, such as the citation pill itself, may be smaller while the pressable area remains 48dp.

### Keyboard and focus

All interactive surfaces use Material 3 buttons or Compose clickable/toggleable semantics, so focus traversal, Enter/Space activation, and focus rings follow platform behavior. Text input uses a Material 3 `OutlinedTextField` with `ImeAction.Send` when editing is enabled.

### Motion and haptics

- Streaming indicators animate only while work is active.
- `RumiConfig.animationsEnabled = false` and system reduced-motion settings should both be supported in apps with strict motion policies.
- Haptic ticks are short `LongPress` haptics requested only on confident state changes, and only when `hapticsEnabled` is true. They never replace visible or spoken feedback.
- Do not put meaning only in color. Statuses from `ActivityStatus`, `ContextLevel`, `ApprovalRisk`, and `VoicePhase` always have text labels.

### Markdown content slots

Rumi does not parse Markdown, so the accessibility of rendered text belongs to the renderer passed into `MessageBubble`, `StreamingResponse`, `ReasoningAccordion`, or `CodeBlock` content slots. Check that your Markdown renderer:

- Keeps heading structure readable by screen readers
- Exposes links with meaningful labels
- Does not announce every streaming token through a live region
- Renders code blocks with readable contrast

Rumi's streaming status is announced once at the response container level rather than per token.

### Manual screen reader checklist

Before shipping an app built with Rumi, verify with TalkBack on Android and VoiceOver on iOS:

1. Thread messages read in the intended order and streaming does not repeat entire responses.
2. Approval and clarification actions are reachable and state changes are announced once.
3. Model selection in the bottom sheet exposes the selected model and closes back to the trigger.
4. `ContextMeter` reads title, percent used, remaining tokens, and level in one pass.
5. Code, terminal, and diff blocks remain scrollable with a screen reader or keyboard.
6. Workflow nodes can be focused, activated, and identified by label and status.
7. Voice controls expose Start, Mute or Unmute, End, and Retry only when they are available.

### Localization

User-visible labels are parameters where practical, including approval button labels, empty states, placeholders, status text, titles, and error messages. Some compact defaults such as "Copy", "Retry", "Send", or "Remove" are English. Wrap or fork components when your product needs translated defaults across every surface, or pass localized values into the available label parameters. Code, terminal, and diff surfaces use horizontal scrolling and monospace text; verify your target locales and writing directions in the host app.
