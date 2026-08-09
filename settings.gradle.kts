pluginManagement {
    includeBuild("build-logic")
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
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// No space: TYPESAFE_PROJECT_ACCESSORS rejects names outside [a-zA-Z]([A-Za-z0-9\-_])*
rootProject.name = "WeatherForecast"
include(":app")
include(":core:common")
include(":core:data")
include(":core:domain")
include(":core:testing")
include(":core:ui")
include(":features:detail")
include(":features:search")
