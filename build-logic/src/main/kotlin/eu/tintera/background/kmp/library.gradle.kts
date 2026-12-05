package eu.tintera.background.kmp

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

// Group from the module's parent path, e.g. `:tasks:core:db` -> `eu.tintera.background.tasks.core`.
//
// A single group for every module is not possible: names repeat across the tree (five `db`, three `compat`,
// two `json` and `protobuf`), and Gradle treats projects with the same group and name as the same module,
// so `:tasks:koin:compat` would resolve itself instead of `:tasks:compat`. Published coordinates are set
// separately and can differ from these. The version comes from `gradle.properties`.
group = (listOf("eu.tintera.background") + project.path.split(":").filter { it.isNotEmpty() }.dropLast(1))
    .joinToString(".")

kotlin {
    jvmToolchain(11)

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexpect-actual-classes"
        )
        optIn.addAll(
            "kotlin.uuid.ExperimentalUuidApi"
        )
    }
}
