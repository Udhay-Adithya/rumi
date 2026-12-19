# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Apache License 2.0 and repository hygiene configuration.
- Multiplatform build targeting Android, iOS, JVM desktop, and WasmJs on Kotlin 2.5 and Compose Multiplatform 1.13.
- Ktlint, Detekt, ABI validation, and Maven Central publication configuration.
- `RumiConfig` and `RumiTheme` runtime configuration entry points with unit and Compose UI tests.
- Multiplatform sample shell for Android, desktop, and web.
- Provider-agnostic conversation, reasoning, tool call, source, plan, approval, clarification, artifact, checkpoint, prompt, model, graph, and voice models.
- Think-tag stream parser and accumulator with chunk-boundary-safe reasoning extraction.
- Typewriter, message-list follow, and graph layout utilities with deterministic tests.
- Unstyled shimmer, pulse, and streaming cursor primitives that respect `RumiConfig` motion settings.
- `PromptComposerState` for draft text, attachment staging, and submissions.
- `RumiTheme` seeds core content color from the host Material 3 `LocalContentColor`.
- Conversation components: `MessageList`, `MessageBubble`, `StreamingResponse`, `MessageActions`, `TypingIndicator`, `SuggestionChips`, and `EmptyThread`.
- Reasoning and tool components: `ReasoningAccordion` and `ToolCallCard`.
- Source and artifact components: `SourceList`, `InlineCitation`, and `ArtifactCard`.
- Human-in-the-loop and status components: `ApprovalCard`, `ClarificationCard`, `ErrorCard`, and `StreamStatusBanner`.
- Planning and context components: `PlanCard`, `TaskQueue`, and `ContextMeter`.
- Prompting components: `PromptComposer`, `ModelSelector`, and `AttachmentChip`.
- Code and terminal components: `CodeBlock`, `TerminalBlock`, and `DiffBlock`.
- Branching components: `CheckpointDivider` and `BranchSwitcher`.
- Workflow graph component: `AgentGraph` with layered layout, zoom controls, and accessible node actions.
- Voice components: `VoiceSessionBar`, `VoiceOrb`, and `AudioWaveform`.
- Interactive multiplatform sample with live streaming Workbench, component gallery, workflow graph, and voice session screens.
- Static HTML shell with mobile viewport and color-scheme background for the web sample.
- Sample-specific Detekt overrides for declarative Compose UI style.
- GitHub Actions CI workflow with JVM, Android, Wasm, and iOS verification, test report uploads, and GitHub Pages deployment for the Wasm sample.
- Tag-driven release workflow for signed Maven Central publishing and GitHub releases.
- README, getting started, architecture, component, theming and accessibility, sample, release, and contributing documentation.

### Changed

- Fill in the Apache 2.0 copyright notice for 2026 Udhay Adithya J.

### Fixed

- Type `MessagePart.Source.source` and `MessagePart.Artifact.artifact` as the normalized core models instead of the part classes.
- Return an immutable attachment snapshot from `PromptComposerState` so equality behaves consistently on every platform.
- Keep `MessageList` anchored to the newest content when a streaming item grows beyond the viewport or gains trailing slots.
- Preserve spacing between streamed tokens in the sample Workbench simulation.
- Use a no-sandbox ChromeHeadless launcher for Wasm browser tests when `CI` is set, so Linux runners without user namespaces can launch the test browser.
