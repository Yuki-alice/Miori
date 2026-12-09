import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.aboutLibraries)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvmToolchain(21)
    jvm("desktop")

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(projects.shared)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.miuix.ui)
                implementation(libs.miuix.window)
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.kotlinx.serialization.json)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.miori.desktop.MainKt"
        if (System.getProperty("os.name").startsWith("Linux")) {
            jvmArgs += listOf(
                "--add-opens=java.desktop/sun.awt=ALL-UNNAMED",
                "--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED",
                "--add-opens=java.desktop/java.awt=ALL-UNNAMED",
            )
        }
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "Miori"
            packageVersion = libs.versions.appDesktop.get()
        }
    }
}


aboutLibraries {
    offlineMode.set(true)
    collect {
        // Use the exact runtime configuration, not the plugin's compile/runtime variant union.
        all.set(true)
        configPath.set(rootProject.layout.projectDirectory.dir("gradle/about-libraries/config"))
        filterVariants.add("desktopRuntimeClasspath")
        includeTestVariants.set(false)
        includePlatform.set(false)
    }
    // Keep the exact platform POM so the offline scanner can read its publisher and license.
    library { mergePlatformArtifacts.set(false) }
    export {
        outputFile.set(rootProject.layout.projectDirectory.file("gradle/about-libraries/snapshots/desktop.json"))
    }
}
