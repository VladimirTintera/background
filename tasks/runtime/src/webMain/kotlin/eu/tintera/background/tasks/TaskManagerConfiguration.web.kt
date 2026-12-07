package eu.tintera.background.tasks

import androidx.sqlite.SQLiteDriver
import eu.tintera.background.guard.ExecutionEnvironment
import eu.tintera.background.tasks.runtime.DEFAULT_WARMUP_TIMEOUT
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * @param sqLiteDriver the database driver, typically `WebWorkerSQLiteDriver` over a Web Worker running
 * SQLite WebAssembly. It is required because the worker belongs to the application: where the database lives
 * (OPFS, memory) and how the worker is bundled are its decisions, as with Room on the web. The demo's
 * `shared/worker` is a worker that keeps the database in OPFS.
 */
actual class TaskManagerConfiguration(
    val sqLiteDriver: SQLiteDriver,
    val maxConcurrentTasks: Int = 10,
    actual val executionContextReleaseDebounce: Duration = 1.5.seconds,
    actual val executionEnvironment: ExecutionEnvironment? = null,
    actual val databaseName: String = "",
    actual val databaseDirectory: String? = null,
    actual val allowDestructiveMigration: Boolean = false,
    actual val registryWarmupTimeout: Duration = DEFAULT_WARMUP_TIMEOUT,
)