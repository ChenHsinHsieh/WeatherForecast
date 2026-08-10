package com.interview.weatherforecast.feature.search

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.CityZone
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.model.CurrentWeather
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.feature.search.text.SearchTextProvider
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

internal val OSAKA = City(
    id = 2L,
    name = "Osaka",
    admin1 = "Osaka",
    country = "Japan",
    countryCode = "JP",
    latitude = 34.6937,
    longitude = 135.5023,
)

internal val HERE = Coordinates(latitude = 25.0330, longitude = 121.5654)

internal val TAIPEI = City(
    id = 3L,
    name = "Taipei",
    admin1 = "Taipei",
    country = "Taiwan",
    countryCode = "TW",
    latitude = HERE.latitude,
    longitude = HERE.longitude,
)

private val FIRST_DAY = LocalDate.of(2026, 8, 9)

internal fun cityForecast(): CityForecast = CityForecast(
    current = CurrentWeather(
        temperature = 31.4,
        condition = WeatherCondition.PARTLY_CLOUDY,
        isDay = true,
        time = LocalDateTime.of(2026, 8, 9, 15, 0),
    ),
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
internal class FakeSearchTextProvider : SearchTextProvider {
    override val title = "title"
    override val searchHint = "hint"
    override val clearQuery = "clear-query"
    override val currentLocation = "current-location"
    override val requestLocationPermission = "request-location-permission"
    override val requestCurrentLocation = "request-current-location"
    override val findingLocation = "finding-location"
    override val locationPermissionDenied = "location-permission-denied"
    override val noResults = "no-results"
    override val today = "today"
    override fun temperature(celsius: Double) = "temperature"
    override fun highLow(high: Double, low: Double) = "high-low"
    override fun condition(condition: WeatherCondition) = "condition"
    override fun errorMessage(error: Throwable) = "error"
}
