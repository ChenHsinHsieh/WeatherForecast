package com.interview.weatherforecast.core.domain.model

import java.time.LocalDate

data class DailyForecast(
    /** Local to the city. */
    val date: LocalDate,
    val condition: WeatherCondition,
    val maxTemperature: Double,
    val minTemperature: Double,
)
