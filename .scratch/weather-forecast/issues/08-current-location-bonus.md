# 08 — Bonus: current location

Status: ready-for-agent
Blocked by: 07

A vertical slice: obtaining coordinates, reverse-geocoding a city, the permission flow, and the
Current Location card's full behaviour.

## Scope

### `:core:data`

**`LocationProviderImpl`** — write it in exactly this shape:

```kotlin
private suspend fun currentLocation() = suspendCancellableCoroutine { continuation ->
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
```

- **`getCurrentLocation` only** — no `lastLocation`
- **No timeout**
- `null` becomes `Result.failure(WeatherError.LocationUnavailable)`

**`ReverseGeocoderImpl`** — `android.location.Geocoder`, running on `AppDispatchers.io`:

```kotlin
runCatching { geocoder.getFromLocation(lat, lon, 1) }
    .getOrNull()?.firstOrNull()?.toCity(lat, lon)
    ?: City(id = 0, name = textProvider.currentLocation(), ...)
```

Emulators and non-GMS devices frequently return nothing, so **failure must fall back rather than
block the forecast**.

The deprecated synchronous `Geocoder` overload is the only option at minSdk 26; add
`@Suppress("DEPRECATION")`.

### `:features:search`

Complete the `CurrentLocationUi` state machine in `SearchViewModel`:

```
CurrentLocationClicked
  ├─ Idle / Failed        → RequestingPermission, emitting RequestLocationPermission
  ├─ PermanentlyDenied    → no-op (the UI opens settings itself)
  └─ anything else        → no-op

PermissionResult(granted = true)                    → Locating
PermissionResult(false, permanentlyDenied = false)  → Idle
PermissionResult(false, permanentlyDenied = true)   → PermanentlyDenied

Locating → onTransition runs GetCurrentLocationForecastUseCase
        → CurrentLocationLoaded / CurrentLocationFailed
```

**Do not add a `LocationPermissionChecker`** — the launcher returns `granted` immediately, with no
UI, when the permission is already held. `SearchViewModel` stays free of Android dependencies.

### `SearchScreen`

```kotlin
val launcher = rememberLauncherForActivityResult(RequestPermission()) { granted ->
    onIntent(PermissionResult(
        granted = granted,
        permanentlyDenied = !granted &&
            !activity.shouldShowRequestPermissionRationale(ACCESS_COARSE_LOCATION),
    ))
}
```

Effect handling:

- `RequestLocationPermission` → `launcher.launch(ACCESS_COARSE_LOCATION)`
- `OpenAppSettings` → `ACTION_APPLICATION_DETAILS_SETTINGS`

`CurrentLocationCard` per state:

| State | Rendering |
|---|---|
| `Idle` | Greyed-out unloaded card titled `Current Location` |
| `RequestingPermission` / `Locating` | Greyed-out card with a loading indicator |
| `PermanentlyDenied` | Greyed-out card with an "open settings" prompt; tapping opens system settings. **No dialog** |
| `Failed` | Greyed-out card with an error prompt; tapping retries |
| `Loaded` | Styled like a city card, titled `Current Location`, tapping opens Detail |

### Permission declaration

`ACCESS_COARSE_LOCATION` was added to the manifest in ticket 07.

## Tests

Extend `SearchViewModelTest` with `FakeLocationProvider` and `FakeReverseGeocoder`:

- `Idle` plus a tap → `RequestingPermission`, emitting `RequestLocationPermission`
- Granted → `Locating` → `Loaded` on success
- Denied once → back to `Idle`
- Denied permanently → `PermanentlyDenied`, where a further tap is a no-op
- Location failure → `Failed`, and a tap retries
- **Reverse geocoding failing while the forecast succeeds still yields `Loaded`** — the fallback
  works and nothing is blocked

Effects use ordered `awaitItem()`; terminal state uses `expectMostRecentItem()`.

## Done when

- `./gradlew :features:search:test :core:data:test` passes
- Manual check: without permission, tapping the card shows the system dialog; granting it fills the
  card with local weather
- After denying twice, the card shows the "open settings" prompt and tapping opens system settings
