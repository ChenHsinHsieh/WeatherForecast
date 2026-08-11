package com.interview.weatherforecast.buildlogic

/** Release identity of the single application module. */
internal const val APPLICATION_ID = "com.interview.weatherforecast"

/** What every APK is named before its version: `WeatherForecast-1.0.0.apk`. */
internal const val APK_BASE_NAME = "WeatherForecast"

/**
 * The version, declared once and in one form: the code is derived from it by [versionCodeOf], so
 * bumping this is the whole bump. A build server overrides it with `-PversionName=`, and numbers a
 * release with `-Prelease=`, rather than editing this file.
 */
internal const val VERSION_NAME = "1.0.0"
