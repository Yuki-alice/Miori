import java.io.File
import org.gradle.process.CommandLineArgumentProvider
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.DependencyCompatibilityExtension

plugins {
    base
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

val uiLintCli by configurations.creating {
    isCanBeConsumed = false
}
val uiLintRules by configurations.creating {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    uiLintCli(variantOf(libs.detekt.cli) { classifier("all") }) {
        isTransitive = false
    }
    uiLintRules(project(":quality:ui-rules"))
}

val uiSources = listOf("androidApp", "desktopApp", "shared", "core/ui", "feature/browse", "feature/comic", "feature/novel")
    .flatMap { module ->
        listOf("main", "androidMain", "commonMain", "desktopMain", "jvmMain").mapNotNull { sourceSet ->
            layout.projectDirectory.dir("$module/src/$sourceSet/kotlin").asFile.takeIf { it.isDirectory }
        }
    }
val uiLintConfig = layout.projectDirectory.file("quality/ui-lint.yml")

val uiLint by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Warns about hardcoded values in Compose UI sources."
    classpath = uiLintCli
    mainClass = "dev.detekt.cli.Main"
    inputs.files(uiSources)
    inputs.file(uiLintConfig)
    inputs.files(uiLintRules)
    argumentProviders += CommandLineArgumentProvider {
        listOf(
            "--input", uiSources.joinToString(File.pathSeparator),
            "--plugins", uiLintRules.singleFile.absolutePath,
            "--config", uiLintConfig.asFile.absolutePath,
            "--disable-default-rulesets",
            "--fail-on-severity", "Error",
        )
    }
}

tasks.check {
    dependsOn(uiLint)
}
