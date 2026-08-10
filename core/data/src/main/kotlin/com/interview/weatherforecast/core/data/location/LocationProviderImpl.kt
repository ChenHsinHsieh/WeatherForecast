package com.interview.weatherforecast.core.data.location

import android.annotation.SuppressLint
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.repository.LocationProvider
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * A real fix every time — no `lastLocation` and no timeout. Every way of having no fix, including a
 * permission revoked mid-call, resolves to `null` and becomes [WeatherError.LocationUnavailable].
 */
internal class LocationProviderImpl(
    private val client: FusedLocationProviderClient,
) : LocationProvider {

    override suspend fun currentCoordinates(): Result<Coordinates> {
        val location = currentLocation()
            ?: return Result.failure(WeatherError.LocationUnavailable)
        return Result.success(Coordinates(location.latitude, location.longitude))
    }

    // Lint wants the permission proven at the call site. The `SecurityException` branch below is
    // that proof: a missing permission is an answer here, not a crash.
    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? = suspendCancellableCoroutine { continuation ->
        val cancellation = CancellationTokenSource()
        continuation.invokeOnCancellation { cancellation.cancel() }

        try {
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        } catch (denied: SecurityException) {
            // Thrown rather than reported through the task when the permission has gone between the
            // screen checking it and this call. The same answer as any other missing fix.
            if (continuation.isActive) continuation.resume(null)
        }
    }
}
