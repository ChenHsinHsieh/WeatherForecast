package com.interview.weatherforecast.core.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Only the fields the app reads are declared; the converter ignores the rest. */
@Serializable
internal data class ForecastResponse(
    val timezone: String,
    @SerialName("utc_offset_seconds") val utcOffsetSeconds: Int,
    val current: CurrentDto,
    val daily: DailyDto,
    /** Absent from the search request, which does not ask for hourly data. */
    val hourly: HourlyDto? = null,
)

@Serializable
internal data class CurrentDto(
    val time: String,
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("is_day") val isDay: Int,
)

/** Parallel arrays, not a list of objects. Nothing guarantees the columns arrive equal in length. */
@Serializable
internal data class DailyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double>,
)

@Serializable
internal data class HourlyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int>,
    @SerialName("temperature_2m") val temperature: List<Double>,
    @SerialName("is_day") val isDay: List<Int>,
)
