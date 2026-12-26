import java.io.File
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun hasExecutableOnPath(names: List<String>): Boolean {
    val pathDirs = providers.environmentVariable("PATH").orNull
        ?.split(File.pathSeparatorChar)
        ?.filter { it.isNotBlank() }
        ?: return false
    return pathDirs.any { dir ->
        names.any { name ->
            val candidate = File(dir, name)
            candidate.isFile && candidate.canExecute()
        }
    }
}

val hasChrome = !providers.environmentVariable("CHROME_BIN").orNull.isNullOrBlank() ||
    hasExecutableOnPath(listOf("google-chrome", "google-chrome-stable", "chromium", "chromium-browser", "chrome.exe")) ||
    File("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome").isFile ||
    File("C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe").isFile ||
    File("C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe").isFile

val hasFirefox = !providers.environmentVariable("FIREFOX_BIN").orNull.isNullOrBlank() ||
    hasExecutableOnPath(listOf("firefox", "firefox-esr", "firefox.exe")) ||
    File("/Applications/Firefox.app/Contents/MacOS/firefox").isFile ||
    File("C:\\Program Files\\Mozilla Firefox\\firefox.exe").isFile

val useFirefoxFallback = !hasChrome && hasFirefox

val derivedNamespace = "com.onmind.app" + project.path
    .split(":")
    .filter { it.isNotBlank() }
    .joinToString(prefix = ".", separator = ".") { segment ->
        segment.replace("-", "_").lowercase()
    }

kotlin {
    js {
        browser {
            testTask {
                useKarma {
                    if (useFirefoxFallback) useFirefoxHeadless() else useChromeHeadless()
                }
            }
        }
        binaries.executable()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            testTask {
                useKarma {
                    if (useFirefoxFallback) useFirefoxHeadless() else useChromeHeadless()
                }
            }
        }
        binaries.executable()
    }
    android {
        namespace = derivedNamespace
        compileSdk = libs.findVersion("android-compileSdk").get().requiredVersion.toInt()
        minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
    sourceSets {
        commonTest.dependencies {
            implementation(libs.findLibrary("kotlin-test").get())
        }
    }
}
