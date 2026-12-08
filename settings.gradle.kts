rootProject.name = "Miori"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Official AGP 9 + KMP module layout
include(":androidApp")
include(":desktopApp")
include(":shared")
include(":core:model")
include(":core:database")
include(":core:storage")
include(":core:network")
include(":core:image")
include(":core:webview")
include(":core:ui")
include(":plugin:engine")
include(":plugin:cli")
include(":feature:comic")
include(":feature:browse")
include(":feature:novel")
include(":quality:ui-rules")
