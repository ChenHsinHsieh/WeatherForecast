# 02 — :core:domain

Status: ready-for-agent
Blocked by: 01

The pure-Kotlin domain layer: models, errors, repository interfaces, UseCases. No Android, no
Retrofit.

## Scope

Build what spec section 5 describes.

### Models (`model/`)

`City`, `Coordinates`, `CityZone`, `WeatherCondition` (nine values), `CurrentWeather`,
`DailyForecast`, `HourlyForecast`, `CityForecast`, `DetailedForecast`.

Plain data classes throughout, with no `@Immutable` — that annotation belongs to Compose, and the
domain does not know Compose exists.

### Errors (`model/WeatherError.kt`)

`sealed class WeatherError : Throwable()` with four subtypes: `Network`, `NotFound`,
`LocationUnavailable`, `Unknown(detail)`.

### Repository interfaces (`repository/`)

`CityRepository`, `WeatherRepository`, `LocationProvider`, `ReverseGeocoder`; signatures in the
spec.

`ReverseGeocoder.cityAt()` deliberately **does not return a `Result`** — it promises never to fail
and falls back to a `City` named "Current Location". State that promise in the interface KDoc, in
two lines or fewer.

### UseCases (`usecase/`)

`SearchCitiesUseCase`, `GetCityForecastUseCase`, `GetDetailedForecastUseCase`,
`GetCurrentLocationForecastUseCase`.

- **No interfaces** — this is the one exception in the project rules
- Shape: `class XxxUseCase(private val repo: ...) { suspend operator fun invoke(...) = ... }`
- `GetCurrentLocationForecastUseCase` is the only one with real logic:
  `LocationProvider.currentCoordinates()` → `ReverseGeocoder.cityAt()` →
  `WeatherRepository.getCityForecast()`, returning `Result<Pair<City, CityForecast>>` and
  short-circuiting when coordinates fail

### DI (`di/domainModule.kt`)

UseCases bound with `factoryOf(::XxxUseCase)`.

## Done when

- `./gradlew :core:domain:build` passes
- `./gradlew :core:domain:dependencies` shows no `com.android.*`, `androidx.*` or `retrofit`
- No tests in this ticket — the UseCases are covered transitively by the ViewModel tests in 05 and
  06

## Comments

### Implemented — 2026-08-09

Both "Done when" checks pass:

- `./gradlew :core:domain:build` — BUILD SUCCESSFUL; `./gradlew build` across every module also green
- `./gradlew :core:domain:dependencies` resolves to `kotlin-stdlib` and `koin-core` alone on both
  the compile and the runtime classpath — zero `com.android.*`, `androidx.*` or `retrofit`

Twenty files: nine models plus `WeatherError`, four repository interfaces, four UseCases and
`di/domainModule.kt`. Every model field name, type and declaration order follows spec §5 verbatim,
no `@Immutable` anywhere, and the UseCases are the ticket's one interface-free exception.

`:core:domain` gained its only dependency, koin-core via the BOM, both `implementation`. That makes
`domainModule`'s `Module` type a public return type backed by a non-transitive dependency — which is
the "no `api`" rule working as intended: `:app`, the only consumer, declares koin itself.

**One change of substance during review.** `GetCurrentLocationForecastUseCase` now fetches with the
`LocationProvider`'s own coordinates rather than the geocoded `City`'s:

```kotlin
val city = reverseGeocoder.cityAt(coordinates)
return weatherRepository.getCityForecast(coordinates.latitude, coordinates.longitude)
```

`ReverseGeocoder` promises never to fail and falls back to a `City` named "Current Location"
(decision #12), so its coordinates are a value this module cannot constrain. Reading them back would
make the current-location card depend on how ticket 08 happens to build that fallback. The device
coordinates are invariant to it, and spec R6 reads "supplies coordinates, which are ... used to
fetch the forecast".

**Constraint this hands to ticket 08**: the fallback `City` must still carry the *real* coordinates,
because the `City` in the returned pair is what Search puts on the card and what the navigation
route carries into Detail — and Detail fetches from the city's lat/lon. The UseCase no longer
depends on that, but the Detail screen does.

Two-axis review, both axes clean otherwise. Spec: nothing missing, nothing partial, no scope creep
beyond KDocs inside §12's two-line ceiling. Standards: no hard violation — no `api`, no project
dependencies, English throughout, `factoryOf` for every UseCase.

One standards observation left deliberately unactioned: `platform(libs.koin.bom)` +
`libs.koin.core` will repeat in `:core:common` (ticket 04), and spec §3 says shared declarations
belong in a convention plugin. With one consumer today, moving it into
`KotlinLibraryConventionPlugin` would also hand koin to `:core:testing`, which does not want it.
**Ticket 04 should make that call** once there are two consumers.

The review also flagged, and the repo's own spec overrides, that `WeatherRepository` takes
`lat: Double, lon: Double` while `Coordinates` exists unused beside it, and that
`GetCityForecastUseCase` / `GetDetailedForecastUseCase` are the same one-line delegation twice.
Spec §5 prescribes both verbatim; changing either needs a spec amendment, not a unilateral edit.

No tests, as the ticket directs.

### Amendment (2026-08-10, from ticket 06)

`HourlyForecast` gains `val isDay: Boolean` — the provider's own answer for that hour. Detail's hour
cells need a day/night icon, and inferring it from the hour number is wrong outside the tropics.
Spec §5 and decision 30 updated.
