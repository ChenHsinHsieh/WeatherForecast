package com.interview.weatherforecast.core.domain.model

/** What a search card shows. */
data class CityForecast(
    val current: CurrentWeather,
    /** Seven entries. */
    val daily: List<DailyForecast>,
    val zone: CityZone,
)
