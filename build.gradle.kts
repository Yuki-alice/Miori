import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.DependencyCompatibilityExtension

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.sqldelight) apply false
}

// Compose 1.13.0 provides Skiko 0.156.1. The desktop image tests cover these two older JVM consumers.
if (libs.versions.composeMultiplatform.get() == "1.13.0") {
    val verifiedCoilVersion = libs.versions.coil.get() == "3.6.0"
    val verifiedZoomImageVersion = libs.versions.zoomimage.get() == "1.7.0"

    subprojects {
        pluginManager.withPlugin("org.jetbrains.compose") {
            extensions.getByType<ComposeExtension>().extensions.configure<DependencyCompatibilityExtension> {
                if (verifiedCoilVersion) exclude("io.coil-kt.coil3:coil-core-jvm")
                if (verifiedZoomImageVersion) exclude("io.github.panpf.zoomimage:zoomimage-core-jvm")
            }
        }
    }
}
