package com.interview.weatherforecast.core.domain.repository

import com.interview.weatherforecast.core.domain.model.City

interface CityRepository {
    suspend fun searchCities(query: String): Result<List<City>>
}
