package com.interview.weatherforecast.core.domain.model

import java.time.LocalDateTime

data class CurrentWeather(
    val temperature: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    /** Local to the city. */
    val time: LocalDateTime,
)
