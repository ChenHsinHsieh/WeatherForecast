package com.interview.weatherforecast.core.domain.model

/** What the detail screen shows. */
data class DetailedForecast(
    val current: CurrentWeather,
    /** Twenty-four entries. */
    val hourly: List<HourlyForecast>,
    /** Seven entries. */
    val daily: List<DailyForecast>,
    val zone: CityZone,
)
