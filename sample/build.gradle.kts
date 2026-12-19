import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

val ciBrowserWithoutSandbox = providers.environmentVariable("CI").isPresent

kotlin {
    android {
        namespace = "io.github.udhayadithya.rumi.sample"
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
            implementation(project(":rumi-core"))
            implementation(project(":rumi-material3"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.animation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.multiplatform.markdown.renderer.m3)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
        }

        getByName("desktopMain") {
            dependencies {
                implementation(libs.kotlinx.coroutines.swing)
            }
        }

        getByName("wasmJsMain") {
            dependencies {
                implementation(libs.kotlinx.browser)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "io.github.udhayadithya.rumi.sample.MainKt"

        nativeDistributions {
            packageName = "RumiSample"
            packageVersion =
                providers
                    .gradleProperty("VERSION_NAME")
                    .get()
                    .substringBefore('-')
                    .substringBefore('+')
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
        }
    }
}

ktlint {
    filter {
        exclude { element -> element.file.path.contains("/build/") }
    }
}

detekt {
    config.setFrom(
        rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"),
        rootProject.layout.projectDirectory.file("config/detekt/detekt-sample.yml"),
    )
    source.setFrom(files("src"))
    buildUponDefaultConfig = true
    parallel = true
    failOnSeverity = dev.detekt.gradle.extensions.FailOnSeverity.Error
}
