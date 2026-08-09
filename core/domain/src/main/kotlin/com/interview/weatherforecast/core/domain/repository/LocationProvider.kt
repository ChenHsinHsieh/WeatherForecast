package com.interview.weatherforecast.core.domain.repository

import com.interview.weatherforecast.core.domain.model.Coordinates

interface LocationProvider {
    suspend fun currentCoordinates(): Result<Coordinates>
}
