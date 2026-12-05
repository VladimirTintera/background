# Background

Kotlin Multiplatform libraries for background work on Android, iOS, Web and Desktop (JVM).

The repository holds two libraries that build on each other:

* **[guard](guard)** — gets the most out of what the operating system allows. Every OS permission to run
  (a `WakeLock`, a foreground service, `beginBackgroundTask`, a BGTask window…) is a token, and guard
  multiplexes them so concurrent work shares one session and hands over between foreground and background
  without a gap. It persists nothing and can be used on its own.
* **[tasks](tasks)** — a task manager (work manager) on top of guard: persistence, scheduling, constraints,
  retries and payload versioning, so the work eventually happens even across process restarts.

Use **tasks** when the work has to survive the process (uploads, synchronization). Use **guard** directly for
application-initiated operations that only need to finish while the app is alive. The
[Architecture Guide](docs/architecture.md#which-one-to-reach-for) explains the difference in detail.

---

## Documentation

* **[Architecture Guide](docs/architecture.md)**: conventions, the philosophy behind guard and tasks, core
  concepts and the module map.
* **[Development Guide](docs/development.md)**: building, running the tests and starting the demo apps.

---

## Using it

Releases are published to Maven Central as `eu.tintera.background:<module>`, where the module name follows the
project path: `guard`, `tasks-runtime`, `tasks-koin`, `tasks-koin-json`, `tasks-serialization-protobuf`, … Versions
are listed on the [releases page](https://github.com/VladimirTintera/background/releases).

```kotlin
// build.gradle.kts
dependencies {
    implementation("eu.tintera.background:tasks-runtime:<version>")
    implementation("eu.tintera.background:tasks-koin-json:<version>")
}
```

To work against unreleased changes, include this repository as a
[composite build](https://docs.gradle.org/current/userguide/composite_builds.html), for example as a git
submodule, and map the modules you need:

```kotlin
// settings.gradle.kts
includeBuild("external/background") {
    dependencySubstitution {
        substitute(module("eu.tintera.background:tasks-runtime")).using(project(":tasks:runtime"))
        substitute(module("eu.tintera.background:tasks-koin")).using(project(":tasks:koin:koin"))
    }
}
```

The demo apps are left out automatically when the build is included, so the consumer does not configure
Compose or the web toolchains it does not need. The included build has to use the same Android Gradle
Plugin version as the consumer.

---

## Project Structure

* **Low-level execution**:
  * [guard](guard): platform lock & token multiplexer (WakeLocks, background execution tasks).

* **Task manager core & engine**:
  * [api](tasks/api): public library contracts, configuration interfaces, and serialization formats.
  * [core](tasks/core/core): business logic, task migration, evaluation core, and repository interfaces.
  * [engine](tasks/engine/engine): task processing, dispatching, and constraint evaluation (network, delay, parents).
  * [runtime](tasks/runtime): library bootstrapper and lifecycle hooks.
  * [di](tasks/di): internal dependency injection wrapper (Koin).
  * [compat](tasks/compat): compatibility layer for untyped, map-shaped payloads.

* **Storage & DB**:
  * [db](tasks/db): SQLite Room KMP schema & DAOs.
  * [core-db](tasks/core/db) & [engine-db](tasks/engine/db): Room DB adapter implementations for repositories.

* **Platform modules**:
  * [android](tasks/android/android) / [android-db](tasks/android/db): Android WorkManager integration.
  * [ios](tasks/ios/ios) / [ios-db](tasks/ios/db): iOS BGTaskScheduler integrations.
  * [web](tasks/web): SQLite WebAssembly worker database driver.

* **Integrations**:
  * [koin](tasks/koin): Koin helpers for registering task handlers, with JSON, Protobuf and compat variants.
  * [serialization](tasks/serialization): payload serializers (JSON, Protobuf, compat).

* **Demo app**:
  * [shared](shared): shared Compose Multiplatform UI logic and test handlers.
  * `androidApp`, `desktopApp`, `iosApp`, `webApp`: platform-specific application wrappers.

---

## License

Copyright 2026 Vladimír Tintěra

Licensed under the [Apache License, Version 2.0](LICENSE).
