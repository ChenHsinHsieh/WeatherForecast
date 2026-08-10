package com.interview.weatherforecast.core.testing.repository

import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.repository.LocationProvider

/** Counts its calls, so a test can prove a retry asked for a fresh fix. */
class FakeLocationProvider : LocationProvider {

    var calls = 0
        private set

    var result: Result<Coordinates> = Result.failure(WeatherError.LocationUnavailable)

    override suspend fun currentCoordinates(): Result<Coordinates> {
        calls++
        return result
    }
}
