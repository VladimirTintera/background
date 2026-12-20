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

## Examples

The examples upload photos. `PhotoApi` and `NetworkException` stand for the application's own code. Payloads
are serialized with kotlinx.serialization, so the application needs the serialization Gradle plugin.

### Write a task handler

A handler receives its input, may report progress while it runs, and returns a result. Input, output and
progress are all stored in the database, so a task survives the process being killed.

```kotlin
@Serializable
data class UploadInput(val photoId: String)

@Serializable
data class UploadProgress(val sentBytes: Long, val totalBytes: Long)

@Serializable
data class UploadResult(val remoteUrl: String)

class UploadPhotoHandler(
    private val api: PhotoApi,
) : TaskHandler<UploadInput, UploadResult, UploadProgress> {

    override suspend fun TaskScope<UploadInput, UploadProgress>.run(): TaskResult<UploadResult> {
        val url = try {
            api.upload(data.photoId) { sent, total ->
                setProgress(UploadProgress(sentBytes = sent, totalBytes = total))
            }
        } catch (e: NetworkException) {
            // Retry follows the request's backoff criteria.
            return if (retryCount < 5) TaskResult.retry() else TaskResult.failure()
        }
        return TaskResult.success(UploadResult(remoteUrl = url))
    }
}
```

Handlers without output or progress can implement `InputTaskHandler<Input>`, and handlers with no data at all
can implement `SimpleTaskHandler`.

### Register handlers and initialize

Every handler is registered under an identifier, which is what gets stored with the task. Keep it stable:
renaming the class is fine, changing the identifier orphans the tasks already in the database. When the
payload classes change, raise `currentVersion` and pass `migrations` (see the demo app's
[koinApp.kt](shared/src/commonMain/kotlin/eu/tintera/background/tasks/koinApp.kt)).

With Koin (`tasks-koin-json`):

```kotlin
val tasksModule = module {
    single { TaskManagerConfiguration(context = androidContext()) } // per platform, see below
    taskManagerBootstrapper()

    taskHandler(identifier = "photo-upload") {
        factoryOf(::UploadPhotoHandler)
    }
}

// Application.onCreate on Android, didFinishLaunchingWithOptions on iOS, main() on desktop.
Tasks.registry.registering {
    startKoin {
        androidContext(this@App)
        modules(tasksModule)
    }
}
```

Without Koin (`tasks-runtime` and `tasks-serialization-json`):

```kotlin
Tasks.registry.registering {
    Tasks.registry.register<UploadInput, UploadResult, UploadProgress>(identifier = "photo-upload") {
        UploadPhotoHandler(api)
    }
}
TasksInitializer.initialize(TaskManagerConfiguration(context = applicationContext))
```

