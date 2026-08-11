# Weather Forecast — Spec

Status: ready-for-agent

An Android weather app: search for cities, see today's and the coming week's forecast, and open a
detail screen showing the next 24 hours. Clean Architecture with MVI (centralized reducer / FSM)
plus a UseCase layer, split across Gradle modules.

This document is the single source of truth for the implementation. Every decision carries its
reasoning and the options it beat, so none of them has to be re-argued while building.

---

## 1. Requirements

| ID | Requirement |
|---|---|
| R1 | Display the weather forecast for the current day |
| R2 | Display the weather forecast for the week |
| R3 | A city list where the user selects a city to view its forecast |
| R4 | Clean Architecture: MVI + UseCase |
| R5 | Detail shows the next 24 hours, with times rendered in the city's own timezone |
| R6 | **Bonus** — the first row of the search list is always a Current Location card; without permission it renders in an unloaded state and tapping it starts the `ACCESS_COARSE_LOCATION` flow; once granted, `FusedLocationProviderClient` supplies coordinates, which are reverse-geocoded into a city and then used to fetch the forecast |

### Screens

**Search** (start destination)

- `Weather` title and a search field, which wears a clear (`✕`) button while it holds text
- The first card is always Current Location
- Typing triggers geocoding; each city card shows the city name with a flag, an
  `admin1, country` subtitle, the current temperature, the condition text, `H:__° L:__°`, and a
  row of seven day cells (`Today`, `Mon`, …)
- The card background varies by `condition × isDay`
- Tapping a card opens Detail
- The `+` button visible in the reference screenshot is **out of scope**

**Detail**

- Header: city name with flag, `admin1, country` subtitle
- Hero: weather animation (Lottie)
- Current temperature, condition text, `H:__° L:__°`
- `Next 24 hours` — horizontal row of time / icon / temperature
- `Next 7 days` — vertical list of weekday / icon / low / high

---

## 2. Module structure

```
project-root
├── build-logic/               composite build, convention plugins
├── :app                       entry point, Koin assembly, NavHost
├── :features
│   ├── :search
│   └── :detail
└── :core
    ├── :domain    (pure Kotlin)  UseCases, repository interfaces, domain models
    ├── :data      (Android)      repository impls, Retrofit, DTOs, mappers
    ├── :common    (pure Kotlin)  FsmViewModel, AppDispatchers, DateFormatter, extensions
    ├── :ui        (Android)      theme, WeatherDrawableProvider, drawable/raw assets, shared widgets
    └── :testing   (pure Kotlin)  fake implementations, test-scope only
```

### Dependency direction

```
:app          ──▶ :features:search, :features:detail, :core:data, :core:domain, :core:ui, :core:common
:features:*   ──▶ :core:domain, :core:ui, :core:common
:core:ui      ──▶ :core:domain                         # WeatherCondition alone, see decision 26
:core:data    ──▶ :core:domain, :core:common
:core:domain  ──▶ (none)
:core:common  ──▶ (no project dependencies)
:core:testing ──▶ :core:domain, :core:common          # pulled in with testImplementation only
```

`:core:data` is depended on by `:app` alone, so that Koin can bind the implementations. Feature
modules cannot see it.

### Package naming

`com.interview.weatherforecast.core.{domain,data,common,ui,testing}` and
`com.interview.weatherforecast.feature.{search,detail}`.

---

## 3. Toolchain and libraries

Versions verified against authoritative Maven metadata on 2026-08-09.

| Purpose | Coordinate | Version |
|---|---|---|
| AGP | `com.android.tools.build:gradle` | 9.3.1 (existing) |
| Kotlin | | 2.4.10 (existing) |
| Gradle | wrapper | 9.5.0 (existing) |
| JDK toolchain | | **17** |
| compileSdk / minSdk / targetSdk | | 37 / 26 / 36 |
| Compose BOM | `androidx.compose:compose-bom` | 2026.06.01 (existing) |
| Lifecycle | `androidx.lifecycle:lifecycle-viewmodel` / `-compose` / `-runtime-compose` | 2.11.0 |
| Navigation | `androidx.navigation:navigation-compose` | **2.9.8** |
| DI | `io.insert-koin:koin-bom` | 4.2.2 |
| HTTP | `com.squareup.retrofit2:retrofit` | 3.0.0 |
| JSON converter | `com.squareup.retrofit2:converter-kotlinx-serialization` | 3.0.0 |
| JSON | `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.11.0 |
| OkHttp | `com.squareup.okhttp3:okhttp` | 5.4.0 |
| Coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 |
| Images | `io.coil-kt.coil3:coil-compose` / `coil-network-okhttp` | **3.5.0** |
| Animation | `com.airbnb.android:lottie-compose` | 6.7.1 |
| Location | `com.google.android.gms:play-services-location` | 21.4.0 |
| Testing | `junit:junit` 4.13.2, `kotlinx-coroutines-test` 1.11.0, `app.cash.turbine:turbine` 1.2.1 | |

**Deliberately not used**: MockK, MockWebServer, Robolectric, Accompanist, Hilt.

### build-logic convention plugins

| Plugin id | Applied to |
|---|---|
| `weather.android.application` | `:app` |
| `weather.android.library` | `:core:data`, `:core:ui` |
| `weather.android.compose` | Compose configuration, layered onto `:core:ui` and the features |
| `weather.kotlin.library` | `:core:domain`, `:core:common`, `:core:testing` |
| `weather.android.feature` | Feature modules: applies library + compose and adds `:core:domain`, `:core:common`, `:core:ui`, lifecycle-viewmodel-compose, lifecycle-runtime-compose, koin-compose-viewmodel, navigation-compose, `testImplementation(:core:testing)` and the test trio |

SDK and JDK versions live as constants inside `build-logic`, written once.

`settings.gradle.kts` enables `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")`.
`gradle.properties` gains `org.gradle.parallel=true` and `org.gradle.caching=true`.

**Every dependency uses `implementation`; `api` is forbidden.** Where a consumer genuinely needs a
transitive type, the consumer declares it — and the shared declarations live in a convention plugin,
so nothing is repeated.

---

