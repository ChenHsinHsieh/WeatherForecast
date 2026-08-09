package com.interview.weatherforecast.core.domain.usecase

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.repository.WeatherRepository

class GetCityForecastUseCase(private val weatherRepository: WeatherRepository) {
    suspend operator fun invoke(city: City): Result<CityForecast> =
        weatherRepository.getCityForecast(city.latitude, city.longitude)
}
