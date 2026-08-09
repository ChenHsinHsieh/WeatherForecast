package com.interview.weatherforecast.core.domain.model

data class City(
    val id: Long,
    val name: String,
    val admin1: String?,
    val country: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
)
