package com.interview.weatherforecast.core.domain.usecase

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.repository.WeatherRepository

class GetDetailedForecastUseCase(private val weatherRepository: WeatherRepository) {
    suspend operator fun invoke(city: City): Result<DetailedForecast> =
        weatherRepository.getDetailedForecast(city.latitude, city.longitude)
}
