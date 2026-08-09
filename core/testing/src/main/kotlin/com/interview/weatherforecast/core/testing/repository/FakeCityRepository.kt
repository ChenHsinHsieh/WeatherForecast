package com.interview.weatherforecast.core.testing.repository

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.repository.CityRepository

/** Records every query, so a test can prove a debounce cancelled the queries before it. */
class FakeCityRepository : CityRepository {

    val queries = mutableListOf<String>()

    var result: Result<List<City>> = Result.success(emptyList())

    override suspend fun searchCities(query: String): Result<List<City>> {
        queries += query
        return result
    }
}
