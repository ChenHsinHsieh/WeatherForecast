package com.interview.weatherforecast.core.domain.model

import java.time.LocalDateTime

data class HourlyForecast(
    /** Local to the city. */
    val time: LocalDateTime,
    val condition: WeatherCondition,
    val temperature: Double,
    /** Decided by the provider for this hour, never computed from a clock. */
    val isDay: Boolean,
)
