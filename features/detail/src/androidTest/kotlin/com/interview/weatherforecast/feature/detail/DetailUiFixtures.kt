package com.interview.weatherforecast.feature.detail

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityZone
import com.interview.weatherforecast.core.domain.model.CurrentWeather
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.model.HourlyForecast
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider
import com.interview.weatherforecast.feature.detail.text.DetailTextProvider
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

private val FIRST_HOUR = LocalDateTime.of(2026, 8, 9, 15, 0)

private val FIRST_DAY = LocalDate.of(2026, 8, 9)

/**
 * Every hour and every day carries its own temperature. A screen test reads the tree by the text in
 * it, so a run of identical values would leave `onNodeWithText` with no way to name one of them.
 */
internal fun detailedForecast(): DetailedForecast = DetailedForecast(
    current = CurrentWeather(
        temperature = 31.4,
        condition = WeatherCondition.PARTLY_CLOUDY,
        isDay = true,
        time = FIRST_HOUR,
    ),
    hourly = List(24) { index ->
        HourlyForecast(
            time = FIRST_HOUR.plusHours(index.toLong()),
            condition = WeatherCondition.CLEAR,
            temperature = 50.0 + index,
            isDay = index < 4,
        )
    },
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
internal class FakeDetailTextProvider : DetailTextProvider {
    override val nextHours = "next-hours"
    override val nextDays = "next-days"
    override val today = "today"
    override val retry = "retry"
    override val back = "back"
    override fun temperature(celsius: Double) = "${celsius.roundToInt()}°"
    override fun highLow(high: Double, low: Double) =
        "H:${temperature(high)} L:${temperature(low)}"

    override fun condition(condition: WeatherCondition) = "condition-${condition.name}"
    override fun errorMessage(error: Throwable) = "error-${error::class.simpleName}"
}

/** The real provider answers with `R` ids, which say nothing a test can assert against. */
internal class FakeWeatherDrawableProvider : WeatherDrawableProvider {
    override fun icon(condition: WeatherCondition, isDay: Boolean) = R.drawable.ic_weather_clear_day
    override fun background(condition: WeatherCondition, isDay: Boolean) =
        R.drawable.bg_weather_clear_day

    override fun animation(condition: WeatherCondition, isDay: Boolean) =
        R.raw.anim_weather_clear_day
}

/** Empty rather than a URL: a real flag would send Coil to the network in the middle of a test. */
internal class FakeFlagUrlProvider : FlagUrlProvider {
    override fun flagUrl(countryCode: String) = ""
}

internal fun detailUiState(content: DetailContent) = DetailUiState(
    city = TOKYO,
    title = TOKYO.name,
    subtitle = "${TOKYO.admin1}, ${TOKYO.country}",
    flagUrl = null,
    content = content,
)

internal fun loadedContent() = DetailContent.Content(
    temperature = "31°",
    conditionText = "condition-PARTLY_CLOUDY",
    highLow = "H:40° L:10°",
    heroAnimationRes = R.raw.anim_weather_clear_day,
    hours = List(24) { index ->
        HourCellUi(
            label = "hour-$index",
            iconRes = R.drawable.ic_weather_clear_day,
            temperature = "${50 + index}°",
        )
    },
    days = List(7) { index ->
        DayRowUi(
            label = if (index == 0) "today" else "day-$index",
            iconRes = R.drawable.ic_weather_clear_day,
            low = "${10 + index}°",
            high = "${40 + index}°",
        )
    },
)
