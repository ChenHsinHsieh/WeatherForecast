package com.interview.weatherforecast.core.data.repository

import com.interview.weatherforecast.core.common.dispatcher.AppDispatchers
import com.interview.weatherforecast.core.data.error.runCatchingWeather
import com.interview.weatherforecast.core.data.mapper.ForecastMapper
import com.interview.weatherforecast.core.data.network.WeatherApi
import com.interview.weatherforecast.core.data.network.dto.ForecastResponse
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.repository.WeatherRepository
import kotlinx.coroutines.withContext

private const val CURRENT_FIELDS = "temperature_2m,weather_code,is_day"
private const val DAILY_FIELDS = "weather_code,temperature_2m_max,temperature_2m_min"
private const val HOURLY_FIELDS = "weather_code,temperature_2m,is_day"

/** Without `auto` the daily dates come back in UTC and an Auckland morning shows the wrong today. */
private const val TIMEZONE_AUTO = "auto"
private const val FORECAST_DAYS = 7
private const val FORECAST_HOURS = 24

internal class WeatherRepositoryImpl(
    private val api: WeatherApi,
    private val mapper: ForecastMapper,
    private val dispatchers: AppDispatchers,
) : WeatherRepository {

    override suspend fun getCityForecast(lat: Double, lon: Double): Result<CityForecast> =
        forecast(lat, lon, hourly = null, forecastHours = null, map = mapper::toCityForecast)

    override suspend fun getDetailedForecast(lat: Double, lon: Double): Result<DetailedForecast> =
        forecast(
            lat = lat,
            lon = lon,
            hourly = HOURLY_FIELDS,
            forecastHours = FORECAST_HOURS,
            map = mapper::toDetailedForecast,
        )

    /** The two requests differ only in whether they ask for hourly data. */
    private suspend fun <T> forecast(
        lat: Double,
        lon: Double,
        hourly: String?,
        forecastHours: Int?,
        map: (ForecastResponse) -> T,
    ): Result<T> = withContext(dispatchers.io) {
        runCatchingWeather {
            api.forecast(
                latitude = lat,
                longitude = lon,
                current = CURRENT_FIELDS,
                daily = DAILY_FIELDS,
                timezone = TIMEZONE_AUTO,
                forecastDays = FORECAST_DAYS,
                hourly = hourly,
                forecastHours = forecastHours,
            ).let(map)
        }
    }
}
