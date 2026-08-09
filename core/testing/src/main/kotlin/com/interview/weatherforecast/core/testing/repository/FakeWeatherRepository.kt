package com.interview.weatherforecast.core.testing.repository

import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.repository.WeatherRepository

/**
 * Answers are functions of the coordinates rather than single values, so one card can fail while
 * its neighbours succeed.
 */
class FakeWeatherRepository : WeatherRepository {

    val cityForecastCalls = mutableListOf<Coordinates>()
    val detailedForecastCalls = mutableListOf<Coordinates>()

    var cityForecasts: (Coordinates) -> Result<CityForecast> =
        { Result.failure(WeatherError.Network) }

    var detailedForecasts: (Coordinates) -> Result<DetailedForecast> =
        { Result.failure(WeatherError.Network) }

    override suspend fun getCityForecast(lat: Double, lon: Double): Result<CityForecast> {
        val coordinates = Coordinates(lat, lon)
        cityForecastCalls += coordinates
        return cityForecasts(coordinates)
    }

    override suspend fun getDetailedForecast(lat: Double, lon: Double): Result<DetailedForecast> {
        val coordinates = Coordinates(lat, lon)
        detailedForecastCalls += coordinates
        return detailedForecasts(coordinates)
    }
}
