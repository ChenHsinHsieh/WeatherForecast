package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.domain.model.WeatherCondition
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastMapperTest {

    private val mapper: ForecastMapper = ForecastMapperImpl(WeatherCodeMapperImpl())

    @Test
    fun `equal-length daily columns map entry for entry`() {
        val response = forecastResponse(
            daily = dailyDto(
                days = 7,
                weatherCode = listOf(0, 2, 3, 45, 51, 61, 95),
            ),
        )

        val daily = mapper.toCityForecast(response).daily

        assertEquals(7, daily.size)
        assertEquals(LocalDate.of(2026, 8, 9), daily.first().date)
        assertEquals(WeatherCondition.CLEAR, daily.first().condition)
        assertEquals(30.0, daily.first().maxTemperature, 0.0)
        assertEquals(20.0, daily.first().minTemperature, 0.0)
        assertEquals(WeatherCondition.THUNDERSTORM, daily.last().condition)
    }

    @Test
    fun `a short daily column collapses the result to the shortest`() {
        val response = forecastResponse(
            daily = dailyDto(days = 7, temperatureMax = List(5) { 30.0 }),
        )

        val daily = mapper.toCityForecast(response).daily

        assertEquals(5, daily.size)
    }

    @Test
    fun `a short hourly column collapses the result to the shortest`() {
        val anchor = LocalDateTime.of(2026, 8, 9, 14, 0)
        val response = forecastResponse(
            hourly = hourlyDto(start = anchor, hours = 10, temperature = List(4) { 25.0 }),
        )

        val hourly = mapper.toDetailedForecast(response).hourly

        assertEquals(4, hourly.size)
    }

    @Test
    fun `hourly entries before the anchor are dropped`() {
        val midnight = LocalDateTime.of(2026, 8, 9, 0, 0)
        val response = forecastResponse(
            current = currentDto(time = "2026-08-09T14:30"),
            hourly = hourlyDto(start = midnight, hours = 24),
        )

        val hourly = mapper.toDetailedForecast(response).hourly

        // The anchor is current.time truncated to the hour, so 00:00..13:00 go.
        assertEquals(LocalDateTime.of(2026, 8, 9, 14, 0), hourly.first().time)
        assertEquals(10, hourly.size)
    }

    @Test
    fun `at most 24 hourly entries survive`() {
        val anchor = LocalDateTime.of(2026, 8, 9, 14, 0)
        val response = forecastResponse(
            current = currentDto(time = "2026-08-09T14:30"),
            hourly = hourlyDto(start = anchor, hours = 48),
        )

        val hourly = mapper.toDetailedForecast(response).hourly

        assertEquals(24, hourly.size)
        assertEquals(anchor, hourly.first().time)
        assertEquals(anchor.plusHours(23), hourly.last().time)
    }

    @Test
    fun `fewer than 24 hourly entries is not an error`() {
        val anchor = LocalDateTime.of(2026, 8, 9, 14, 0)
        val response = forecastResponse(
            current = currentDto(time = "2026-08-09T14:30"),
            hourly = hourlyDto(start = anchor, hours = 3),
        )

        val hourly = mapper.toDetailedForecast(response).hourly

        assertEquals(3, hourly.size)
    }

    @Test
    fun `an absent hourly block becomes an empty list`() {
        val hourly = mapper.toDetailedForecast(forecastResponse(hourly = null)).hourly

        assertTrue(hourly.isEmpty())
    }

    /** Daylight is the provider's answer per hour, so 1 and 0 must survive the mapping intact. */
    @Test
    fun `the hourly is-day column maps one to day and zero to night`() {
        val anchor = LocalDateTime.of(2026, 8, 9, 14, 0)
        val response = forecastResponse(
            hourly = hourlyDto(start = anchor, hours = 4, isDay = listOf(1, 1, 0, 0)),
        )

        val hourly = mapper.toDetailedForecast(response).hourly

        assertEquals(listOf(true, true, false, false), hourly.map { it.isDay })
    }

    @Test
    fun `a short is-day column collapses the result to the shortest`() {
        val anchor = LocalDateTime.of(2026, 8, 9, 14, 0)
        val response = forecastResponse(
            hourly = hourlyDto(start = anchor, hours = 10, isDay = List(6) { 1 }),
        )

        val hourly = mapper.toDetailedForecast(response).hourly

        assertEquals(6, hourly.size)
    }

    @Test
    fun `a zone name that parses is kept`() {
        val zone = mapper.toCityForecast(forecastResponse(timezone = "Asia/Tokyo")).zone

        assertEquals(ZoneId.of("Asia/Tokyo"), ZoneId.of(zone.zoneId))
        assertEquals(TOKYO_OFFSET_SECONDS, zone.offsetSeconds)
    }

    @Test
    fun `a zone name that fails to parse falls back to the offset`() {
        val response = forecastResponse(timezone = "Not/AZone", utcOffsetSeconds = TOKYO_OFFSET_SECONDS)

        val zone = mapper.toCityForecast(response).zone

        assertEquals(ZoneOffset.ofTotalSeconds(TOKYO_OFFSET_SECONDS), ZoneId.of(zone.zoneId))
        assertEquals(TOKYO_OFFSET_SECONDS, zone.offsetSeconds)
    }

    @Test
    fun `is_day maps to a boolean`() {
        val day = mapper.toCityForecast(forecastResponse(current = currentDto(isDay = 1))).current
        val night = mapper.toCityForecast(forecastResponse(current = currentDto(isDay = 0))).current

        assertTrue(day.isDay)
        assertFalse(night.isDay)
    }

    @Test
    fun `current weather carries the provider's own clock`() {
        val response = forecastResponse(
            current = currentDto(time = "2026-08-09T14:30", temperature = 31.4, weatherCode = 2),
        )

        val current = mapper.toCityForecast(response).current

        assertEquals(LocalDateTime.of(2026, 8, 9, 14, 30), current.time)
        assertEquals(31.4, current.temperature, 0.0)
        assertEquals(WeatherCondition.PARTLY_CLOUDY, current.condition)
    }

    @Test
    fun `the detailed forecast keeps the daily column too`() {
        val anchor = LocalDateTime.of(2026, 8, 9, 14, 0)
        val response = forecastResponse(hourly = hourlyDto(start = anchor, hours = 24))

        val detailed = mapper.toDetailedForecast(response)

        assertEquals(7, detailed.daily.size)
        assertEquals(24, detailed.hourly.size)
    }
}
