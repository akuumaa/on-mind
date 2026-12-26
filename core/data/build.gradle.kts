plugins {
    id("onmind.kmp.library")
    id("onmind.kmp.room")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:api"))
        }
    }
}
