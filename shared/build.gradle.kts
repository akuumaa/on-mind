import java.io.File
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room3)
}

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
       namespace = "com.onmind.app.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            //sql driver for android
            implementation(libs.androidx.sqlite.bundled)
        }
        commonMain.dependencies {
            api(project(":core:api"))
            implementation(project(":core:ui"))
            implementation(project(":core:data"))
            implementation(project(":feature:sample"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.room3.runtime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        jsMain.dependencies {
            implementation(libs.wrappers.browser)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
            implementation(libs.androidx.testExt.junit)
            implementation(libs.junit)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
    add("kspAndroid", libs.androidx.room3.compiler)
    add("kspJs", libs.androidx.room3.compiler)
    add("kspWasmJs", libs.androidx.room3.compiler)
}

//room json export
room3 {
    schemaDirectory("$projectDir/schemas")
}