`registering { }` tells the library when registration is done. The system may start a task before the
application has registered its handlers, and inside the block the library waits for them instead of failing
(see [Initialization](docs/architecture.md#5-runtime--bootstrap)).

The configuration is platform specific:

```kotlin
// Android
TaskManagerConfiguration(context = applicationContext)

// iOS: list both identifiers in Info.plist under BGTaskSchedulerPermittedIdentifiers and enable
// the "fetch" and "processing" UIBackgroundModes. Initialize before didFinishLaunchingWithOptions returns.
TaskManagerConfiguration(
    bgProcessingTaskIdentifier = "com.example.app.BgProcessingTask",
    appRefreshTaskIdentifier = "com.example.app.AppRefreshTask",
)

// Desktop (JVM): the database goes to the platform's application data directory.
TaskManagerConfiguration(appName = "MyApp")

// Web: the application brings the database driver, as with Room on the web. androidx.sqlite's
// WebWorkerSQLiteDriver runs SQLite WebAssembly in a Web Worker the application bundles itself;
// shared/worker in the demo is one that keeps the database in OPFS.
TaskManagerConfiguration(
    sqLiteDriver = WebWorkerSQLiteDriver(Worker(js("""new URL("my-sqlite-worker/worker.js", import.meta.url)"""))),
)
```

### Enqueue tasks

```kotlin
val taskManager = Tasks.taskManager

fun uploadRequest(photoId: String) = taskRequest<UploadPhotoHandler, UploadInput>(
    identifier = "photo-upload",
    data = UploadInput(photoId = photoId),
    constraints = Constraints.NETWORK_REQUIRED,
    tags = tags { label("uploads") },
    backoffCriteria = BackoffCriteria(BackoffPolicy.Exponential, delay = 30.seconds),
)

// A one-off task. The returned id is used to observe or cancel it.
val id: Uuid = taskManager.enqueueTask(uploadRequest("42"))

// At most one task with this name. Keep ignores the new request while one is unfinished;
// Replace cancels the old one; Append runs the new one after it.
taskManager.enqueueUniqueTask(
    task = uploadRequest("42"),
    uniqueName = "upload-42",
    existingTaskPolicy = ExistingTaskPolicy.Keep,
)

// A periodic task.
taskManager.enqueuePeriodicUniqueTask(
    task = taskRequest<SyncHandler, Unit>(identifier = "sync", data = Unit),
    repeatInterval = 6.hours,
)

// Constraints other than the two shortcuts are built. The top level means the same on every platform; what
// exists on one platform only has its own section, set from common code and ignored on the other platforms.
// Here a task for a server inside a closed network (no internet behind the Wi-Fi): Android would otherwise wait
// for a network it has validated as reaching the internet, which never comes.
taskRequest<SyncHandler, Unit>(
    identifier = "on-premise-sync",
    data = Unit,
    constraints = constraints {
        requiresNetwork = true
        android { allowsUnvalidatedNetwork = true }
    },
)
```

Tasks can be chained. Tasks in a list run in parallel, and the next step starts once all of them have
succeeded. It can read their outputs:

```kotlin
taskManager.enqueueContinuation(
    listOf(uploadRequest("1"), uploadRequest("2"), uploadRequest("3")) then
        taskRequest<CreateAlbumHandler, AlbumInput>(identifier = "create-album", data = AlbumInput("Trip"))
)

class CreateAlbumHandler(
    private val api: PhotoApi,
) : TaskHandler<AlbumInput, Unit, Unit> {

    override suspend fun TaskScope<AlbumInput, Unit>.run(): TaskResult<Unit> {
        val urls = parentOutputsOfType<UploadResult>().map { it.remoteUrl }
        api.createAlbum(data.name, urls)
        return TaskResult.success(Unit)
    }
}
```

### Observe state, progress and results

Everything about a task is a `Flow<TaskInfo>`, so a UI can simply collect it:

```kotlin
taskManager.taskInfoById(id).collect { info ->
    when (info?.state) {
        State.Enqueued -> showWaiting()                 // waiting for its delay, constraints or a retry
        State.Blocked -> showWaiting()                  // waiting for its parents in a chain
        State.Running -> info.progressAs<UploadProgress>()?.let { showProgress(it.sentBytes, it.totalBytes) }
        State.Succeeded -> showDone(info.outputAs<UploadResult>()?.remoteUrl)
        State.Failed, State.Cancelled -> showFailed()
        null -> Unit                                    // unknown id, or the result was already cleaned up
    }
}
```

`TaskInfo` also carries `runAttemptCount`, `nextScheduledTime`, `tags` and timestamps. Results are kept for
at least `keepResultsForAtLeast` (24 hours by default).

Lists of tasks are observed by tag, or with a query. Values within one criterion are alternatives, criteria
are combined:

```kotlin
val uploads: Flow<List<TaskInfo>> = taskManager.taskInfosByTag("uploads")

val activeUploads: Flow<List<TaskInfo>> = taskManager.taskInfos {
    addTags("uploads")
    addStates(State.Enqueued, State.Blocked, State.Running)
}
```

To react to every task in one place, for logging or analytics, implement `TaskLifecycleObserver` and pass it
to `TasksInitializer.initialize(taskLifecycleObservers = …)`, or with Koin bind it with
`factoryOf(::UploadLogger) bind TaskLifecycleObserver::class`.

### Cancel tasks

```kotlin
taskManager.cancelTaskById(id)
taskManager.cancelTasksByTag("uploads")
```

A running handler is cancelled as a coroutine, so `finally` blocks and cancellable calls behave as usual.

### Keep an operation alive with guard

For work that only needs to finish while the app is alive, such as saving a draft when the user leaves the
screen, skip the task manager and use guard directly. In the foreground this costs nothing. If the app goes
to the background halfway through, guard keeps it running for as long as the OS allows, and cancels the
block cleanly when that time is up.

```kotlin
viewModelScope.launch {
    Tasks.executionEnvironment {
        repository.saveDraft(draft)
    }
}
```

Without the task manager, create the environment with `ExecutionEnvironmentFactory.create(...)` from the
`guard` module.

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
