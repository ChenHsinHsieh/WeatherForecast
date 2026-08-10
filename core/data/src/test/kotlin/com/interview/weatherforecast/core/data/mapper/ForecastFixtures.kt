package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.data.network.dto.CurrentDto
import com.interview.weatherforecast.core.data.network.dto.DailyDto
import com.interview.weatherforecast.core.data.network.dto.ForecastResponse
import com.interview.weatherforecast.core.data.network.dto.HourlyDto
import java.time.LocalDate
import java.time.LocalDateTime

internal const val TOKYO_OFFSET_SECONDS = 32400

internal fun forecastResponse(
    timezone: String = "Asia/Tokyo",
    utcOffsetSeconds: Int = TOKYO_OFFSET_SECONDS,
    current: CurrentDto = currentDto(),
    daily: DailyDto = dailyDto(),
    hourly: HourlyDto? = null,
) = ForecastResponse(
    timezone = timezone,
    utcOffsetSeconds = utcOffsetSeconds,
    current = current,
    daily = daily,
    hourly = hourly,
)

internal fun currentDto(
    time: String = "2026-08-09T14:30",
    temperature: Double = 31.0,
    weatherCode: Int = 2,
    isDay: Int = 1,
) = CurrentDto(time = time, temperature = temperature, weatherCode = weatherCode, isDay = isDay)

/** Seven equal-length columns, unless a test shortens one of them. */
internal fun dailyDto(
    days: Int = 7,
    time: List<String> = dailyTimes(LocalDate.of(2026, 8, 9), days),
    weatherCode: List<Int> = List(days) { 0 },
    temperatureMax: List<Double> = List(days) { 30.0 + it },
    temperatureMin: List<Double> = List(days) { 20.0 + it },
) = DailyDto(
    time = time,
    weatherCode = weatherCode,
    temperatureMax = temperatureMax,
    temperatureMin = temperatureMin,
)

internal fun hourlyDto(
    start: LocalDateTime,
    hours: Int,
    time: List<String> = hourlyTimes(start, hours),
    weatherCode: List<Int> = List(hours) { 0 },
    temperature: List<Double> = List(hours) { 25.0 },
    isDay: List<Int> = List(hours) { 1 },
) = HourlyDto(
    time = time,
    weatherCode = weatherCode,
    temperature = temperature,
    isDay = isDay,
)

internal fun hourlyTimes(start: LocalDateTime, hours: Int): List<String> =
    List(hours) { start.plusHours(it.toLong()).toString() }

internal fun dailyTimes(start: LocalDate, days: Int): List<String> =
    List(days) { start.plusDays(it.toLong()).toString() }
