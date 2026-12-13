import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.0.21"
    kotlin("multiplatform") version "2.0.21" apply false
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "com.swara.desktop"
version = "1.0.1"

javafx {
    version = "21.0.5"
    modules("javafx.media")
}

dependencies {
    implementation(project(":core-model"))
    implementation(project(":core-lyrics"))
    implementation(project(":core-domain"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.1")
    implementation("org.json:json:20240303")
    implementation("com.github.kwhat:jnativehook:2.2.2")
    implementation("org.jflac:jflac-codec:1.5.2")
    implementation("com.google.zxing:core:3.5.3")

    // Dynamic Theme, Glassmorphism, Lottie, Image Caching & Audio Metadata
    implementation("com.materialkolor:material-kolor:2.0.2")
    implementation("dev.chrisbanes.haze:haze:1.1.1")
    implementation("io.github.alexzhirkevich:compottie:2.0.0-rc02")
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.0.4")
    implementation("net.jthink:jaudiotagger:3.0.1")
}

compose.desktop {
    application {
        mainClass = "com.swara.desktop.MainKt"
        jvmArgs += listOf("-Xmx512m", "-XX:+UseG1GC")
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Dmg, TargetFormat.AppImage, TargetFormat.Deb)
            modules("java.sql", "java.naming", "jdk.unsupported", "java.desktop", "jdk.crypto.ec")
            packageName = "Swara"
            packageVersion = "1.0.1"
            description = "Swara Desktop Music Player"
            vendor = "Swara"
            windows {
                menuGroup = "Swara"
                upgradeUuid = "8f4b2a19-7d3c-4f8e-9c12-6a4b5d8e9012"
                iconFile.set(project.file("src/main/resources/icons/swara.ico"))
            }
            macOS {
                bundleID = "com.swara.desktop"
                iconFile.set(project.file("src/main/resources/icons/swara.icns"))
            }
            linux {
                packageName = "swara-desktop"
                debMaintainer = "swara@swaramusic.github.io"
                iconFile.set(project.file("src/main/resources/icons/swara.png"))
            }
        }
    }
}
