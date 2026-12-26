import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    id("onmind.kmp.library")
    id("com.google.devtools.ksp")
    id("androidx.room3")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

kotlin {
    sourceSets {
        androidMain.dependencies {
            implementation(libs.findLibrary("androidx-sqlite-bundled").get())
        }
        commonMain.dependencies {
            implementation(libs.findLibrary("androidx-room3-runtime").get())
        }
    }
}

dependencies {
    val roomCompiler = libs.findLibrary("androidx-room3-compiler").get()
    add("kspAndroid", roomCompiler)
    add("kspJs", roomCompiler)
    add("kspWasmJs", roomCompiler)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}
