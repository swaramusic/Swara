import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    kotlin("multiplatform")
}

kotlin {
    val xcf = XCFramework("SwaraShared")
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
        iosX64(),
    ).forEach { target ->
        target.binaries.framework {
            baseName = "SwaraShared"
            isStatic = true
            export(project(":core-model"))
            export(project(":core-domain"))
            export(project(":core-lyrics"))
            xcf.add(this)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core-model"))
            api(project(":core-domain"))
            api(project(":core-lyrics"))
        }
    }
}
