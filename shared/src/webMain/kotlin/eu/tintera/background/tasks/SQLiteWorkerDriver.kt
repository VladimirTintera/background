package eu.tintera.background.tasks

import androidx.sqlite.driver.web.WebWorkerSQLiteDriver

/**
 * Task database driver over the demo's SQLite WebAssembly worker (`shared/worker`, an npm package bundled by
 * webpack). The library takes the driver from the application, so an application picks its own worker.
 */
expect fun sqliteWorkerDriver(): WebWorkerSQLiteDriver
