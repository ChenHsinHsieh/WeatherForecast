package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.data.network.dto.CityDto
import com.interview.weatherforecast.core.data.network.dto.CitySearchResponse
import com.interview.weatherforecast.core.domain.model.City

internal class CityMapperImpl : CityMapper {
    override fun map(response: CitySearchResponse): List<City> =
        response.results.orEmpty().map(::toCity)

    private fun toCity(dto: CityDto) = City(
        id = dto.id,
        name = dto.name,
        admin1 = dto.admin1,
        country = dto.country,
        countryCode = dto.countryCode,
        latitude = dto.latitude,
        longitude = dto.longitude,
    )
}
