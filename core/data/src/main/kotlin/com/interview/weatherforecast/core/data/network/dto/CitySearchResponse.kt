package com.interview.weatherforecast.core.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A no-match response omits `results` entirely, so the field is both nullable and defaulted. */
@Serializable
internal data class CitySearchResponse(
    val results: List<CityDto>? = null,
)

@Serializable
internal data class CityDto(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val admin1: String? = null,
    val country: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
)
