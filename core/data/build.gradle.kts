plugins {
    id("onmind.kmp.library")
    id("onmind.kmp.room")
    // :core:api exposes Compose types (ImageVector, @Composable), so Compose/Skiko end up on
    // this module's runtime classpath. The Compose plugin provides the Skiko runtime required
    // by the wasmJs browser tests (otherwise: "Can't resolve './skiko.mjs'").
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:api"))
            // CoreDatabase extends RoomDatabase and is part of this module's public API,
            // so consumers (the composition root in :shared) need Room on their classpath.
            api(libs.androidx.room3.runtime)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
            implementation(libs.androidx.testExt.junit)
            implementation(libs.junit)
        }
    }
}
