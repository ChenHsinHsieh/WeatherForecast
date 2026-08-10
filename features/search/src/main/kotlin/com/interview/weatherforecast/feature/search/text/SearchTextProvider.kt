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

    /** The content description of the search field's clear button. */
    val clearQuery: String

    /** "Current Location". */
    val currentLocation: String

    /** The title for requesting location permission card **/
    val requestLocationPermission: String

    /** The title for requesting current location permission card **/
    val requestCurrentLocation: String

    /** The title for finding location card **/
    val findingLocation: String

    /** The prompt a permanently denied Current Location card wears in place of a forecast. */
    val locationPermissionDenied: String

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
