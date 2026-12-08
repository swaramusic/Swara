pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            content {
                includeGroup("com.github.TeamNewPipe")
            }
        }
    }
}

rootProject.name = "swara-desktop"

include(":core-model", ":core-lyrics", ":core-domain")
project(":core-model").projectDir = file("../../packages/kmp/core-model")
project(":core-lyrics").projectDir = file("../../packages/kmp/core-lyrics")
project(":core-domain").projectDir = file("../../packages/kmp/core-domain")
