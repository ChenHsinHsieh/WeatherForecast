package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.data.network.dto.CitySearchResponse
import com.interview.weatherforecast.core.domain.model.City

internal interface CityMapper {
    fun map(response: CitySearchResponse): List<City>
}
