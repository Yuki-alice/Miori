plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.aboutLibraries)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.miori.android"
    buildToolsVersion = libs.versions.androidBuildTools.get()
    compileSdk {
        version = release(libs.versions.androidCompileSdk.get().toInt()) {
            minorApiLevel = libs.versions.androidCompileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.miori.app"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        versionCode = 1
        versionName = libs.versions.appAndroid.get()
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.filekit.dialogs)
}


aboutLibraries {
    offlineMode.set(true)
    collect {
        // Use the exact runtime configuration, not the plugin's compile/runtime variant union.
        all.set(true)
        configPath.set(rootProject.layout.projectDirectory.dir("gradle/about-libraries/config"))
        filterVariants.add("releaseRuntimeClasspath")
        includeTestVariants.set(false)
        includePlatform.set(false)
    }
    // Keep the exact platform POM so the offline scanner can read its publisher and license.
    library { mergePlatformArtifacts.set(false) }
    export {
        outputFile.set(rootProject.layout.projectDirectory.file("gradle/about-libraries/snapshots/android.json"))
    }
}
