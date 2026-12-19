# Release Process

Rumi uses Semantic Versioning, Keep a Changelog, and Conventional Commits. Releases are explicit events: ordinary feature and fix commits never bump the version.

## Version Policy

Versions use `MAJOR.MINOR.PATCH`, optionally followed by SemVer pre-release or build metadata such as `1.4.0-beta.1`.

While the project is below `1.0.0`:

- `feat` commits prepare a minor bump.
- `fix`, `perf`, and maintenance commits prepare a patch bump.
- `!` or `BREAKING CHANGE` commits may land in a minor bump because the API is still unstable.

From `1.0.0` onward, any breaking change requires a major bump.

To derive the next version, inspect commits since the previous tag:

```bash
git log --oneline v0.1.0..HEAD
```

A release commit is separate from feature work. It updates every version reference in one commit:

- `VERSION_NAME` in `gradle.properties`
- The `Unreleased` section and version links in `CHANGELOG.md`
- Any documentation that names the current development version

For example:

```bash
# Choose the bump from the commit history, then edit files
# gradle.properties: VERSION_NAME=0.1.0
# CHANGELOG.md: move Unreleased entries under [0.1.0] with the release date

git add gradle.properties CHANGELOG.md
git commit -m "chore(release): 0.1.0"
git tag v0.1.0
git push origin main --follow-tags
```

The tag must be `v` followed by exactly the value of `VERSION_NAME`. Pre-release tags must use SemVer pre-release syntax, for example `v0.2.0-beta.1` with `VERSION_NAME=0.2.0-beta.1`.

## Maven Central Setup

The `rumi-core` and `rumi-material3` libraries publish through the Sonatype Central Portal using the Vanniktech Maven Publish plugin.

### Namespace

The Maven group is `io.github.udhay-adithya`. Confirm this namespace in the Central Portal for the `Udhay-Adithya` GitHub account before the first release.

### Repository secrets

Add these secrets in GitHub under **Settings > Secrets and variables > Actions**:

| Secret | Purpose |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME` | Central Portal user token username |
| `MAVEN_CENTRAL_PASSWORD` | Central Portal user token password |
| `SIGNING_IN_MEMORY_KEY` | ASCII-armored PGP private key, with newlines removed as required by Gradle signing |
| `SIGNING_IN_MEMORY_KEY_PASSWORD` | Passphrase for the PGP key |

The release workflow maps secrets to the Gradle properties the plugin expects:

- `ORG_GRADLE_PROJECT_mavenCentralUsername`
- `ORG_GRADLE_PROJECT_mavenCentralPassword`
- `ORG_GRADLE_PROJECT_signingInMemoryKey`
- `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword`

If your key needs an explicit key id, add `ORG_GRADLE_PROJECT_signingInMemoryKeyId` in the workflow and a matching secret.

Signing is required for non-SNAPSHOT versions. Local development uses `0.1.0-SNAPSHOT`, so signing tasks are skipped unless signing properties are present.

### POM metadata

POM metadata is declared in `rumi-core/build.gradle.kts` and `rumi-material3/build.gradle.kts`:

- Project name and description
- Apache License 2.0
- Developer `Udhay-Adithya`
- SCM URLs for `https://github.com/Udhay-Adithya/rumi`

Keep those blocks in sync if repository ownership or contact details change.

## Release Workflow

`.github/workflows/release.yml` runs when a `v*.*.*` tag is pushed:

1. Checks out the repository with full history.
2. Sets up JDK 21 and Gradle.
3. Verifies that the tag equals `v` plus `VERSION_NAME` and rejects `SNAPSHOT` versions.
4. Installs Chromium for Wasm browser tests.
5. Runs `check`, then `publishAndReleaseToMavenCentral` for both library modules.
6. Creates a GitHub release with generated release notes and marks tags containing `-` as pre-releases.

`publishAndReleaseToMavenCentral` uploads the staging deployment, waits for validation, and releases it automatically. If publishing fails, fix the issue with a new commit and tag; do not move a published tag.

## Local Publishing Check

Before tagging, verify the publications and POMs locally:

```bash
./gradlew publishToMavenLocal
```

Inspect the output under:

```text
~/.m2/repository/io/github/udhay-adithya/rumi-core/
~/.m2/repository/io/github/udhay-adithya/rumi-material3/
~/.m2/repository/io/github/udhay-adithya/rumi-core-android/
~/.m2/repository/io/github/udhay-adithya/rumi-material3-android/
```

Both libraries publish these variants:

- Kotlin Multiplatform metadata
- Android library (`.aar`)
- Desktop JVM
- `iosArm64`
- `iosSimulatorArm64`
- WasmJs

## GitHub Pages

The sample site is deployed by `.github/workflows/ci.yml`:

1. `verify` runs `check` with Chromium available for Wasm tests.
2. `pages-build` runs on `main` after verification succeeds and builds `:sample:wasmJsBrowserDistribution`.
3. The production directory `sample/build/dist/wasmJs/productionExecutable` is uploaded as the Pages artifact.
4. `pages-deploy` publishes it to the `github-pages` environment.

Repository setup:

1. Open **Settings > Pages**.
2. Set **Source** to **GitHub Actions**.
3. Ensure the default branch is `main`.
4. Run the `ci` workflow on `main` or push a commit to deploy.

The deployed URL is `https://udhay-adithya.github.io/rumi/`.

## Changelog Rules

- Every user-visible feature, fix, performance change, deprecation, removal, or security change adds an entry under `## [Unreleased]`.
- Group entries under `Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`, or `Security`.
- Write entries for library users, not maintainers. Name the affected component or API and the behavior it enables.
- During a release commit, move the entries under the new version heading and add the release date: `## [0.1.0] - 2026-12-20`.
- Do not rewrite entries for a version that has already been tagged.
