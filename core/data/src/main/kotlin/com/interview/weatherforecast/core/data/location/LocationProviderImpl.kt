package com.interview.weatherforecast.core.data.location

import android.annotation.SuppressLint
import android.location.Location
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.location.SettingsClient
import com.google.android.gms.tasks.CancellationTokenSource
import com.interview.weatherforecast.core.domain.model.Coordinates
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.repository.LocationProvider
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * A real fix every time — no `lastLocation`. Every way of having no fix — the system location
 * setting off, a permission revoked mid-call, a request that fails, a fix that never arrives —
 * becomes [WeatherError.LocationUnavailable].
 */
internal class LocationProviderImpl(
    private val client: FusedLocationProviderClient,
    private val settingsClient: SettingsClient,
) : LocationProvider {

    override suspend fun currentCoordinates(): Result<Coordinates> {
        // Asked first because the fix below cannot distinguish it: with the system location setting
        // off, `getCurrentLocation` reports the same empty answer as a fix that merely failed, and
        // waits out the whole duration to do it.
        if (!locationSettingsSatisfied()) return Result.failure(WeatherError.LocationUnavailable)

        val location = currentLocation()
            ?: return Result.failure(WeatherError.LocationUnavailable)
        return Result.success(Coordinates(location.latitude, location.longitude))
    }

    /**
     * Whether the device's settings can satisfy a fix at [PRIORITY]. Failure covers both a setting
     * the user could turn on and one this device cannot offer at all; neither yields a fix, so both
     * are the same `false` here.
     */
    private suspend fun locationSettingsSatisfied(): Boolean =
        suspendCancellableCoroutine { continuation ->
            val request = LocationSettingsRequest.Builder()
                .addLocationRequest(settingsProbeRequest())
                .build()

            settingsClient.checkLocationSettings(request)
                .addOnSuccessListener {
                    if (continuation.isActive) continuation.resume(true)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(false)
                }
        }

    // Lint wants the permission proven at the call site. The `SecurityException` branch below is
    // that proof: a missing permission is an answer here, not a crash.
    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? = suspendCancellableCoroutine { continuation ->
        val cancellation = CancellationTokenSource()
        continuation.invokeOnCancellation { cancellation.cancel() }

        try {
            client.getCurrentLocation(currentLocationRequest(), cancellation.token)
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

    private fun currentLocationRequest() = CurrentLocationRequest.Builder()
        .setPriority(PRIORITY)
        .setDurationMillis(FIX_TIMEOUT_MS)
        .build()

    /**
     * [SettingsClient] only speaks [LocationRequest], so the one-shot request above is restated as a
     * single-update stream. Only [PRIORITY] decides the answer — the interval is required by the
     * builder and never used, because no updates are ever requested from it.
     */
    private fun settingsProbeRequest() = LocationRequest.Builder(PRIORITY, FIX_TIMEOUT_MS)
        .setMaxUpdates(1)
        .build()

    private companion object {
        const val PRIORITY = Priority.PRIORITY_BALANCED_POWER_ACCURACY

        /** Bounds the wait. Without it a fix that never lands leaves the card spinning forever. */
        const val FIX_TIMEOUT_MS = 10_000L
    }
}
