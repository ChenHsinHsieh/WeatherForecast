package com.interview.weatherforecast.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure

/**
 * AGP 9 compiles Kotlin itself and derives both `jvmTarget` and source/target compatibility from the
 * Java toolchain, so setting the toolchain settles every JVM level at once.
 */
internal fun Project.configureJdkToolchain() {
    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(JDK))
    }
}

internal fun Project.configureAndroid(extension: CommonExtension) {
    extension.compileSdk = COMPILE_SDK
    extension.defaultConfig.minSdk = MIN_SDK
    extension.defaultConfig.testInstrumentationRunner = INSTRUMENTATION_RUNNER
    configureJdkToolchain()
}
