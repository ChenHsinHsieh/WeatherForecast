package com.interview.weatherforecast.feature.search.text

import com.interview.weatherforecast.core.domain.model.WeatherCondition

/**
 * Every string this feature renders. The error copy and the temperature format are duplicated with
 * `:features:detail` on purpose — one provider per feature keeps each feature's copy its own.
 */
interface SearchTextProvider {

    /** "Weather". */
    val title: String

    /** "Search for a city". */
    val searchHint: String

    /** "Current Location". */
    val currentLocation: String

    /** Shown when a search matched nothing. */
    val noResults: String

    /** "Today". */
    val today: String

    /** "31°". */
    fun temperature(celsius: Double): String

    /** "H:31° L:23°". */
    fun highLow(high: Double, low: Double): String

    /** "Partly cloudy". */
    fun condition(condition: WeatherCondition): String

    fun errorMessage(error: Throwable): String
}
