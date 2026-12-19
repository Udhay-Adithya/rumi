# Contributing to Rumi

Thanks for helping improve Rumi. The project values small, reviewable changes, original designs, deterministic tests, and clear public documentation.

## Ground Rules

- Keep `rumi-core` free of Material dependencies and provider SDKs.
- Keep `rumi-material3` components in self-contained files with their private helpers, so each component can be copied into an app.
- Do not add a Markdown parser to the library. Use content slots.
- All APIs, names, copy, and visuals must be original. Do not copy code, assets, or visual designs from other projects.
- Never include secrets, credentials, or generated build output in commits.
- Use plain ASCII punctuation in source, comments, docs, and commit messages. Do not use em dashes or en dashes. Use three dots instead of a single ellipsis character.

## Branches and Commits

- Work on a branch and open a pull request. Do not push directly to `main`.
- Follow Conventional Commits strictly:

```text
<type>(<optional scope>): <subject>
```

- Use lowercase types and subjects, including identifiers. Allowed types are `feat`, `fix`, `refactor`, `perf`, `docs`, `test`, `build`, `ci`, `chore`, `style`, and `revert`.
- Write the subject in the imperative mood, without a trailing period, and keep it under 72 characters.
- One logical change per commit. Keep formatting, refactoring, and behavior changes in separate commits where possible.
- Put `!` before the colon for a breaking change, for example `feat(api)!: drop legacy message ids`, and explain the migration in the commit body.
- Do not add co-author or tool attribution trailers. Commits are authored by the contributor alone.
- Update `CHANGELOG.md` under `Unreleased` in the same pull request as the change.
- Do not bump `VERSION_NAME` or create release tags in feature pull requests. Releases are separate `chore(release): X.Y.Z` commits; see [docs/releasing.md](docs/releasing.md).

## Development Setup

- JDK 17 or newer (CI uses JDK 21)
- Android SDK Platform `37.1`
- Xcode for iOS simulator tests
- Node is downloaded by the Gradle Kotlin/Wasm plugin
- Chromium for Wasm tests. Set `CHROME_BIN` if it is not in a standard location or a Playwright cache.
- Create `local.properties` with `sdk.dir=...` when `ANDROID_HOME` is not set

Useful commands:

```bash
./gradlew check                         # full verification
./gradlew :rumi-core:desktopTest        # fast core unit and UI tests
./gradlew :rumi-material3:desktopTest   # Material 3 UI tests
./gradlew :sample:desktopTest           # sample UI tests
./gradlew :rumi-core:detekt             # Detekt for core
./gradlew :rumi-material3:ktlintCheck   # Ktlint for Material 3
./gradlew ktlintFormat                  # format code
./gradlew apiDump                       # update ABI dumps after public API changes
./gradlew apiCheck                      # verify ABI dumps
./gradlew publishToMavenLocal           # verify publications locally
```

## Code Style

- Follow `.editorconfig` and the Ktlint official style: 4 spaces, max line length 120, trailing commas.
- Use explicit `public` visibility on public APIs and KDoc on public classes, functions, and properties.
- Prefer small composables and helper functions. Detekt complexity, function count, and length rules are enforced for library modules.
- Sample screens use `config/detekt/detekt-sample.yml`, which disables `MagicNumber`, `LongMethod`, `CyclomaticComplexMethod`, and `TooManyFunctions` for declarative Compose UI. Correctness and naming rules remain active.
- Comments should explain the code, not the change. Avoid comments that narrate an edit or address a reviewer.
- User-facing strings in public APIs should be overridable parameters where practical.

## Component Requirements

Every new Material 3 component must include:

1. One self-contained `.kt` file in `rumi-material3/src/commonMain/kotlin/io/github/udhayadithya/rumi/material3/`.
2. KDoc describing behavior, slots, and accessibility semantics.
3. A paired test file in `rumi-material3/src/commonTest/kotlin/io/github/udhayadithya/rumi/material3/`.
4. UI tests using `runComposeUiTest` from `androidx.compose.ui.test.v2` that cover rendering, interaction callbacks, disabled or resolved states, and key accessibility semantics.
5. Minimum 48dp touch targets for interactive controls.
6. Behavior that respects `LocalRumiConfig.current.animationsEnabled` and `hapticsEnabled` where relevant.
7. No imports of other Rumi Material 3 components. A component should be copy-pasteable without pulling in sibling files.
8. Visuals that work in light and dark themes using Material 3 color roles. Decorative Canvas content must clear semantics; meaningful visuals need descriptions.

Core additions must include deterministic unit tests and, when they involve Compose UI or snapshot state, `runComposeUiTest` coverage. Every state holder, parser, layout helper, and model rule needs tests for normal, boundary, and invalid input where applicable.

## Test Expectations

- Common tests run on desktop JVM, WasmJs browser, and iOS simulator. Avoid platform-specific assumptions.
- Use `waitForIdle()` or `runOnIdle` for state assertions. Do not assert intermediate animation values.
- Prefer accessible labels, roles, and semantics over test tags. Use test tags when text or descriptions would be ambiguous.
- Keep tests deterministic. Inject clocks or call `TypewriterState.advance()` directly instead of waiting on real time.
- UI tests must not depend on host clipboard contents or real haptic hardware. Assert callbacks and rendered state instead.

## Public API and Binary Compatibility

- Public API changes require an intentional `apiDump` update. Commit the resulting files under `rumi-core/api/desktop/` or `rumi-material3/api/desktop/`.
- Prefer additive changes. If a breaking change is unavoidable before `1.0.0`, mark the commit with `!` and document the migration in `CHANGELOG.md`.
- Keep dependency directions intact: no Material dependency in core and no SDK-specific types in public models.

## Documentation

- Public README and `docs/` content are written for someone who has just found the repository. Explain what the library does, how to use it, and how to verify changes.
- Do not include session notes, decision logs from private conversations, or progress reports in tracked files.
- Update the component catalog and relevant guides when adding or renaming a component or public API.
- Add an entry to `CHANGELOG.md` under the appropriate heading.

## Pull Request Checklist

- [ ] The change is focused and commits follow Conventional Commits.
- [ ] `./gradlew check` passes locally.
- [ ] New public APIs have KDoc, tests, and updated API dumps.
- [ ] New components are self-contained and paired with UI tests.
- [ ] `CHANGELOG.md` is updated under `Unreleased`.
- [ ] No secrets, generated output, or unrelated files are staged.
- [ ] Accessibility semantics and 48dp touch targets were considered.
- [ ] Documentation and sample scenarios are updated when behavior changes.
