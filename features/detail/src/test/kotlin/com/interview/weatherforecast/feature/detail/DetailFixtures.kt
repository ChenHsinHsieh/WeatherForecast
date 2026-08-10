package com.interview.weatherforecast.feature.detail

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityZone
import com.interview.weatherforecast.core.domain.model.CurrentWeather
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.model.HourlyForecast
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.feature.detail.text.DetailTextProvider
import java.time.LocalDate
import java.time.LocalDateTime

internal val TOKYO = City(
    id = 1L,
    name = "Tokyo",
    admin1 = "Tokyo",
    country = "Japan",
    countryCode = "JP",
    latitude = 35.6895,
    longitude = 139.6917,
)

private val FIRST_HOUR = LocalDateTime.of(2026, 8, 9, 15, 0)

private val FIRST_DAY = LocalDate.of(2026, 8, 9)

internal fun detailedForecast(): DetailedForecast = DetailedForecast(
    current = CurrentWeather(
        temperature = 31.4,
        condition = WeatherCondition.PARTLY_CLOUDY,
        isDay = true,
        time = FIRST_HOUR,
    ),
    // Starting at 15:00, the first four hours are daylight and the rest of the run is night.
    hourly = List(24) { index ->
        HourlyForecast(
            time = FIRST_HOUR.plusHours(index.toLong()),
            condition = WeatherCondition.CLEAR,
            temperature = 28.0,
            isDay = index < 4,
        )
    },
    daily = List(7) { index ->
        DailyForecast(
            date = FIRST_DAY.plusDays(index.toLong()),
            condition = WeatherCondition.CLEAR,
            maxTemperature = 31.0,
            minTemperature = 23.0,
        )
    },
    zone = CityZone(zoneId = "Asia/Tokyo", offsetSeconds = 32400),
)

/** Answers are identifiable but meaningless: no test asserts a colour or a string's contents. */
internal class FakeDetailTextProvider : DetailTextProvider {
    override val nextHours = "next-hours"
    override val nextDays = "next-days"
    override val today = "today"
    override val retry = "retry"
    override val back = "back"
    override fun temperature(celsius: Double) = "temperature"
    override fun highLow(high: Double, low: Double) = "high-low"
    override fun condition(condition: WeatherCondition) = "condition"
    override fun errorMessage(error: Throwable) = "error"
}
