package com.interview.weatherforecast.feature.detail.text

import com.interview.weatherforecast.core.domain.model.WeatherCondition

/**
 * Every string this feature renders. The error copy and the temperature format are duplicated with
 * `:features:search` on purpose — one provider per feature keeps each feature's copy its own.
 */
interface DetailTextProvider {

    /** "Next 24 hours". */
    val nextHours: String

    /** "Next 7 days". */
    val nextDays: String

    /** "Today". */
    val today: String

    /** "Retry". */
    val retry: String

    /** The back button's content description. */
    val back: String

    /** "31°". */
    fun temperature(celsius: Double): String

    /** "H:31° L:23°". */
    fun highLow(high: Double, low: Double): String

    /** "Partly cloudy". */
    fun condition(condition: WeatherCondition): String

    fun errorMessage(error: Throwable): String
}
