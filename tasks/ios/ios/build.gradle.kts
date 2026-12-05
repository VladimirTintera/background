plugins {
    id("eu.tintera.background.kmp.library")
    id("eu.tintera.background.publish")
}
kotlin {

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        iosMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.koin.core)
            implementation(projects.tasks.engine.engine)
            implementation(projects.tasks.engine.db)
        }
    }
}