## 4. External API (Open-Meteo)

No API key required. Two hosts, which is why the app needs **two named Retrofit instances sharing a
single `OkHttpClient`**.

| Purpose | Base URL | Endpoint |
|---|---|---|
| Weather | `https://api.open-meteo.com/` | `GET v1/forecast` |
| Geocoding | `https://geocoding-api.open-meteo.com/` | `GET v1/search` |

### Forecast requests

| Caller | Parameters |
|---|---|
| Search card | `latitude`, `longitude`, `current=temperature_2m,weather_code,is_day`, `daily=weather_code,temperature_2m_max,temperature_2m_min`, `timezone=auto`, `forecast_days=7` |
| Detail | the same, plus `hourly=weather_code,temperature_2m,is_day` and `forecast_hours=24` |

`timezone=auto` is mandatory. Without it the daily dates come back in UTC and a city in Auckland
shows the wrong day as today.

### Three traps in the forecast response

1. **`daily` and `hourly` are parallel arrays, not lists of objects.** Zip by index and let the
   **shortest** column decide the length. The arrays do arrive equal, but nothing in the format
   guarantees it — losing the last column beats an index-out-of-bounds on screen.
2. **The hourly array reaches backwards.** Its timestamps are local to the city and run from the
   city's own midnight, so roughly half of a morning request is already in the past.
3. **Trim against the provider's clock, not the device's.** `current.time` is the provider's own
   clock written in the city's zone; truncate it to the hour and use that as the front-cut anchor.

> **This project sends `forecast_hours=24`**, so the provider counts 24 entries from the current
> hour. The mapper still performs `dropWhile { it.time < anchor }.take(24)` against `current.time`
> truncated to the hour. Two layers of protection.

### Geocoding request

