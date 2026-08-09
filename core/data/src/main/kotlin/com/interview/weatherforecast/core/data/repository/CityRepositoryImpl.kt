package com.interview.weatherforecast.core.data.repository

import com.interview.weatherforecast.core.common.dispatcher.AppDispatchers
import com.interview.weatherforecast.core.data.error.runCatchingWeather
import com.interview.weatherforecast.core.data.mapper.CityMapper
import com.interview.weatherforecast.core.data.network.GeocodingApi
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.repository.CityRepository
import kotlinx.coroutines.withContext

/** The provider's ceiling; lazy per-card forecast fetching is what makes it affordable. */
private const val RESULT_COUNT = 100
private const val LANGUAGE = "en"
private const val FORMAT = "json"

internal class CityRepositoryImpl(
    private val api: GeocodingApi,
    private val mapper: CityMapper,
    private val dispatchers: AppDispatchers,
) : CityRepository {

    override suspend fun searchCities(query: String): Result<List<City>> =
        withContext(dispatchers.io) {
            runCatchingWeather {
                api.search(
                    name = query,
                    count = RESULT_COUNT,
                    language = LANGUAGE,
                    format = FORMAT,
                ).let(mapper::map)
            }
        }
}
