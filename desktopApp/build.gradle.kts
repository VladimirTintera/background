import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
}

kotlin {
    dependencies {
        // Compose publishes one artifact with the binaries of every desktop OS; packaging drops the others.
        implementation(libs.compose.ui)
        implementation(libs.kotlinx.coroutines.swing)
        implementation(projects.shared)
        implementation(libs.koin.core)
    }
}

compose.desktop {
    application {
        mainClass = "eu.tintera.tasks.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "eu.tintera.background.tasks"
            packageVersion = "1.0.0"
        }
    }
}