`name` (required), `count=100` (the provider's ceiling), `language=en`, `format=json`.

**There is no reverse-geocoding endpoint** — verified against the official docs on 2026-08-09.
A `v1/get?id=` endpoint does exist for id lookups; this project does not use it.

**A no-match response omits the `results` key entirely** (`{"generationtime_ms": 0.4}`). The DTO
field must be **both nullable and defaulted**, or an empty search becomes a crash.

Result fields: `id` (GeoNames id, the only stable key that tells two same-named cities apart),
`name` / `latitude` / `longitude` (always present), `admin1` (optional), `country` (optional),
`country_code` (optional, upper-case ISO 3166-1 alpha-2).

### Time zones

The response carries both `timezone` (an IANA zone name) and `utc_offset_seconds`. They do
different jobs:

- **Displaying** an hour or a weekday uses the zone *name*. It survives a daylight-saving change,
  which a fixed offset does not. Parsing can throw — it is a string from a service checked against a
  table baked into the device — so fall back to the offset rather than take the forecast down over a
  weekday label.
- **Converting** the hourly local timestamps into instants uses the *offset*. The provider labels
  the whole range with one `utc_offset_seconds` and keeps counting in it, so a range crossing a
  daylight-saving change neither repeats nor skips an hour. Asking the zone to re-derive the offset
  per hour moves every hour past the change by one.

`is_day` is `1` for day and `0` for night, decided by the provider. It is available **both under
`current` and as an hourly column** ("1 if the current time step has daylight, 0 at night" —
verified against the official docs on 2026-08-10), and the Detail request asks for both. There is
never any need to compute daylight from a clock: daylight is not a fixed window of the hour number,
and any `06:00..18:00` rule is wrong for most of the year outside the tropics and wrong all year
above the Arctic Circle. `daily=sunrise,sunset` would also answer the question, but it costs more
payload and hand-written boundary comparisons the provider has already done.

### Errors

Invalid parameters come back as an ordinary HTTP 400 with an error body. A successful response
carries no error flag, so every failure surfaces as a transport-level exception.

### WMO weather codes → nine conditions

| Condition | WMO codes |
|---|---|
| `CLEAR` | 0, 1 |
| `PARTLY_CLOUDY` | 2 |
| `CLOUDY` | 3 |
| `FOG` | 45, 48 |
| `DRIZZLE` | 51, 53, 55, 56, 57 |
| `RAIN` | 61, 63, 65, 66, 67, 80, 81, 82 |
| `SNOW` | 71, 73, 75, 77, 85, 86 |
| `THUNDERSTORM` | 95, 96, 99 |
| `UNKNOWN` | anything else |

Unrecognised codes fall through to `UNKNOWN` rather than throwing: a code the provider adds later
should cost one dull icon, not a crashed screen.

---

## 5. Domain layer (`:core:domain`)

Pure Kotlin. No Android, no Retrofit.

### Models

```kotlin
data class City(
    val id: Long,
    val name: String,
    val admin1: String?,
    val country: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
)

data class Coordinates(val latitude: Double, val longitude: Double)

data class CityZone(val zoneId: String, val offsetSeconds: Int)

enum class WeatherCondition {
    CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, THUNDERSTORM, UNKNOWN
}

data class CurrentWeather(
    val temperature: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val time: LocalDateTime,        // local to the city
)

data class DailyForecast(
    val date: LocalDate,            // local to the city
    val condition: WeatherCondition,
    val maxTemperature: Double,
    val minTemperature: Double,
)

data class HourlyForecast(
    val time: LocalDateTime,        // local to the city
    val condition: WeatherCondition,
    val temperature: Double,
    val isDay: Boolean,             // the provider's answer for this hour
)

// Search cards
data class CityForecast(
    val current: CurrentWeather,
    val daily: List<DailyForecast>,     // 7 entries
    val zone: CityZone,
)

// Detail
data class DetailedForecast(
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,   // 24 entries
    val daily: List<DailyForecast>,     // 7 entries
    val zone: CityZone,
)
```

### Errors

```kotlin
sealed class WeatherError : Throwable() {
    data object Network : WeatherError()
    data object NotFound : WeatherError()
    data object LocationUnavailable : WeatherError()
    data class Unknown(val detail: String) : WeatherError()
}
```

Repository implementations use
`runCatching { ... }.recoverCatching { throw it.toWeatherError() }` to map `IOException`,
`HttpException` and friends into `WeatherError`. **Retrofit types never reach domain or feature
code.**

### Repository interfaces

```kotlin
interface CityRepository {
    suspend fun searchCities(query: String): Result<List<City>>
}

interface WeatherRepository {
    suspend fun getCityForecast(lat: Double, lon: Double): Result<CityForecast>
    suspend fun getDetailedForecast(lat: Double, lon: Double): Result<DetailedForecast>
}

interface LocationProvider {
    suspend fun currentCoordinates(): Result<Coordinates>
}

interface ReverseGeocoder {
    /** Never fails. Falls back to a City named "Current Location" when lookup yields nothing. */
    suspend fun cityAt(coordinates: Coordinates): City
}
```

### UseCases (no interfaces, bound with Koin `factoryOf`)

| UseCase | Signature |
|---|---|
| `SearchCitiesUseCase` | `suspend (query: String): Result<List<City>>` |
| `GetCityForecastUseCase` | `suspend (city: City): Result<CityForecast>` |
| `GetDetailedForecastUseCase` | `suspend (city: City): Result<DetailedForecast>` |
| `GetCurrentLocationForecastUseCase` | `suspend (): Result<Pair<City, CityForecast>>` — composes `LocationProvider` → `ReverseGeocoder` → `WeatherRepository` |

**All repository access goes through a UseCase.** ViewModels never hold a repository.

---

## 6. `:core:common` (pure Kotlin)

- `FsmViewModel<State, Effect, Intent>` plus the `FsmState` / `FsmIntent` / `FsmEffect` markers.
  Ported verbatim from section 0 of the `/mvi-structure` skill's `templates.md`, package renamed.
- `AppDispatchers` interface and `AppDispatchersImpl` (`io` / `default` / `main`)
- `DateFormatter` interface and `DateFormatterImpl` — **formatting only**, producing nothing that
  needs translation:
  - `weekdayShort(date: LocalDate): String` → `"Mon"`, via `java.time`'s locale display name
  - `hourLabel(time: LocalDateTime): String` → `"15:00"`
  - **Neither method takes a zone.** With `timezone=auto` the provider already answers in the city's
    own local time, so a `LocalDate` already names the right day and re-applying a zone changes
    nothing. Zone resolution belongs to `ForecastMapperImpl.toCityZone`, where it decides a real
    value; putting it here as well only looked like it was doing work
  - Takes `java.time` types alone, so `:core:common` keeps zero project dependencies
- Kotlin extension functions

The word "Today" needs translating, so it comes from a feature's `TextProvider`, not from here.

Dependencies: `implementation("androidx.lifecycle:lifecycle-viewmodel")` (resolves to the
desktop/JVM variant), coroutines-core, koin-core. **No `api`.**

---

## 7. `:core:ui` (Android)

- `theme/` — `Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`, `Dimen.kt`. **Dark only**: `WeatherTheme`
  hard-codes the dark colour scheme and the template's `dynamicColor` and `isSystemInDarkTheme()`
  branches are removed. `:app`'s `themes.xml` is locked to dark as well.
- `Dimen` — the shared spacing scale in steps of 4dp (`spaceXs` … `spaceXl`). Screens spend
  `Dimen.spaceM` rather than a `16.dp` literal, so a gap shared by two screens is either the same
  token or a deliberate difference. The project's one `object`: "avoid `object`" guards testability,
  and a constant table has neither behaviour nor a seam to substitute.
- Providers:

```kotlin
interface WeatherDrawableProvider {
    @DrawableRes fun icon(condition: WeatherCondition, isDay: Boolean): Int
    @DrawableRes fun background(condition: WeatherCondition, isDay: Boolean): Int
    @RawRes     fun animation(condition: WeatherCondition, isDay: Boolean): Int
}

interface FlagUrlProvider {
    fun flagUrl(countryCode: String): String   // https://flagcdn.com/w40/{code.lowercase()}.png
}
```

- Shared widgets: `WeatherIcon`, `LoadingIndicator`, `ErrorState`, and `Modifier.shimmerEffect()`
  (`component/Shimmer.kt`) — a looping gradient sweep that a placeholder `Spacer` wears while its
  real content loads
- Assets: `res/drawable/*` (33 files) and `res/raw/*` (14 files), copied from
  `/Users/chenhsin/Desktop/weather-app-reference/res`

**Card composables do not live here** — only Search uses them, so they belong to `:features:search`.

### Three naming traps in the assets

1. Only five conditions have day/night variants of the **icon and animation** sets: `CLEAR`,
   `PARTLY_CLOUDY`, `CLOUDY`, `FOG`, `THUNDERSTORM`. `DRIZZLE`, `RAIN`, `SNOW` and `UNKNOWN` ship a
   single file each. **The backgrounds are the exception: all nine have both, 18 files in total.**
2. `CLOUDY` resolves to **`overcast`** in the icon and animation sets but to **`cloudy`** in the
   backgrounds. The three sets are not filename-interchangeable.
3. `THUNDERSTORM` (singular, the condition) resolves to **`thunderstorms`** (plural, the filename).

The backgrounds are full-bleed vectors larger than 200×200, which trips Android lint's
`VectorRaster` check. That guidance is about icons, so the check is suppressed here rather than
obeyed.

A condition icon carries **no content description of its own**. The condition is either spelled out
in words beside it — where a self-describing icon would make a screen reader say the same word
twice — or deliberately not said at all in dense rows of hours and days.

---

## 8. Search screen (`:features:search`)

### UiState

```kotlin
@Immutable
data class SearchUiState(
    val query: String = "",
    val currentLocationUi: CurrentLocationUi = CurrentLocationUi.Idle,
    val results: SearchResults = SearchResults.Idle,
) : FsmState

@Immutable
sealed interface SearchResults {
    data object Idle : SearchResults               // nothing searched yet
    data object Searching : SearchResults
    data object Empty : SearchResults              // searched, no matches
    data class Failed(val message: String) : SearchResults
    data class Loaded(val cards: List<CityCardUi>) : SearchResults
}

// Every state carries the card's chrome, so an unloaded card is a real card rather than a
// grey box — see decision 27.
sealed interface CityCardUi {
    val city: City
    val flagUrl: String?
    val subtitle: String               // "Tokyo, Japan"
    val backgroundRes: Int

    data class NotRequested(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
    ) : CityCardUi

    data class Loading(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
    ) : CityCardUi

    data class Failed(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
        val message: String,
    ) : CityCardUi

    @Immutable
    data class Loaded(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
        val temperature: String,       // "31°"
        val conditionText: String,     // "Partly cloudy"
        val highLow: String,           // "H:31° L:23°"
        val days: List<DayCellUi>,     // 7 entries
    ) : CityCardUi
}

@Immutable
data class DayCellUi(
    val label: String,                 // "Today" / "Mon"
    @DrawableRes val iconRes: Int,
    val high: String,                  // "31°"
    val low: String,                   // "23°"
)

// Every branch carries its own `title`, so the card renders copy rather than choosing it —
// see decision 32.
sealed interface CurrentLocationUi {
    val title: String

    // Entered, nothing asked for yet. Distinct from `Idle` so that entering the screen can be
    // reduced from here and nowhere else — see decision 31. The card sits here for as long as the
    // permission is missing, because entry does not ask for it, so it carries a title of its own
    // like every other branch — see decision 35.
    data class Init(override val title: String) : CurrentLocationUi

    // Asked once and declined. A class rather than an object so that the title a denial returns
    // the card to can come from `SearchTextProvider` — see decision 32.
    data class Idle(override val title: String) : CurrentLocationUi
    data class RequestingPermission(override val title: String) : CurrentLocationUi
    data class PermanentlyDenied(                      // shows an "open settings" prompt
        override val title: String,
        val message: String,
    ) : CurrentLocationUi
    data class Locating(override val title: String) : CurrentLocationUi
    data class Failed(override val title: String, val message: String) : CurrentLocationUi
    @Immutable
    data class Loaded(
        override val title: String,
        val city: City,
        val card: CityCardUi.Loaded,
    ) : CurrentLocationUi
}
```

The title is not one string in five places: the card names what a tap will *do* while it is unloaded
(`Request Location Permission`, `Locating…`, `Request Current Location`) and only says
`Current Location` once it holds a forecast.

`@Immutable` sits on the branch that actually holds a `List` — `CityCardUi.Loaded`, and
`CurrentLocationUi.Loaded` through it — rather than on the sealed parent, which is what §12's
"only where it is needed" asks for. `SearchResults` keeps it on the interface because every branch
of it participates in the list's recomposition.

### UiIntent

```kotlin
sealed interface SearchIntent : FsmIntent {
    // user actions
    data class QueryChanged(val query: String) : SearchIntent
    data class CardBecameVisible(val cityId: Long) : SearchIntent
    data class CardClicked(val cityId: Long) : SearchIntent        // retry, for Failed cards only
    data object CurrentLocationClicked : SearchIntent
    data object CurrentLocationEntered : SearchIntent      // only reduced from Init
    // reported back by the UI
    data class PermissionResult(val granted: Boolean, val permanentlyDenied: Boolean) : SearchIntent
    // results fed back as intents
    data class SearchSucceeded(val cities: List<City>) : SearchIntent
    data class SearchFailed(val error: Throwable) : SearchIntent
    data class ForecastLoaded(val cityId: Long, val forecast: CityForecast) : SearchIntent
    data class ForecastFailed(val cityId: Long, val error: Throwable) : SearchIntent
    data class CurrentLocationLoaded(val city: City, val forecast: CityForecast) : SearchIntent
    data class CurrentLocationFailed(val error: Throwable) : SearchIntent
}
```

### UiEffect

```kotlin
sealed interface SearchEffect : FsmEffect {
    data object RequestLocationPermission : SearchEffect
    data object OpenAppSettings : SearchEffect
}
```

Navigation does **not** travel through an effect. It goes through the UI callback
`onCityClick(city: City)` — routing pure navigation through an effect would require an artificial
state transition, which `/mvi-structure` explicitly warns against.

### Behaviour

| Aspect | Decision |
|---|---|
| Search trigger | `QueryChanged` → `onTransition` cancels the previous `searchJob`, then `delay(400)` and `searchCities(query)` |
| Blank query | No API call; `results` returns to `Idle` |
| Clearing the query | The field's `trailingIcon` is an `ic_close` `IconButton`, rendered only while `query` is not empty. It sends `QueryChanged("")` — the blank-query row above already cancels the in-flight search and returns `results` to `Idle`, so no new intent exists — see decision 33 |
| `count` | 100 |
| Forecast fetch | **Only when a card enters the viewport.** Inside the `LazyColumn` item: `LaunchedEffect(cityId) { onIntent(CardBecameVisible(id)) }` |
| Deduplication | On `CardBecameVisible`, if the card is not `NotRequested` the reducer **returns the current state** — a free no-op that never fires `onTransition`. No `requestedIds` field is needed |
| Scrolling away | In-flight requests are **not** cancelled. By the time the card returns it is already `Loaded`, and cancelling would just re-fetch on the way back |
| Card taps | Only a `Failed` card retries (`CardClicked`). `NotRequested`, `Loading` and `Loaded` all navigate to Detail |
| Unloaded card rendering | Name, flag, subtitle and a background render from the first paint. The condition is not known yet, so the background is `WeatherCondition.UNKNOWN`; the temperature block is a shimmering `Spacer`, not a spinner |
| Current Location card | Starts at `Init`. The screen fires `CurrentLocationEntered` on entry **only when the permission is already held** — entry never shows the system dialog, and without the permission the card waits in `Init` for a tap — see decisions 31 and 35. The reducer accepts that intent from `Init` alone, so the rotation and the return from Detail that fire it again are free no-ops. A tap enters the flow from `Init`, `Idle` or `Failed` |
| Loaded Current Location card | Keeps the resolved city's own name and wears a location pin in the card's top-right `rightCornerContent` slot, rather than being retitled — see decision 32 |

### Permission flow

**No `LocationPermissionChecker` is needed.** The `RequestPermission` launcher returns `granted`
immediately, without showing UI, when the permission is already held — so the launcher answers the
question. This keeps `SearchViewModel` free of any Android dependency.

Entry is the one place that cannot use the launcher for that answer, because a *missing* permission
is exactly the case where launching shows a dialog. The screen reads it directly instead and only
sends the entry intent when it is held — see decision 35:

```kotlin
LaunchedEffect(viewModel) {
    if (context.checkSelfPermission(ACCESS_COARSE_LOCATION) == PERMISSION_GRANTED) {
        viewModel.onIntent(CurrentLocationEntered)
    }
}
```

```
CurrentLocationEntered   (sent only with the permission already held)
  ├─ Init                 → RequestingPermission, emitting RequestLocationPermission
  └─ anything else        → no-op

CurrentLocationClicked
  ├─ Init / Idle / Failed → RequestingPermission, emitting RequestLocationPermission
  ├─ PermanentlyDenied    → no-op (the card opens settings from the UI layer)
  └─ anything else        → no-op

PermissionResult(granted = true)                    → Locating
PermissionResult(false, permanentlyDenied = false)  → Idle
PermissionResult(false, permanentlyDenied = true)   → PermanentlyDenied
```

On the screen side:

```kotlin
val launcher = rememberLauncherForActivityResult(RequestPermission()) { granted ->
    onIntent(PermissionResult(
        granted = granted,
        permanentlyDenied = !granted &&
            !activity.shouldShowRequestPermissionRationale(ACCESS_COARSE_LOCATION),
    ))
}
```

A `PermanentlyDenied` card opens `ACTION_APPLICATION_DETAILS_SETTINGS` when tapped. **No dialog.**

Settings reports nothing back, so a permission granted there would leave `PermanentlyDenied`
terminal and the card dead for the life of the process. The screen re-launches the request when it
resumes from that hop: the launcher answers `granted` without UI, which reaches the machine through
the `PermissionResult` transition that already exists, and a still-denied answer reduces to the same
state and is a free no-op.

---

## 9. Detail screen (`:features:detail`)

### Navigation contract

```kotlin
@Serializable
data class DetailRoute(
    val cityId: Long,
    val name: String,
    val admin1: String?,
    val country: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
)
```

The NavHost extracts the arguments, rebuilds a `City`, and passes it to the ViewModel through Koin
`parametersOf` — not through `SavedStateHandle` with `requireNotNull`.

### UiState

```kotlin
@Immutable
data class DetailUiState(
    val city: City,
    val title: String,             // "Tokyo"
    val subtitle: String,          // "Tokyo, Japan"
    val flagUrl: String?,
    val content: DetailContent,
) : FsmState

sealed interface DetailContent {
    data object Init : DetailContent               // entered, nothing asked for yet
    data object Loading : DetailContent
    data class Failed(val message: String) : DetailContent
    @Immutable
    data class Content(
        val temperature: String,
        val conditionText: String,
        val highLow: String,
        @RawRes val heroAnimationRes: Int,
        val hours: List<HourCellUi>,   // 24
        val days: List<DayRowUi>,      // 7
    ) : DetailContent
}

@Immutable
data class HourCellUi(val label: String, @DrawableRes val iconRes: Int, val temperature: String)

@Immutable
data class DayRowUi(val label: String, @DrawableRes val iconRes: Int, val low: String, val high: String)
```

`@Immutable` sits on `Content`, the one branch holding a `List`, rather than on the sealed parent —
the same placement decision 27 settled for `CityCardUi`.

The city header (name, subtitle, flag) renders during `Init` and `Loading` — that data arrived with
the navigation argument.

### Behaviour

- The screen fires `Load` on entry: `LaunchedEffect(viewModel)` in the **stateful** `DetailScreen`
  overload. The stateless `DetailScreen(uiState, …)` stays pure presentation and never launches an
  effect — see decision 28
- `Init` → `Load` → `Loading` → `GetDetailedForecastUseCase` → `Content` / `Failed`
- **`Load` may only leave `Init`.** From any other state the reducer returns the state unchanged,
  which is a free no-op that never reaches `onTransition`. That is what stops a configuration change
  re-fetching over an already-loaded ViewModel. `Retry` is the intent that reloads from anywhere
- `Init` and `Loading` both render a **shimmer skeleton** — hero, temperature block, an hour row and
  seven day rows — using `Modifier.shimmerEffect()` from `:core:ui`, not a spinner
- On failure, a full-screen error state (`ic_offline`, a message, a Retry button); `Retry` re-runs
- **No pull-to-refresh and no local clock**

---

## 10. Time handling

**The app never reads the device clock.** That makes every unit test immune to when it runs.

| Question | Source |
|---|---|
| Which day is "Today"? | `daily[0]` — with `timezone=auto`, the provider's first day *is* the city's today |
| Where do the next 24 hours start? | `current.time`, the provider's clock |
| Hour and weekday labels | The local timestamps already in the response |

**Formatting happens in the ViewModel and `UiState` holds strings.** Composables perform no data
transformation (`/mvi-structure` rule 5). Temperatures are always Celsius; there is no unit toggle.

---

## 11. Testing

`:core:testing` (pure Kotlin, pulled in with `testImplementation` only) provides
`FakeCityRepository`, `FakeWeatherRepository`, `FakeLocationProvider`, `FakeReverseGeocoder`, and a
`MainDispatcherRule` / `TestAppDispatchers`.

Fakes rather than mocks — the project rule "avoid `object`, because it makes testing harder" points
the same way, and MockK is deliberately absent.

| Location | Coverage |
|---|---|
| `:core:data` | **Mappers**: parallel arrays collapsing to the shortest column, `is_day` included; the hourly front cut; `take(24)`; `is_day` mapping 1 → day and 0 → night; WMO → nine conditions including the `UNKNOWN` fallback; a geocoding response with no `results` key; zone-name parse failure falling back to the offset |
| `:features:search` | `SearchViewModel`: the card state machine, `CardBecameVisible` deduplication, debounce cancelling the previous query, blank queries, the three permission branches, the current-location flow, and the entry guard — re-entering never re-asks, while a tap still does |
| `:features:detail` | `DetailViewModel`: `Init` → `Loading` → `Content` / `Failed`, Retry, the guard that keeps a repeated `Load` from re-fetching, and hourly cells following the forecast's own `isDay` |

Tools: JUnit4, `kotlinx-coroutines-test`, Turbine. A `StateFlow` replays its current value and emits
intermediate states, so terminal state is always asserted with **`expectMostRecentItem()`**; effects
(a `Channel`) use ordered `awaitItem()`.

**Colours and string contents are not asserted** — only state transitions and structure.
No repository-implementation tests (they are `runCatching` plus a mapper call) and no Compose UI
tests.

---

## 12. Implementation rules

- **Every class except UseCases has an interface plus an implementation** suffixed `Impl`.
  **Avoid `object`** — it makes testing harder.
- **Interface and implementation live in separate files**: `TextProvider.kt`, `TextProviderImpl.kt`.
- **No hard-coded strings.** Text comes from a `TextProvider` whose implementation injects the
  application context and calls `getString`. **One provider per feature**
  (`SearchTextProvider`, `DetailTextProvider`), each with its own `strings.xml`. Error copy and the
  `31°` format are duplicated across the two features on purpose.
- **Drawables come from `WeatherDrawableProvider`**, never `R.drawable.*` inside a composable.
  `@Preview` bodies are exempt, as they are from the no-hard-coded-strings rule above: a preview is
  tooling, not shipped UI. Every preview is wrapped in `WeatherTheme { }`, because the app is dark
  only and an unwrapped preview renders against Material's default light palette.
- **`@Immutable` only where it is needed** — data classes holding a `List` or `Map` that take part
  in Compose recomposition.
- **Few comments.** Where an explanation is warranted, two lines is the maximum.
- Koin: dependencies with `singleOf`, UseCases with `factoryOf`, ViewModels with `viewModelOf`.
  Each module owns a `di/xxxModule.kt`; `:app`'s `Application` assembles them.
- **No DataSource layer.** The Retrofit API interface is consumed directly by the repository
  implementation. The agreed module responsibilities list only "repository impl, Retrofit, API
  response, mapper", and an extra forwarding layer buys nothing in testing or substitution here.
- The eight MVI rules hold throughout: a pure `reduce`; side effects only in `onTransition`;
  results-as-intents; state as `StateFlow` and effects as `Channel`; no business logic in the UI;
  `UiState` as pure data; UseCase → Repository; terminal state asserted with
  `expectMostRecentItem()`.

---

## 13. Decision log

Each entry records what was chosen and what it beat.

| # | Decision | Reasoning and rejected options |
|---|---|---|
| 1 | build-logic with convention plugins | Rejected `subprojects {}` (breaks configuration-cache project isolation) and per-module duplication (version drift) |
| 2 | kotlinx.serialization | Rejected Moshi (another KSP processor) and Gson (bypasses constructors, so non-null fields can be null at runtime) |
| 3 | `Result<T>` carrying a sealed `WeatherError` | Rejected a bare `Result` (the UI would have to `instanceof` Retrofit types to tell failures apart, leaking the data layer) and a custom `Outcome` (would need hand-written `map`/`flatMap`/`fold`) |
| 4 | Two forecast models | Rejected a nullable `hourly` (the type would not stop Detail from rendering an empty list) and always fetching hourly (N search cards × 168 entries) |
| 5 | `forecast_hours=24` plus a defensive trim | Rejected trusting the provider alone (an afternoon open would show past hours if it still counted from midnight) and trimming everything ourselves (7× the payload) |
| 6 | ViewModel formats, `UiState` holds strings | Rejected formatting in composables (violates MVI rule 5; the formatter would need a CompositionLocal and the tests would become UI tests) |
| 7 | Lazy per-card forecast fetch in Search | Chosen by the user, replacing the original proposal of eagerly fetching everything with bounded concurrency |
| 7a | `LaunchedEffect`, no cancellation on scroll-away | Rejected `DisposableEffect` cancellation (needs a hand-managed `Map<String, Job>` and re-fetches on the way back) and deriving visibility from `LazyListState` (puts non-trivial logic in the screen layer) |
| 7b | Only `Failed` cards retry; everything else navigates | The city is already in hand when geocoding returns, and Detail fetches again anyway, so blocking the user buys nothing |
| 7c | 400 ms debounce with `count=100` | Lazy fetching made a large `count` cheap, and a short list is how an uncommon city becomes unfindable |
| 8 | One data class with sealed sub-fields | Rejected a top-level sealed `UiState` (every branch would have to carry `query` and `currentLocation`) and a flat bag of flags (permits illegal combinations) |
| 9 | Type-safe route carrying the full city | Rejected lat/lon/name only (no flag, no subtitle) and a shared repository holding the selected city (cleared by process death). Note: `v1/get?id=` exists, but carrying the fields saves a round trip |
| 10 | No local clock | Which in turn removed every dependency on device time, so `:core:common` needs no `Clock` interface |
| 11 | Full-screen error with Retry on Detail | Rejected pull-to-refresh (an extra `isRefreshing` intermediate state) and a Snackbar alone (leaves a permanently spinning screen with no way out) |
| 12 | `ReverseGeocoder` with a fallback | Open-Meteo has no reverse endpoint (verified). Android's `Geocoder` returns nothing on emulators and non-GMS devices, so failure must fall back rather than block |
| 13 | `PermanentlyDenied` prompts "open settings" in the card | Rejected a dialog (an extra layer of interaction) and doing nothing (after the second denial the card looks broken). Consequence: `:core:ui` needs no shared dialog |
| 14 | `getCurrentLocation` only, resuming `null` on any failure | Implemented from the sample the user supplied. Swallowing `SecurityException` also settles the race where permission is revoked between the check and the call |
| 15 | Current Location fetches only on tap | Rejected fetching on screen entry — `getCurrentLocation` is a real fix with real cost and several seconds of latency |
| 16 | No `LocationPermissionChecker` | The launcher returns `granted` immediately when the permission is already held, so the checker is redundant. One fewer interface, implementation and fake, and the ViewModel stays free of Android |
| 17 | Coil with remote flags from flagcdn | Coil was requested. Every weather image is a vendored vector, so Coil had nothing to load; remote flags give it real work |
| 18 | Lottie for the Detail hero only | Animated card backgrounds were measured to triple scroll jank and redraw every card at 60fps, but animation is affordable for one hero element on a screen someone sits and reads |
| 19 | One `TextProvider` per feature | Rejected a single global provider (it would grow past 20 methods, and `:core:ui` would end up knowing every feature's copy — the dependency pointing the wrong way) |
| 20 | `:core:ui` holds only what is genuinely shared | The card is used by Search alone; abstracting it for the sake of the architecture diagram buys nothing |
| 21 | Test mappers and both ViewModels | Rejected ViewModels only (the array traps the API notes spend three sections warning about would go unguarded) and adding MockWebServer or Compose UI tests (cost above benefit) |
| 22 | `:core:common` stays pure Kotlin and uses `implementation` | The user asked to avoid `api`. Feature modules already declare lifecycle-viewmodel-compose, and the shared declaration lives in a convention plugin. Rejected `compileOnly` (`:core:common`'s own tests would lose the type) and splitting out an `FsmStore` (breaks "the ViewModel extends FsmViewModel" and adds a forwarding layer per screen) |
| 23 | Dark theme only | The eighteen backgrounds keep their sky dark everywhere so that white text clears contrast anywhere the motif is not — their source comments cite a `WeatherCardContrastTest` guarding it. A light theme would need a whole set of assets that does not exist |
| 24 | `spec.md` plus implementation tickets | Follows the repo convention in `docs/agents/issue-tracker.md` |
| 25 | Stop and report after every ticket | Smallest loss when a direction turns out wrong, especially across build-logic and the MVI skeleton |
| 26 | `:core:ui` depends on `:core:domain` | `WeatherDrawableProvider` is declared in terms of `WeatherCondition` (§7), which the table above originally forbade — the table was drawn before that interface existed. The dependency is inward, `implementation`, and onto a zero-dependency pure-Kotlin module, so it costs nothing; the rule worth keeping is that domain knows nothing of UI, and that one holds. Rejected: a parallel `WeatherDrawableType` enum in `:core:ui` (the `WeatherCondition` → `WeatherDrawableType` mapping can only live where both are visible, i.e. duplicated in both features); splitting the artwork into its own module (every consumer — both features *and* `:app`, which needs `uiModule` for DI — would take both halves, so the boundary would be bookkeeping, and §20 already rules against structure for the diagram's sake); declaring the interface in `:core:domain` (the implementation still needs `R`, so `:core:ui → :core:domain` survives, and domain starts handing out Android resource ids); the same with the implementation in `:core:data` (trades one legal inward edge for a sideways `:core:data → :core:ui` between two outer rings, and files artwork naming under the Retrofit module) |

| 27 | The card's chrome is hoisted onto `CityCardUi` itself, and a loading card shimmers | Every state now carries `flagUrl`, `subtitle` and `backgroundRes`, which the ViewModel can fill from the `City` alone — none of them waits on the forecast. So a card that has not loaded draws the real card (name, flag, subtitle, background) with only the weather block shimmering, instead of the grey box with a centred spinner it drew before. The forecast supplies just the condition-dependent parts, so arrival changes the background and fills the weather block rather than replacing the whole card. Rejected: keeping the chrome only on `Loaded` (the unloaded card had nothing to show but a name, and the list visibly re-laid-out as each card landed) and a `CardChrome` value type shared by the four branches (one more type for four fields the interface already names). Consequence: `@Immutable` moves off the `CityCardUi` and `CurrentLocationUi` interfaces onto the `Loaded` branches, which are the ones holding a `List`; and `LoadingIndicator` is no longer used by a card, only by the screen's `Searching` state |

| 28 | Detail gains a `DetailContent.Init` state, and the screen fires `Load` from the stateful overload | The original `init { onIntent(Load) }` could not work: with `content = Loading` as the initial state, `Load` reduced to an unchanged state, and `FsmViewModel` drops those without firing `onTransition`, so the first fetch never ran. `Init` makes `Init → Loading` a real transition, so the load goes through the intent path like every other one. Rejected: fetching straight from the ViewModel's `init` (works, but leaves `Load` dead code and puts the one un-intent-driven side effect in the feature); putting the `LaunchedEffect` in the stateless `DetailScreen(uiState, …)` branch for `Init` (the stateless composable is meant to be pure presentation, and a `@Preview` would fire the intent). Consequence: `Load` must be guarded to leave `Init` only, or `LaunchedEffect(viewModel)` re-fetches after every configuration change — the guard lives in the reducer, not the UI, matching how `CardBecameVisible` is deduplicated in Search |
| 29 | `Init` and `Loading` render a shimmer skeleton rather than a spinner | Matches decision 27's reasoning on the Search card: the screen's shape is known before its data is, so drawing that shape beats a centred spinner and stops the layout jumping when the forecast lands. `LoadingIndicator` is consequently used by Search alone |

| 30 | `is_day` is requested per hour, not inferred from the hour number | The Detail hour cells originally wore the daytime icon unconditionally, because `HourlyForecast` carried no daylight flag — 03:00 drew a sun. Rejected: deriving it from the timestamp (`hour in 6..17`), which is wrong for most of the year outside the tropics and all year above the Arctic Circle, and which re-derives from a clock exactly what §4 says the provider already answers; and `daily=sunrise,sunset` (more payload, plus a hand-written boundary comparison). The column rides the existing parallel-array machinery, so the shortest-column collapse and the front cut cover it unchanged. Note this does **not** apply to the *daily* rows in either screen: a row summarising a whole day wears the daytime icon by convention, and there is no night to pick |
| 31 | **Reverses decision 15**: the screen fires `CurrentLocationClicked` on entry, so the card asks for the permission without a tap | Decision 15 kept the fix behind a tap because `getCurrentLocation` costs power and several seconds. What it did not weigh: the card is the *first row of the start destination*, and an unloaded first row that only fills in if you happen to tap it is a feature most users never find. The cost decision 15 was protecting is only paid once the permission is granted — a denied or never-granted permission returns immediately and asks for no fix at all. Consequence: the system permission dialog now appears on first launch with no user action preceding it, which is the real price of this reversal and the thing to revisit if it tests badly. Only who sends the first intent changed. "On entry" fires on every entry — a rotation and a return from Detail both rebuild the screen over a surviving ViewModel — so the intent it sends, `CurrentLocationEntered`, is reduced from `Init` and nowhere else. That guard is decision 28's, in the reducer rather than the UI, and it is why `Init` exists apart from the `Idle` a denial returns to: without it a user who declined once is asked again on every rotation. A tap stays deliberate and is honoured from `Init`, `Idle` or `Failed` |
| 32 | The card's copy moves onto `CurrentLocationUi`, and the loaded card keeps the city's name plus a pin | Two changes with one cause. **Copy**: the card previously took `title` and `permissionDeniedPrompt` as parameters and picked between them by state, which is a composable choosing text — §10 says the ViewModel formats and `UiState` holds strings, so the strings moved onto the branches. That also let the title stop being one word for five different situations. **The pin**: overriding `CityWeatherCard`'s title to read `Current Location` threw away the city name the geocoder had just resolved — the user learned less from a loaded card than from an unloaded one. A `rightCornerContent` slot on the card carries a location pin instead, so the card says both. Rejected: a `isCurrentLocation: Boolean` flag on `CityCardUi` (the card would then own the pin's meaning, and Search's only other consumer would carry a field that is always false). Consequence: `Idle` had to stop being a `data object` — denying the permission once returns the card there, and as an object its title could only be a hard-coded `""`, so the card rendered a pin and no text at all. Decision 35 later applied the same reasoning to `Init`, for the same reason: it stopped being transient, so it stopped being an object |

| 33 | The search field's clear button sends `QueryChanged("")` rather than a `QueryCleared` intent of its own | Clearing is the blank query the machine already handles: the reducer returns `results` to `Idle` and `onTransition` cancels the in-flight `searchJob`, which is exactly what the button has to do. A dedicated intent would have reduced and transitioned identically, so it would have been a second name for one transition — and the reducer's `when` would carry two branches that must not drift apart. Rejected: `QueryCleared` (above); clearing the text in the composable with local state (the query lives in `UiState`, and §12 keeps the composable free of state the machine owns). The button's `contentDescription` goes through `SearchTextProvider.clearQuery` like every other string this feature renders, and it is rendered only while `query` is non-empty, so nothing invites a tap that would do nothing. Focus and the keyboard are deliberately left alone: clearing is not a decision to stop typing, and a `FocusRequester` in the screen would be UI state the machine cannot see |

| 34 | **Amends decision 14**: a `SettingsClient` gate in front of the fix, and a 10s duration on it | Decision 14 read every empty answer as one thing, which left the commonest failure indistinguishable and the slowest one unbounded. **The gate**: with the system location setting off, `getCurrentLocation` neither throws nor fails — it reports the same empty result as a fix that was merely unlucky, after waiting the full duration to do it. `SettingsClient.checkLocationSettings` answers immediately, needs no permission, and is asked before the permission flow's fix is attempted at all. **The duration**: `CurrentLocationRequest.setDurationMillis(10_000)` closes finding 1 of ticket 08 — the spec's "no timeout" meant a fix that never landed left the card in `Locating`, which ignores taps, so the only way out was restarting the process. Both failures still resolve to `LocationUnavailable`: the card falls to `Failed`, whose tap retries. Rejected: surfacing `ResolvableApiException` so the card can offer the system "turn on location" dialog (the correct UX, and the thing to build next — it needs an `Activity`, an `IntentSender` effect, and a result contract, so it is a feature rather than the fix this was); a distinct `WeatherError.LocationDisabled` (nothing renders it differently yet, so it would be a branch no user can see — it is worth adding *with* the resolution dialog, not before); relying on the duration alone and dropping the gate (10 seconds of spinner to learn what is knowable in zero). The check's `LocationRequest` is the one-shot request restated — `SettingsClient` speaks only the streaming type, and only the priority decides its answer |
| 35 | **Amends decision 31**: entry sends `CurrentLocationEntered` only when the permission is already held, so a launch never raises the system dialog | Decision 31 named its own price — "the system permission dialog now appears on first launch with no user action preceding it, which is the thing to revisit if it tests badly". It tests badly: the first thing a new install does is interrupt itself with a dialog about a card the user has not looked at yet, and a dialog nothing on screen has explained is the one most likely to be dismissed for good. Decision 31's actual gain — that the card fills itself in rather than waiting to be discovered — is kept whole for everyone who has already granted the permission, which after the first run is everyone who ever will. `Context.checkSelfPermission` is the read; it needs no new dependency at minSdk 26. The gate is in the screen rather than the reducer because the question is Android's, and it is the one Android question the launcher cannot answer silently — a held permission it answers without UI, a missing one only by asking. Rejected: giving `CurrentLocationEntered` a `permissionGranted: Boolean` and branching in the reducer, so a missing permission lands in `Idle` and the card reads "Request Location Permission" (the truer state machine, and the card would say what a tap does — rejected as the larger change for a first-run-only difference); asking on entry but only after a rationale sheet (a second surface to design and write, for a permission a tap on the card already explains). **Consequence**: `CurrentLocationUi.Init` is no longer transient — without the permission the card sits in it until it is tapped — so it stopped being a `data object` with a blank title and became `data class Init(val title: String)`, exactly as decision 32 did to `Idle` and for the same reason. `SearchViewModel` builds its initial state with `Init(text.requestLocationPermission)` from the constructor, the way `DetailViewModel` builds its header, so the first row of a fresh install reads "Request Location Permission" rather than showing a pin and no text. `SearchUiState`'s default argument keeps `Init("")` because no `SearchTextProvider` reaches a default argument; nothing but previews and stateless-screen tests ever sees it |

### One correction

An earlier claim that geocoding has no by-id endpoint was wrong: `v1/get?id=` exists. Decision #9
stands, but its reasoning is "saves a network round trip and survives process death" rather than
"there is no alternative".
