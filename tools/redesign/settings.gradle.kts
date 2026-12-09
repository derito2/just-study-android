// Phase 19A: a build of its own, NOT included by the app's settings.gradle.kts and never depending on :app.
// It reads the app's version catalog so the mockups render with the same Compose, Robolectric and Roborazzi.
//     ./gradlew -p tools/redesign recordRoborazziDebug     → build/outputs/roborazzi/*.png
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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") { from(files("../../gradle/libs.versions.toml")) }
    }
}
rootProject.name = "redesign"
