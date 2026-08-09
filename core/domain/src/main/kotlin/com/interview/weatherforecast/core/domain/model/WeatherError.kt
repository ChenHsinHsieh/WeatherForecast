package com.interview.weatherforecast.core.domain.model

/** Every failure a repository hands back. Retrofit and IO types stop at the data layer. */
sealed class WeatherError : Throwable() {
    data object Network : WeatherError()

    data object NotFound : WeatherError()

    data object LocationUnavailable : WeatherError()

    data class Unknown(val detail: String) : WeatherError()
}
