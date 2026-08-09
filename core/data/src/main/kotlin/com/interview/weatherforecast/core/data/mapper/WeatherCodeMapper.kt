package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.domain.model.WeatherCondition

internal interface WeatherCodeMapper {
    /** A code the provider adds later costs one dull icon, not a crash. */
    fun map(code: Int): WeatherCondition
}
