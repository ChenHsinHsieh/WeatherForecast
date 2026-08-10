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

// `org.gradle.caching` decides *whether* task outputs are reused; this decides *where* they live.
// Parking the directory inside the repo lets CI archive it as a plain workspace path, so the cache
// the `main` build produces is the cache a pull request restores.
buildCache {
    local {
        // Entries unused for 7 days are evicted, which is Gradle's default; since 9.0 the retention
        // window can only be re-tuned from an init script, so leaving it alone keeps this file honest.
        directory = File(rootDir, "build-cache")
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
