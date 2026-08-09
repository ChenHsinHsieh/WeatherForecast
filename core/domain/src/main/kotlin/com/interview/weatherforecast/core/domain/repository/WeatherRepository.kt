package com.interview.weatherforecast.core.domain.repository

import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast

interface WeatherRepository {
    suspend fun getCityForecast(lat: Double, lon: Double): Result<CityForecast>

    suspend fun getDetailedForecast(lat: Double, lon: Double): Result<DetailedForecast>
}
