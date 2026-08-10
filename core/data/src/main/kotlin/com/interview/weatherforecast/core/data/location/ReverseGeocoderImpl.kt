package com.interview.weatherforecast.core.data.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import com.interview.weatherforecast.core.common.dispatcher.AppDispatchers
import com.interview.weatherforecast.core.data.text.LocationTextProvider
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.repository.ReverseGeocoder
import kotlinx.coroutines.withContext

/** Nothing the platform knows about the device's own position identifies a GeoNames city. */
private const val NO_CITY_ID = 0L

private const val ONE_RESULT = 1

/**
 * Emulators and non-GMS devices routinely answer with nothing, so a failed lookup falls back to an
 * unnamed city rather than blocking the forecast the coordinates alone can already fetch.
 */
internal class ReverseGeocoderImpl(
    private val context: Context,
    private val text: LocationTextProvider,
    private val dispatchers: AppDispatchers,
) : ReverseGeocoder {

    // Built per lookup rather than injected: a `Geocoder` captures the default locale when it is
    // constructed, and one held for the process keeps answering in the language it was born in.
    @Suppress("DEPRECATION")
    override suspend fun cityAt(coordinates: Coordinates): City = withContext(dispatchers.io) {
        runCatching {
            Geocoder(context)
                .getFromLocation(coordinates.latitude, coordinates.longitude, ONE_RESULT)
        }
            .getOrNull()
            ?.firstOrNull()
            ?.toCity(coordinates)
            ?: fallback(coordinates)
    }

    private fun Address.toCity(coordinates: Coordinates) = City(
        id = NO_CITY_ID,
        name = locality ?: subAdminArea ?: adminArea ?: text.currentLocation(),
        admin1 = adminArea,
        country = countryName,
        countryCode = countryCode,
        latitude = coordinates.latitude,
        longitude = coordinates.longitude,
    )

    private fun fallback(coordinates: Coordinates) = City(
        id = NO_CITY_ID,
        name = text.currentLocation(),
        admin1 = null,
        country = null,
        countryCode = null,
        latitude = coordinates.latitude,
        longitude = coordinates.longitude,
    )
}
