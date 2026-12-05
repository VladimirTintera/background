import java.util.Properties

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.koin.compiler) apply false
    alias(libs.plugins.nmcp.aggregation)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun findPropertyOrLocal(name: String): String? =
    project.findProperty(name) as? String
        ?: localProperties.getProperty(name)
        ?: System.getenv(name.uppercase().replace('.', '_'))

nmcpAggregation {
    // Module names repeat across the tree (`db`, `compat`, `json`…). The colliding projects have distinct groups
    // (kmp/library.gradle.kts), which is what Gradle and nmcp need to tell them apart.
    allowDuplicateProjectNames.set(true)
    centralPortal {
        username.set(findPropertyOrLocal("mavenCentralUsername"))
        password.set(findPropertyOrLocal("mavenCentralPassword"))
        publishingType.set("AUTOMATIC")
        publicationName.set("Background v${project.version}")
    }
}

// Every module with the eu.tintera.background.publish plugin. A module missing here is not uploaded, and a
// consumer of a module that depends on it fails to resolve.
dependencies {
    nmcpAggregation(projects.guard)
    nmcpAggregation(projects.tasks.api)
    nmcpAggregation(projects.tasks.compat)
    nmcpAggregation(projects.tasks.core.core)
    nmcpAggregation(projects.tasks.core.db)
    nmcpAggregation(projects.tasks.db)
    nmcpAggregation(projects.tasks.di)
    nmcpAggregation(projects.tasks.engine.engine)
    nmcpAggregation(projects.tasks.engine.db)
    nmcpAggregation(projects.tasks.runtime)
    nmcpAggregation(projects.tasks.android.android)
    nmcpAggregation(projects.tasks.android.db)
    nmcpAggregation(projects.tasks.ios.ios)
    nmcpAggregation(projects.tasks.ios.db)
    nmcpAggregation(projects.tasks.web)
    nmcpAggregation(projects.tasks.koin.koin)
    nmcpAggregation(projects.tasks.koin.json)
    nmcpAggregation(projects.tasks.koin.protobuf)
    nmcpAggregation(projects.tasks.koin.compat)
    nmcpAggregation(projects.tasks.serialization.json)
    nmcpAggregation(projects.tasks.serialization.protobuf)
    nmcpAggregation(projects.tasks.serialization.compat)
}

