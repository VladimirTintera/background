package eu.tintera.background

import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.plugins.signing.SigningExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import java.util.Properties

plugins {
    id("maven-publish")
    signing
    id("com.gradleup.nmcp")
}

// Published coordinates are eu.tintera.background:<artifact>, with the artifact taken from the project path:
// `:guard` -> `guard`, `:tasks:core:db` -> `tasks-core-db`, `:tasks:koin:koin` -> `tasks-koin`. The project's own
// group stays path-based (see kmp/library.gradle.kts), because module names repeat across the tree.
val publishedGroup = "eu.tintera.background"
val artifactBase = project.path
    .split(":")
    .filter { it.isNotEmpty() }
    .let { segments -> segments.filterIndexed { i, segment -> i == 0 || segment != segments[i - 1] } }
    .joinToString("-")

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun findPropertyOrLocal(name: String): String? =
    project.findProperty(name) as? String
        ?: localProperties.getProperty(name)
        ?: System.getenv(name.uppercase().replace('.', '_'))

// Kotlin names the publications `<project>` and `<project>-<target>`; only the project part is replaced.
fun MavenPublication.useArtifactBase() {
    if (artifactId == project.name || artifactId.startsWith("${project.name}-")) {
        artifactId = artifactBase + artifactId.removePrefix(project.name)
    }
}

// The JVM, JS, Wasm and native target publications get their artifactId after the publication is created, so
// `publications.configureEach` below sees it too early. The target's own hook runs at the right time.
pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
    configure<KotlinMultiplatformExtension> {
        targets.configureEach {
            mavenPublication { useArtifactBase() }
        }
    }
}

configure<PublishingExtension> {
    publications.withType<MavenPublication>().configureEach {
        groupId = publishedGroup
        useArtifactBase()

        // Maven Central requires a javadoc JAR but does not look inside. An empty one per publication keeps the
        // release small, which matters under the Central Portal's monthly file limit for the namespace.
        val javadocJar = tasks.register("${name}JavadocJar", Jar::class.java) {
            description = "Empty javadoc JAR required by Maven Central for publication '${this@configureEach.name}'."
            archiveClassifier.set("javadoc")
            archiveBaseName.set("${project.name}-${this@configureEach.name}")
        }
        artifact(javadocJar)

        pom {
            name.set(artifactBase)
            description.set("Background (Kotlin Multiplatform background work) - $artifactBase")
            url.set("https://github.com/VladimirTintera/background")
            licenses {
                license {
                    name.set("The Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
            developers {
                developer {
                    id.set("vtintera")
                    name.set("Vladimír Tintěra")
                    email.set("vladimir.tintera@gmail.com")
                }
            }
            scm {
                connection.set("scm:git:git://github.com/VladimirTintera/background.git")
                developerConnection.set("scm:git:ssh://github.com/VladimirTintera/background.git")
                url.set("https://github.com/VladimirTintera/background")
            }
        }
    }

    repositories {
        maven {
            name = "localRepo"
            url = rootProject.layout.buildDirectory.dir("local-repo").get().asFile.toURI()
        }
    }
}

configure<SigningExtension> {
    val signingKey = findPropertyOrLocal("signing.key")
    val hasSigningKey = !signingKey.isNullOrEmpty()

    if (hasSigningKey) {
        val keyId = findPropertyOrLocal("signing.keyId")
        val password = findPropertyOrLocal("signing.password")
        if (!keyId.isNullOrEmpty()) {
            useInMemoryPgpKeys(keyId, signingKey, password)
        } else {
            useInMemoryPgpKeys(signingKey, password)
        }
        sign(extensions.getByType<PublishingExtension>().publications)
    }

    // Required only when a key is present and the build publishes to Maven Central (CI); local builds and
    // composite consumers build without a key.
    isRequired = hasSigningKey && gradle.startParameter.taskNames.any {
        it.contains("CentralPortal", ignoreCase = true) || it.contains("mavenCentral", ignoreCase = true)
    }
}
