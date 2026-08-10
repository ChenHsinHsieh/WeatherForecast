package com.interview.weatherforecast.feature.search.text

import android.content.Context
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.feature.search.R
import kotlin.math.roundToInt

/** Reads through a getter rather than caching, so a locale change is picked up. */
class SearchTextProviderImpl(private val context: Context) : SearchTextProvider {

    override val title: String get() = context.getString(R.string.search_title)

    override val searchHint: String get() = context.getString(R.string.search_hint)

    override val clearQuery: String get() = context.getString(R.string.search_clear_query)

    override val currentLocation: String
        get() = context.getString(R.string.search_current_location)

    override val requestLocationPermission: String
        get() = context.getString(R.string.search_request_location_permission)

    override val requestCurrentLocation: String
        get() = context.getString(R.string.search_request_current_location)

    override val findingLocation: String
        get() = context.getString(R.string.search_finding_location)

    override val locationPermissionDenied: String
        get() = context.getString(R.string.search_location_permission_denied)

    override val noResults: String get() = context.getString(R.string.search_no_results)

    override val today: String get() = context.getString(R.string.search_today)

    override fun temperature(celsius: Double): String =
        context.getString(R.string.search_temperature, celsius.roundToInt())

    override fun highLow(high: Double, low: Double): String =
        context.getString(R.string.search_high_low, temperature(high), temperature(low))

    override fun condition(condition: WeatherCondition): String = context.getString(
        when (condition) {
            WeatherCondition.CLEAR -> R.string.search_condition_clear
            WeatherCondition.PARTLY_CLOUDY -> R.string.search_condition_partly_cloudy
            WeatherCondition.CLOUDY -> R.string.search_condition_cloudy
            WeatherCondition.FOG -> R.string.search_condition_fog
            WeatherCondition.DRIZZLE -> R.string.search_condition_drizzle
            WeatherCondition.RAIN -> R.string.search_condition_rain
            WeatherCondition.SNOW -> R.string.search_condition_snow
            WeatherCondition.THUNDERSTORM -> R.string.search_condition_thunderstorm
            WeatherCondition.UNKNOWN -> R.string.search_condition_unknown
        },
    )

    override fun errorMessage(error: Throwable): String = context.getString(
        when (error) {
            is WeatherError.Network -> R.string.search_error_network
            is WeatherError.NotFound -> R.string.search_error_not_found
            is WeatherError.LocationUnavailable -> R.string.search_error_location
            else -> R.string.search_error_unknown
        },
    )
}
