package com.interview.weatherforecast.core.domain.repository

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.Coordinates

interface ReverseGeocoder {
    /** Never fails. Falls back to a City named "Current Location" when lookup yields nothing. */
    suspend fun cityAt(coordinates: Coordinates): City
}
