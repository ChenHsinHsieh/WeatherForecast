package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.data.network.dto.CurrentDto
import com.interview.weatherforecast.core.data.network.dto.DailyDto
import com.interview.weatherforecast.core.data.network.dto.ForecastResponse
import com.interview.weatherforecast.core.data.network.dto.HourlyDto
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.CityZone
import com.interview.weatherforecast.core.domain.model.CurrentWeather
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.model.HourlyForecast
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private const val HOURS_AHEAD = 24

internal class ForecastMapperImpl(
    private val weatherCodeMapper: WeatherCodeMapper,
) : ForecastMapper {

    override fun toCityForecast(response: ForecastResponse) = CityForecast(
        current = response.current.toCurrentWeather(),
        daily = response.daily.toDailyForecasts(),
        zone = response.toCityZone(),
    )

    override fun toDetailedForecast(response: ForecastResponse) = DetailedForecast(
        current = response.current.toCurrentWeather(),
        hourly = response.hourly.toHourlyForecasts(anchor = response.current.anchor()),
        daily = response.daily.toDailyForecasts(),
        zone = response.toCityZone(),
    )

    private fun CurrentDto.toCurrentWeather() = CurrentWeather(
        temperature = temperature,
        condition = weatherCodeMapper.map(weatherCode),
        isDay = isDay == 1,
        time = LocalDateTime.parse(time),
    )

    /** The front cut runs against the provider's clock, never the device's. */
    private fun CurrentDto.anchor(): LocalDateTime =
        LocalDateTime.parse(time).truncatedTo(ChronoUnit.HOURS)

    private fun DailyDto.toDailyForecasts(): List<DailyForecast> {
        val size = minOf(time.size, weatherCode.size, temperatureMax.size, temperatureMin.size)
        return List(size) { index ->
            DailyForecast(
                date = LocalDate.parse(time[index]),
                condition = weatherCodeMapper.map(weatherCode[index]),
                maxTemperature = temperatureMax[index],
                minTemperature = temperatureMin[index],
            )
        }
    }

    private fun HourlyDto?.toHourlyForecasts(anchor: LocalDateTime): List<HourlyForecast> {
        if (this == null) return emptyList()
        val size = minOf(time.size, weatherCode.size, temperature.size, isDay.size)
        return List(size) { index ->
            HourlyForecast(
                time = LocalDateTime.parse(time[index]),
                condition = weatherCodeMapper.map(weatherCode[index]),
                temperature = temperature[index],
                isDay = isDay[index] == 1,
            )
        }.dropWhile { it.time < anchor }.take(HOURS_AHEAD)
    }

    /**
     * The zone name survives a daylight-saving change where a fixed offset does not, but it is a
     * string checked against a table baked into the device, so a parse failure falls back.
     */
    private fun ForecastResponse.toCityZone(): CityZone {
        val zoneId = runCatching { ZoneId.of(timezone).id }
            .getOrElse { ZoneOffset.ofTotalSeconds(utcOffsetSeconds).id }
        return CityZone(zoneId = zoneId, offsetSeconds = utcOffsetSeconds)
    }
}
