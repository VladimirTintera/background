# Development Guide

This guide describes how to set up, build, test, and run the **Background** KMP project.

---

## Prerequisites

To compile and run the project, ensure your environment meets the following requirements:
* **JDK**: Gradle runs on JDK 25 (`gradle/gradle-daemon-jvm.properties`); the toolchain resolver downloads it if
  it is missing. The libraries compile for a JDK 11 toolchain.
* **Android SDK**: compile SDK 37 for the libraries and 37.2 for the demo apps (Compose needs it), minimum SDK 26
  (`gradle/libs.versions.toml`).
* **iOS Development**: Xcode (required for building the iOS target).

---

## Common Build Commands

You can run these commands from the root directory using the Gradle wrapper:

### 1. Cleaning and building
- **Clean project:**
  ```bash
  ./gradlew clean
  ```
- **Full compilation & verification (without running target apps):**
  ```bash
  ./gradlew check
  ```
- **Compile Kotlin sources:**
  ```bash
  ./gradlew compileKotlin
  ```

### 2. Running the demo apps

The demo apps are defined in individual platform-specific modules:

* **Desktop Application (JVM):**
  ```bash
  ./gradlew :desktopApp:run
  ```
* **Web Application (Kotlin/Wasm):** (Recommended, faster)
  ```bash
  ./gradlew :webApp:wasmJsBrowserDevelopmentRun
  ```
* **Web Application (Kotlin/JS):** (Legacy support)
  ```bash
  ./gradlew :webApp:jsBrowserDevelopmentRun
  ```
* **Android Application:**
  To build a debug APK:
  ```bash
  ./gradlew :androidApp:assembleDebug
  ```
* **iOS Application:**
  Open the `/iosApp` directory in Xcode and run the project from there.

---

## Testing

Testing is modularized. You can run all tests or focus on specific modules:

### 1. Run all unit tests
```bash
./gradlew test
```

### 2. Run tests for a specific module
* **Guard:**
  ```bash
  ./gradlew :guard:jvmTest
  ```
* **Core:**
  ```bash
  ./gradlew :tasks:core:core:jvmTest
  ```
* **Engine:**
  ```bash
  ./gradlew :tasks:engine:engine:jvmTest
  ```
* **Database (`db`):**
  ```bash
  ./gradlew :tasks:db:jvmTest
  ```
* **Shared (demo logic):**
  ```bash
  ./gradlew :shared:jvmTest
  ```

### 3. Continuous integration

`.github/workflows/ci.yml` runs `./gradlew check` on every pull request and every push to `main`, on a
GitHub-hosted macOS runner: the iOS targets need Kotlin/Native on macOS, and it is the same check the release runs,
so a change that would stop a release fails on its pull request. A pull request from a first-time contributor
waits until a maintainer approves the run. When the check fails, the test reports are attached to the run as the
`test-reports` artifact.

---

## Room / KSP Code Generation

The project uses **Room for Kotlin Multiplatform** (version in `gradle/libs.versions.toml`) and KSP for schema compilation and DAO implementation generation.
- The generated code is compiled automatically when running any build or test target.
- If you change any entity in [db](../tasks/db), compile or clean-build the project to regenerate the database bindings:
  ```bash
  ./gradlew :tasks:db:kspCommonMainKotlinMetadata
  ```

---

## Publishing

Every library module applies the `eu.tintera.background.publish` convention plugin and is listed under
`nmcpAggregation` in the root `build.gradle.kts`. A new library module needs both, otherwise its dependents are
published with a dependency nobody can resolve.

Published coordinates are `eu.tintera.background:<path>`, e.g. `:tasks:core:db` → `tasks-core-db`. They differ
from the projects' own Gradle groups on purpose (see `kmp/library.gradle.kts`).

### Trying it locally

```bash
./gradlew publishAllPublicationsToLocalRepoRepository
```

writes unsigned artifacts to `build/local-repo`, which a consumer can use as `maven("<path>/build/local-repo")`.

### Releasing

`main` accepts changes only through pull requests with green checks (a ruleset without exceptions), so the
version changes go through pull requests too.

1. Set `version=X.Y.Z` in `gradle.properties` in a pull request labelled `internal` (“Prepare release vX.Y.Z”),
   merge it and pull `main`.
2. Run `scripts/release.sh` on `main`. It checks that local `main` is exactly `origin/main` and that the version is
   not a snapshot, runs `check` and, after confirmation, pushes the tag `vX.Y.Z`. It pushes no commits.
3. The tag starts `.github/workflows/publish.yml`, which tests, signs and uploads everything to the Central
   Portal as one deployment, published automatically after validation. Once the upload is accepted, it creates
   the GitHub Release with generated notes (see below).
4. Set the next `-SNAPSHOT` version in another pull request labelled `internal`.

The workflow needs these repository secrets: `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD` (a Central
Portal user token), `SIGNING_KEY` (ASCII-armored private key), `SIGNING_KEY_ID` and `SIGNING_PASSWORD`.

### Release notes

The GitHub Release lists the pull requests merged since the previous release. The PR title is the line in the
notes, and the PR's label picks the section (`.github/release.yml`):

| Label | Section |
|---|---|
| `breaking` | ⚠️ Breaking changes |
| `enhancement` | New features |
| `bug` | Fixes |
| `dependencies` | Dependencies |
| `internal` | left out (tests, CI, docs, refactoring) |

So write PR titles for someone who uses the library, and give every PR one of these labels. The
`Release notes label` check fails a PR without one. A title or label can still be fixed after merging, as long as
the release has not been created yet.

### Monthly file limit

The Central Portal limits how many files an organization publishes per calendar month, counted across all its
namespaces (`eu.tintera` also covers other libraries) and including signatures and checksums. One release of
this repository is about 720 artifacts, 1,440 checksums and 720 signatures — roughly 2,900 files. Check the
[Usage Center](https://central.sonatype.com/publishing/usage) before releasing. The build already leaves out
every optional file (SHA-256/512 checksums, checksums of signatures, javadoc content).
