package com.interview.weatherforecast.core.ui.provider

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.interview.weatherforecast.core.domain.model.WeatherCondition

/** The one place a [WeatherCondition] turns into artwork; composables never name a resource. */
interface WeatherDrawableProvider {

    @DrawableRes
    fun icon(condition: WeatherCondition, isDay: Boolean): Int

    @DrawableRes
    fun background(condition: WeatherCondition, isDay: Boolean): Int

    @RawRes
    fun animation(condition: WeatherCondition, isDay: Boolean): Int
}
