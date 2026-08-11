package com.interview.weatherforecast.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

/**
 * The version name this build stamps: `-PversionName=` if a build server passed one, and the
 * declared [VERSION_NAME] otherwise.
 */
internal val Project.versionName: String
    get() = providers.gradleProperty("versionName").orNull ?: VERSION_NAME

/**
 * `-Prelease=<n>`, which numbers a release the version name does not number itself — see
 * [versionCodeOf]. Absent for a local build, where the version name is the whole story.
 */
internal val Project.releaseCandidate: Int?
    get() = providers.gradleProperty("release").orNull?.let { candidate ->
        candidate.toIntOrNull()
            ?: throw IllegalArgumentException("-Prelease=$candidate is not a number")
    }

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.library(alias: String): Provider<MinimalExternalModuleDependency> =
    libs.findLibrary(alias).orElseThrow {
        IllegalStateException("No library alias '$alias' in gradle/libs.versions.toml")
    }
