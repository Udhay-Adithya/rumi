import java.io.File
import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.binary.compatibility.validator) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.maven.publish) apply false
}

allprojects {
    group = providers.gradleProperty("GROUP_ID").get()
    version = providers.gradleProperty("VERSION_NAME").get()
}

subprojects {
    val chromeFromEnvironment = providers.environmentVariable("CHROME_BIN")
    tasks.withType<KotlinJsTest>().configureEach {
        val chromeBinary = chromeFromEnvironment.orNull?.takeIf { File(it).isFile } ?: findInstalledChrome()
        if (chromeBinary != null) {
            environment["CHROME_BIN"] = chromeBinary
        }
    }
}

fun findInstalledChrome(): String? {
    val home = System.getProperty("user.home")
    val directCandidates = listOf(
        "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
        "/Applications/Chromium.app/Contents/MacOS/Chromium",
        "/usr/bin/google-chrome",
        "/usr/bin/google-chrome-stable",
        "/usr/bin/chromium",
        "/usr/bin/chromium-browser",
    )
    directCandidates.firstOrNull { File(it).isFile }?.let { return it }

    val cacheRoots = listOf(
        File(home, "Library/Caches/ms-playwright"),
        File(home, ".cache/ms-playwright"),
        File(home, "AppData/Local/ms-playwright"),
    )
    val executableNames = setOf(
        "Google Chrome for Testing",
        "chrome",
        "Chromium",
        "chrome-headless-shell",
        "headless_shell",
    )
    for (root in cacheRoots) {
        if (!root.isDirectory) continue
        val match = root.listFiles()
            .orEmpty()
            .filter { it.isDirectory && it.name.startsWith("chromium") }
            .sortedBy { it.name }
            .asSequence()
            .flatMap { it.walkTopDown().maxDepth(8) }
            .firstOrNull { it.isFile && it.name in executableNames && it.canExecute() }
        if (match != null) return match.absolutePath
    }
    return null
}
