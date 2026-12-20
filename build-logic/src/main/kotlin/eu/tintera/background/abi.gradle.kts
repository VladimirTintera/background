@file:OptIn(ExperimentalAbiValidation::class)

package eu.tintera.background

import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

// Keeps a dump of the module's public ABI in `api/` and fails `check` when the code no longer matches it, so a
// change to the public API shows up in the pull request diff. Applied only by modules users call directly; the rest
// is implementation published alongside them, which consumers get in the same version through `tasks-runtime`.
// After an intended change: `./gradlew updateKotlinAbi`.

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    abiValidation {
        // The iOS dumps can only be built on macOS. Without this, updating the dumps on Linux or Windows would drop
        // them, and the next check on macOS would fail.
        keepLocallyUnsupportedTargets.set(true)

        // Public only so that the other modules of the library can use it; consumers cannot without opting in.
        filters {
            exclude {
                annotatedWith.add("eu.tintera.background.tasks.InternalTasksApi")
            }
        }
    }
}
