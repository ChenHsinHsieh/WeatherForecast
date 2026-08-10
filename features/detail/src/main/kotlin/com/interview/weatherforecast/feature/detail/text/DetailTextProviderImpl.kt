package com.interview.weatherforecast.feature.detail.text

import android.content.Context
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.feature.detail.R
import kotlin.math.roundToInt

/** Reads through a getter rather than caching, so a locale change is picked up. */
class DetailTextProviderImpl(private val context: Context) : DetailTextProvider {

    override val nextHours: String get() = context.getString(R.string.detail_next_hours)

    override val nextDays: String get() = context.getString(R.string.detail_next_days)

    override val today: String get() = context.getString(R.string.detail_today)

    override val retry: String get() = context.getString(R.string.detail_retry)

    override val back: String get() = context.getString(R.string.detail_back)

    override fun temperature(celsius: Double): String =
        context.getString(R.string.detail_temperature, celsius.roundToInt())

    override fun highLow(high: Double, low: Double): String =
        context.getString(R.string.detail_high_low, temperature(high), temperature(low))

    override fun condition(condition: WeatherCondition): String = context.getString(
        when (condition) {
            WeatherCondition.CLEAR -> R.string.detail_condition_clear
            WeatherCondition.PARTLY_CLOUDY -> R.string.detail_condition_partly_cloudy
            WeatherCondition.CLOUDY -> R.string.detail_condition_cloudy
            WeatherCondition.FOG -> R.string.detail_condition_fog
            WeatherCondition.DRIZZLE -> R.string.detail_condition_drizzle
            WeatherCondition.RAIN -> R.string.detail_condition_rain
            WeatherCondition.SNOW -> R.string.detail_condition_snow
            WeatherCondition.THUNDERSTORM -> R.string.detail_condition_thunderstorm
            WeatherCondition.UNKNOWN -> R.string.detail_condition_unknown
        },
    )

    override fun errorMessage(error: Throwable): String = context.getString(
        when (error) {
            is WeatherError.Network -> R.string.detail_error_network
            is WeatherError.NotFound -> R.string.detail_error_not_found
            is WeatherError.LocationUnavailable -> R.string.detail_error_location
            else -> R.string.detail_error_unknown
        },
    )
}
