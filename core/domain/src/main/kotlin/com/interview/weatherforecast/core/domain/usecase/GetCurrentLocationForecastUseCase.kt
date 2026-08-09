package com.interview.weatherforecast.core.domain.usecase

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.repository.LocationProvider
import com.interview.weatherforecast.core.domain.repository.ReverseGeocoder
import com.interview.weatherforecast.core.domain.repository.WeatherRepository

class GetCurrentLocationForecastUseCase(
    private val locationProvider: LocationProvider,
    private val reverseGeocoder: ReverseGeocoder,
    private val weatherRepository: WeatherRepository,
) {
    suspend operator fun invoke(): Result<Pair<City, CityForecast>> {
        val coordinates = locationProvider.currentCoordinates()
            .getOrElse { return Result.failure(it) }
        val city = reverseGeocoder.cityAt(coordinates)
        // The device's own coordinates fetch the forecast; the city only names it, and its
        // fallback carries no coordinates this module can trust.
        return weatherRepository.getCityForecast(coordinates.latitude, coordinates.longitude)
            .map { forecast -> city to forecast }
    }
}
