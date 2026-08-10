package com.interview.weatherforecast.core.testing.repository

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.repository.ReverseGeocoder

/** The fallback name the real implementation uses when the lookup yields nothing. */
const val FALLBACK_CITY_NAME = "Current Location"

/**
 * The real geocoder never fails, so neither does this one. Leaving [city] null is how a test says
 * the lookup found nothing and the nameless fallback stood in.
 */
class FakeReverseGeocoder : ReverseGeocoder {

    val calls = mutableListOf<Coordinates>()

    var city: City? = null

    override suspend fun cityAt(coordinates: Coordinates): City {
        calls += coordinates
        return city ?: fallback(coordinates)
    }

    private fun fallback(coordinates: Coordinates) = City(
        id = 0L,
        name = FALLBACK_CITY_NAME,
        admin1 = null,
        country = null,
        countryCode = null,
        latitude = coordinates.latitude,
        longitude = coordinates.longitude,
    )
}
