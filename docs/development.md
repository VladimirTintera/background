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

## Public API

The modules users call directly (`guard`, `tasks:api`, `tasks:compat`, `tasks:runtime`, `tasks:koin:*`,
`tasks:serialization:*`) apply the `eu.tintera.background.abi` convention plugin. It keeps a dump of the module's
public ABI in its `api/` directory (`jvm/`, `android/` and one `.klib.api` for iOS and the web) and `check` fails
when the code no longer matches the dump. The other modules are implementation published alongside them, which
consumers get in the same version through `tasks-runtime`; declarations marked `@InternalTasksApi` are left out of
the dumps as well.

After an intended change to the public API, update the dumps and commit them with the change:

```bash
./gradlew updateKotlinAbi
```

The dumps can be updated on any OS (the iOS ones are cross-compiled). The diff of the `.api` files is the change to
the API, so it is what a reviewer reads to judge compatibility:

- **Only added lines**: compatible, any label.
- **A removed or changed line**: a declaration that code compiled against the previous version may still call.
  That includes adding a parameter to a constructor or function, even with a default value: the old signature,
  `copy` of a data class included, disappears. The `Release notes label` check then requires the `breaking`
  label. Either keep the old declaration (`@Deprecated(level = DeprecationLevel.HIDDEN)`), or accept the break and
  release a new minor version (major after 1.0).

The labels decide the version (`version=auto` in the Release workflow): before 1.0, a release with a `breaking`
pull request raises the minor version and any other release the patch version; from 1.0, `breaking` raises the
major version, `enhancement` the minor version and anything else the patch version.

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

Releases are made by the **Release** workflow (`.github/workflows/release.yml`), started by hand from the Actions
tab or with

```bash
gh workflow run release.yml -f version=auto -f dry_run=true
```

The version exists only there: `gradle.properties` keeps `0.0.0-SNAPSHOT` for local builds, so no pull request
bumps it before or after a release.

1. Check the [Usage Center](https://central.sonatype.com/publishing/usage) for the monthly file limit (see below).
2. Run the workflow on `main` with `dry_run` (the default). It works out the version and lists the pull requests
   merged since the previous release with their labels in the run summary. Nothing is published.
3. Run it again without `dry_run`. On the head of `main` at that moment it runs `check`, signs and uploads
   everything to the Central Portal as one deployment, published automatically after validation. Once the upload is
   accepted, it creates the tag `vX.Y.Z` on that commit and the GitHub Release with generated notes (see below). A
   failed run leaves neither a tag nor a release behind.

`version` is `auto` or an explicit `X.Y.Z`. `auto` follows the labels of the pull requests since the previous
release (see [Public API](#public-api)); an explicit version that differs from it is released with a warning.

The publishing job runs in the `release` environment. Moving the secrets below from the repository into that
environment, limited to `main`, keeps them out of reach of every other workflow.

The workflow needs these secrets: `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD` (a Central Portal user
token), `SIGNING_KEY` (ASCII-armored private key), `SIGNING_KEY_ID` and `SIGNING_PASSWORD`.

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
