import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.binary.compatibility.validator)
    alias(libs.plugins.maven.publish)
}

val ciBrowserWithoutSandbox = providers.environmentVariable("CI").isPresent

kotlin {
    android {
        namespace = "io.github.udhayadithya.rumi.material3"
        compileSdk {
            version =
                release(37) {
                    minorApiLevel = 1
                }
        }
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    wasmJs {
        browser {
            testTask {
                useKarma {
                    if (ciBrowserWithoutSandbox) {
                        useChromeHeadlessNoSandbox()
                    } else {
                        useChromeHeadless()
                    }
                }
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":rumi-core"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.animation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

ktlint {
    filter {
        exclude { element -> element.file.path.contains("/build/") }
    }
}

detekt {
    config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))
    source.setFrom(files("src"))
    buildUponDefaultConfig = true
    parallel = true
    failOnSeverity = dev.detekt.gradle.extensions.FailOnSeverity.Error
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()
    coordinates(
        groupId = project.group.toString(),
        artifactId = "rumi-material3",
    )
    pom {
        name.set("Rumi Material 3")
        description.set("Accessible Material 3 components for agentic interfaces built with Compose Multiplatform.")
        url.set("https://github.com/Udhay-Adithya/rumi")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("Udhay-Adithya")
                name.set("Udhay Adithya")
                url.set("https://github.com/Udhay-Adithya")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/Udhay-Adithya/rumi.git")
            developerConnection.set("scm:git:ssh://git@github.com/Udhay-Adithya/rumi.git")
            url.set("https://github.com/Udhay-Adithya/rumi")
        }
    }
}
