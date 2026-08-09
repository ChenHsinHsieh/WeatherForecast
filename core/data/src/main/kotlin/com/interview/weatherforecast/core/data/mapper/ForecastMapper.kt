package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.data.network.dto.ForecastResponse
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast

internal interface ForecastMapper {
    fun toCityForecast(response: ForecastResponse): CityForecast

    fun toDetailedForecast(response: ForecastResponse): DetailedForecast
}
