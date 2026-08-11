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

## Comments

**2026-08-10 — implemented in `088eb7a`.**

Built as specified. `./gradlew build` passes: 17 `SearchViewModelTest` cases (8 new), every other
module's tests, and lint across all modules.

Two notes on things the spec settled that the implementation had to bend around:

- **`ACCESS_COARSE_LOCATION` needs `@SuppressLint("MissingPermission")`** on the `getCurrentLocation`
  call. Lint wants the permission proven at the call site; the `SecurityException` branch the spec
  prescribes *is* that proof, so the check is suppressed rather than obeyed — the same call the spec
  made for `VectorRaster` on the backgrounds.
- **`PermanentlyDenied` was terminal.** Settings reports nothing back, so a permission granted there
  never reached the machine and the card stayed dead for the life of the process. The screen now
  re-asks on the way back from Settings, which delivers the answer through the existing
  `PermissionResult(granted = true)` transition. The reducer's `CurrentLocationClicked` table is
  untouched.

### Revisions after review

The card was then reworked, and `spec.md` revised to match — decisions **31** and **32**:

- **The screen asks on entry, not on a tap.** Reverses decision 15. The card is the first row of the
  start destination, and one that only fills in if you happen to tap it is a feature most users never
  find. Price: the system permission dialog now appears on first launch with nothing preceding it.
- **Copy moved onto `CurrentLocationUi`.** Each branch carries its own `title`, so the card renders
  strings rather than picking between two parameters by state — which is what §10 asks for. The
  title now names what a tap will do instead of reading `Current Location` in all five states.
- **A loaded card keeps the city's name and wears a pin.** Retitling it `Current Location` threw away
  the name the geocoder had just resolved; `CityWeatherCard` gained a `rightCornerContent` slot
  instead.
- `SearchUiState.currentLocation` is now `currentLocationUi`.
- **`Idle` is a `data class`, not a `data object`.** Denying the permission once returns the card
  there, and an object's title could only be a hard-coded `""` — the card rendered a pin and no text
  at all. It now carries `SearchTextProvider`'s wording like every other branch. `RequestingPermission`
  also stopped showing the spinner: the system dialog is up, so there is nothing to wait on yet.

### Three findings left unactioned, because the spec decides them

1. ~~**No timeout on the fix**~~ — **actioned, see below.** (spec: "**No timeout**").
   `getCurrentLocation` sets no duration limit, and `Locating` ignores taps, so a fix that never
   lands leaves the card spinning with no way out but restarting the process.
   `CurrentLocationRequest.Builder().setDurationMillis(...)` would let it fall to `Failed` and be
   retried.
2. **A dismissed *first* permission dialog reads as permanently denied.** The spec gives the
   expression verbatim; `shouldShowRequestPermissionRationale` returns `false` both before the first
   ask and after the last, so dismissing the dialog with Back — rather than choosing Deny — jumps the
   card straight to the "open settings" prompt. Recoverable now that the settings hop re-asks, but
   the prompt is wrong. A remembered "has asked before" flag would separate the two.
3. **`SearchEffect.OpenAppSettings` is unreachable.** The spec has the reducer no-op on
   `PermanentlyDenied` and the card open settings from the UI layer, so nothing emits the effect. Its
   `when` branch is wired to the same helper the card uses. Worth deleting from the contract, which
   is ticket 05's.

### The entry guard, added afterwards

Decision 31's "ask on entry" was at first a `LaunchedEffect` keyed on the lifecycle owner and
guarded by `is Idle`. Both halves of that were wrong: a rotation builds a new lifecycle owner, and
returning from Detail recomposes the screen over a `SearchViewModel` that outlived it, so a user who
had declined once — and was therefore sitting in `Idle` — got the system dialog again on every
rotation and every trip back from Detail, until they granted it or declined a second time.

Fixed with the shape decision 28 already settled for Detail. `CurrentLocationUi.Init` is now the
initial state and `Idle` means "asked once, declined"; a new `CurrentLocationEntered` intent is
reduced from `Init` and nowhere else, so every later entry is a free no-op. The guard is in the
reducer, not the screen. A tap is deliberate and still leaves `Init`, `Idle` or `Failed`.

Two tests hold it down: re-entering after a decline emits nothing, and a tap from that same state
still asks.

### The system location setting, handled afterwards — decision **34**

Granting the permission is not the same as the device being able to find you, and the card treated
it as if it were. With the system location setting off, `getCurrentLocation` does not throw and does
not fail — it reports the same empty result as a fix that was merely unlucky. Combined with the
spec's "no timeout" that meant the commonest reason for no fix produced an unbounded spinner.

`LocationProviderImpl` then took a `SettingsClient` and asked `checkLocationSettings` before
attempting a fix; failure — a setting the user could turn on, or a capability this device does not
have — resolves to `LocationUnavailable` without waiting. Finding 1 above is closed at the same
time: the fix carries `setDurationMillis(10_000)`, so one that never lands drops the card to
`Failed`, where a tap retries.

What this deliberately does *not* do is offer to fix it. `checkLocationSettings` fails with a
`ResolvableApiException` carrying the system "turn on location" dialog, and showing it is the right
UX — but it needs an `Activity`, an `IntentSender` effect and a result contract, and it wants a
`WeatherError.LocationDisabled` to render against. That is the next ticket, not this fix. Until then
a user with location switched off sees the generic failure and a tap that cannot succeed.

### Entry stops asking — decision **35**, amending 31

Decision 31 named its own price: the system dialog appeared on first launch with nothing preceding
it, "the thing to revisit if it tests badly". It does. A fresh install interrupted itself with a
dialog about a card the user had not looked at yet, and a dialog nothing on screen has explained is
the one most likely to be dismissed for good — which, per finding 2 above, reads as permanently
denied.

`SearchScreen` now reads the permission before sending the intent, and sends it only when it is
already held:

```kotlin
LaunchedEffect(viewModel) {
    if (context.hasLocationPermission()) {
        viewModel.onIntent(SearchIntent.CurrentLocationEntered)
    }
}
```

`Context.checkSelfPermission` is the read — no new dependency at minSdk 26. The gate is in the
screen rather than the reducer because the question is Android's, and it is the one Android question
the launcher cannot answer silently: a held permission it answers without UI, a missing one only by
asking. Nothing in the contract, the reducer or the ViewModel's tests changed, and decision 31's
gain survives intact for anyone who has granted the permission — which, after the first run, is
everyone who ever will.

**What that opened, and how it was closed.** `CurrentLocationUi.Init` is no longer transient: without
the permission the card stays there until it is tapped, and as a `data object` its title could only
be a hard-coded `""`, so the first row of a fresh install was a location pin with no text beside it.
`Init` is now `data class Init(val title: String)` — decision 32's move on `Idle`, for decision 32's
reason — and `SearchViewModel` builds its initial state from the constructor:

```kotlin
) : FsmViewModel<SearchUiState, SearchEffect, SearchIntent>(
    SearchUiState(currentLocationUi = CurrentLocationUi.Init(text.requestLocationPermission)),
) {
```

That is `DetailViewModel`'s shape, which already builds its header the same way. `SearchUiState`'s
default argument stays `Init("")` — no `SearchTextProvider` reaches a default argument — and only
previews and the stateless-screen tests ever see it.

Two tests hold it: the ViewModel's initial state carries the provider's wording, and an `Init` card
renders that wording and stays tappable.
