package com.interview.weatherforecast.core.data.error

import com.interview.weatherforecast.core.domain.model.WeatherError
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import retrofit2.HttpException

private const val HTTP_NOT_FOUND = 404

/** Retrofit and IO types stop here; everything above the data layer sees a [WeatherError]. */
internal fun Throwable.toWeatherError(): WeatherError = when {
    this is IOException -> WeatherError.Network
    this is HttpException && code() == HTTP_NOT_FOUND -> WeatherError.NotFound
    else -> WeatherError.Unknown(message ?: this::class.java.simpleName)
}

/**
 * `runCatching` catches cancellation too, which would turn a superseded search or an abandoned
 * Detail screen into an error the user sees. Cancellation is rethrown rather than mapped.
 */
internal inline fun <T> runCatchingWeather(block: () -> T): Result<T> =
    runCatching(block).recoverCatching { error ->
        if (error is CancellationException) throw error
        throw error.toWeatherError()
    }
