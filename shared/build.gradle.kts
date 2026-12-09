plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "com.miori.shared"
        buildToolsVersion = libs.versions.androidBuildTools.get()
        compileSdk {
            version = release(libs.versions.androidCompileSdk.get().toInt()) {
                minorApiLevel = libs.versions.androidCompileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.androidMinSdk.get().toInt()
        androidResources {
            enable = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.database)
            api(projects.core.storage)
            api(projects.core.network)
            api(projects.core.image)
            api(projects.core.webview)
            api(projects.core.ui)
            api(projects.feature.comic)
            api(projects.feature.browse)
            api(projects.feature.novel)
            implementation(projects.plugin.engine)

            implementation(libs.aboutLibraries.core)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.miuix.ui)
            implementation(libs.miuix.preference)
            implementation(libs.miuix.icons.symbol)
            implementation(libs.miuix.nav)
            implementation(libs.coil.compose)
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.filekit.dialogs.compose)

            implementation(libs.jetbrains.lifecycle.viewmodel)
            implementation(libs.jetbrains.lifecycle.runtime.compose)
            implementation(libs.compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.okio)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.sqldelight.runtime)
        }
        getByName("desktopTest").dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.sqldelight.android.driver)
                implementation(libs.androidx.test.runner)
                implementation(libs.androidx.activity.compose)
            }
        }
    }
}

// Compose Resources supports one input directory per source set; stage version and licenses together.
fun stageAboutResources(sourceSet: String, version: Provider<String>, snapshot: RegularFile) = run {
    val resources = layout.buildDirectory.dir("generated/about/$sourceSet")
    val stage = tasks.register("stage${sourceSet.replaceFirstChar(Char::uppercaseChar)}AboutResources") {
        inputs.property("appVersion", version)
        inputs.file(snapshot)
        outputs.dir(resources)
        doLast {
            val inventory = groovy.json.JsonSlurper().parse(snapshot.asFile) as Map<*, *>
            val libraries = inventory["libraries"] as? List<*>
            val licenses = inventory["licenses"] as? Map<*, *>
            check(!libraries.isNullOrEmpty() && !licenses.isNullOrEmpty()) {
                "Empty AboutLibraries snapshot: ${snapshot.asFile.name}. Run the app's exportLibraryDefinitions task."
            }

            val files = resources.get().dir("files").asFile.also { it.mkdirs() }
            snapshot.asFile.copyTo(files.resolve("aboutlibraries.json"), overwrite = true)
            files.resolve("about-version.txt").writeText(version.get())
        }
    }
    stage.map { resources.get() }
}

val snapshots = rootProject.layout.projectDirectory.dir("gradle/about-libraries/snapshots")
val androidAboutResources = stageAboutResources("androidMain", libs.versions.appAndroid, snapshots.file("android.json"))
val desktopAboutResources = stageAboutResources("desktopMain", libs.versions.appDesktop, snapshots.file("desktop.json"))

compose.resources {
    packageOfResClass = "com.miori.shared.resources"
    customDirectory("androidMain", androidAboutResources)
    customDirectory("desktopMain", desktopAboutResources)
}
