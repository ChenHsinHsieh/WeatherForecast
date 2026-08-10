package com.interview.weatherforecast.feature.search

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.CityZone
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.model.CurrentWeather
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider
import com.interview.weatherforecast.feature.search.text.SearchTextProvider
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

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

/**
 * Every day carries its own temperatures. A screen test reads the tree by the text in it, so seven
 * days that all said "31°" would leave `onNodeWithText` with no way to name one of them.
 */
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
            // Deliberately away from the current 31°, so no day's high reads as the temperature.
            maxTemperature = 40.0 + index,
            minTemperature = 10.0 + index,
        )
    },
    zone = CityZone(zoneId = "Asia/Tokyo", offsetSeconds = 32400),
)

/**
 * Unlike the unit tests' provider, the temperatures here are formatted from their input: a screen
 * test asserts on rendered text, and a constant answer would make every cell indistinguishable.
 */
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
    override fun temperature(celsius: Double) = "${celsius.roundToInt()}°"
    override fun highLow(high: Double, low: Double) =
        "H:${temperature(high)} L:${temperature(low)}"

    override fun condition(condition: WeatherCondition) = "condition-${condition.name}"
    override fun errorMessage(error: Throwable) = "error-${error::class.simpleName}"
}

/** The real provider answers with `R` ids, which say nothing a test can assert against. */
internal class FakeWeatherDrawableProvider : WeatherDrawableProvider {
    override fun icon(condition: WeatherCondition, isDay: Boolean) =
        com.interview.weatherforecast.core.ui.R.drawable.ic_weather_clear_day

    override fun background(condition: WeatherCondition, isDay: Boolean) =
        com.interview.weatherforecast.core.ui.R.drawable.bg_weather_clear_day

    override fun animation(condition: WeatherCondition, isDay: Boolean) =
        com.interview.weatherforecast.core.ui.R.raw.anim_weather_clear_day
}

/** Null rather than a URL: a real flag would send Coil to the network in the middle of a test. */
internal class FakeFlagUrlProvider : FlagUrlProvider {
    override fun flagUrl(countryCode: String) = ""
}

internal fun notRequestedCard(city: City = TOKYO) = CityCardUi.NotRequested(
    city = city,
    flagUrl = null,
    subtitle = "${city.admin1}, ${city.country}",
    backgroundRes = com.interview.weatherforecast.core.ui.R.drawable.bg_weather_clear_day,
)

internal fun loadingCard(city: City = TOKYO) = CityCardUi.Loading(
    city = city,
    flagUrl = null,
    subtitle = "${city.admin1}, ${city.country}",
    backgroundRes = com.interview.weatherforecast.core.ui.R.drawable.bg_weather_clear_day,
)

internal fun failedCard(city: City = TOKYO, message: String = "card-error") = CityCardUi.Failed(
    city = city,
    flagUrl = null,
    subtitle = "${city.admin1}, ${city.country}",
    backgroundRes = com.interview.weatherforecast.core.ui.R.drawable.bg_weather_clear_day,
    message = message,
)

internal fun loadedCard(city: City = TOKYO) = CityCardUi.Loaded(
    city = city,
    flagUrl = null,
    subtitle = "${city.admin1}, ${city.country}",
    backgroundRes = com.interview.weatherforecast.core.ui.R.drawable.bg_weather_clear_day,
    temperature = "31°",
    conditionText = "condition-PARTLY_CLOUDY",
    highLow = "H:40° L:10°",
    days = List(7) { index ->
        DayCellUi(
            label = if (index == 0) "today" else "day-$index",
            iconRes = com.interview.weatherforecast.core.ui.R.drawable.ic_weather_clear_day,
            high = "${40 + index}°",
            low = "${10 + index}°",
        )
    },
)
