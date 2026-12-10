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
    }
}

rootProject.name = "swara-ios-kmp"

include(":core-model", ":core-lyrics", ":core-domain", ":swara-shared")
project(":core-model").projectDir = file("../../../packages/kmp/core-model")
project(":core-lyrics").projectDir = file("../../../packages/kmp/core-lyrics")
project(":core-domain").projectDir = file("../../../packages/kmp/core-domain")
project(":swara-shared").projectDir = file("../../../packages/kmp/swara-shared")
