plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

android {
    namespace = "io.github.udhayadithya.rumi.sample.android"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        applicationId = "io.github.udhayadithya.rumi.sample"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = providers.gradleProperty("VERSION_NAME").get().substringBefore('-')
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":sample"))
    implementation(libs.androidx.activity.compose)
}

ktlint {
    filter {
        exclude { element -> element.file.path.contains("/build/") }
    }
}

detekt {
    config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    parallel = true
    failOnSeverity = dev.detekt.gradle.extensions.FailOnSeverity.Error
}
