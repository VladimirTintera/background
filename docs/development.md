# Development Guide

This guide describes how to set up, build, test, and run the **Background** KMP project.

---

## Prerequisites

To compile and run the project, ensure your environment meets the following requirements:
* **JDK**: Gradle runs on JDK 25 (`gradle/gradle-daemon-jvm.properties`); the toolchain resolver downloads it if
  it is missing. The libraries compile for a JDK 11 toolchain.
* **Android SDK**: compile SDK 37, minimum SDK 26 (`gradle/libs.versions.toml`).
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

---

## Room / KSP Code Generation

The project uses **Room for Kotlin Multiplatform** (version in `gradle/libs.versions.toml`) and KSP for schema compilation and DAO implementation generation.
- The generated code is compiled automatically when running any build or test target.
- If you change any entity in [db](../tasks/db), compile or clean-build the project to regenerate the database bindings:
  ```bash
  ./gradlew :tasks:db:kspCommonMainKotlinMetadata
  ```
