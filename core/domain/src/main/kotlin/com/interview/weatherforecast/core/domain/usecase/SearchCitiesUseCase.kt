package com.interview.weatherforecast.core.domain.usecase

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.repository.CityRepository

class SearchCitiesUseCase(private val cityRepository: CityRepository) {
    suspend operator fun invoke(query: String): Result<List<City>> =
        cityRepository.searchCities(query)
}
