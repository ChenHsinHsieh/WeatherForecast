# WeatherForecast

An Android weather app: search for a city, read today's conditions and the coming week from the
result card, and open a detail screen for the next 24 hours — every time rendered in the city's own
timezone rather than the device's.

Clean Architecture with MVI (centralized reducer / FSM) plus a UseCase layer, split across Gradle
modules. Weather comes from [Open-Meteo](https://open-meteo.com/en/docs), which needs no API key, so
a fresh clone builds and runs with nothing to configure.

The full specification — every decision with the reasoning and the options it beat — is
[`.scratch/weather-forecast/spec.md`](.scratch/weather-forecast/spec.md). The external tools,
services and assets the project was built with are in [`TOOLS.md`](TOOLS.md).

---

## Screens

**Search** (start destination)

- A search field that wears a clear (`✕`) button while it holds text; typing geocodes after a 400 ms
  debounce.
- The first row is always a **Current Location** card. It asks for `ACCESS_COARSE_LOCATION` on entry,
  and once granted resolves coordinates through `FusedLocationProviderClient`, reverse-geocodes them
  into a city, and fetches that city's forecast.
- Each city card shows the name with a country flag, an `admin1, country` subtitle, the current
  temperature, the condition text, `H:__° L:__°`, and a row of seven day cells. The card's
  background art varies by `condition × isDay`.
- A card's forecast is fetched only when the card enters the viewport, and an unloaded card still
  draws its name, flag, subtitle and background — only the weather block shimmers.

**Detail**

- Header: city name with flag and the `admin1, country` subtitle, both carried in on the navigation
  argument so they render before any network call returns.
- Hero: the condition as a Lottie animation.
- Current temperature, condition text, `H:__° L:__°`.
- `Next 24 hours` — a horizontal row of time / icon / temperature.
- `Next 7 days` — a vertical list of weekday / icon / low / high.
- Loading draws a shimmer skeleton of that shape; failure draws a full-screen error with Retry.

The app is **dark theme only**, and temperatures are always Celsius.

---

## Project structure

```
WeatherForecast
├── build-logic/            composite build — the five convention plugins
├── app/                    entry point, Koin assembly, NavHost
├── features/
│   ├── search/             Search screen
│   └── detail/             Detail screen
├── core/
│   ├── domain/             pure Kotlin — models, repository interfaces, UseCases
│   ├── data/               Android — repository impls, Retrofit, DTOs, mappers, location
│   ├── common/             pure Kotlin — FsmViewModel, AppDispatchers, DateFormatter
│   ├── ui/                 Android — theme, drawable/raw assets, providers, shared widgets
│   └── testing/            pure Kotlin — fakes and test rules, test-scope only
├── docs/                   release-build notes and the agent conventions
└── .scratch/               the specification and its implementation tickets
```

### Modules

| Module | Type | What lives in it |
| --- | --- | --- |
| `build-logic` | composite build | `weather.android.application`, `.library`, `.compose`, `.feature` and `weather.kotlin.library`. SDK, JDK and app identity are constants here, written once. |
| `:app` | Android app | `WeatherApplication` (assembles every Koin module), `MainActivity`, the type-safe `NavHost` and its routes. The only module that can see `:core:data`, so that Koin can bind the implementations. |
| `:features:search` | Android library | `SearchContract` / `SearchViewModel` / `SearchScreen`, the card composables (`CityWeatherCard`, `CurrentLocationCard`, `DayCell`), `SearchTextProvider` and the permission flow. |
| `:features:detail` | Android library | `DetailContract` / `DetailViewModel` / `DetailScreen`, the hero, hour cells and day rows, and `DetailTextProvider`. |
| `:core:domain` | pure Kotlin | `City`, `CityForecast`, `DetailedForecast`, `WeatherCondition`, the sealed `WeatherError`; the `CityRepository` / `WeatherRepository` / `LocationProvider` / `ReverseGeocoder` interfaces; and the four UseCases. Zero dependencies on any other project module. |
| `:core:data` | Android library | `WeatherApi` and `GeocodingApi` on two named Retrofit instances sharing one `OkHttpClient`, the DTOs, the mappers that flatten Open-Meteo's parallel arrays and translate WMO codes, the repository implementations, and the fused-location provider with its `SettingsClient` gate. |
| `:core:common` | pure Kotlin | `FsmViewModel` and the `FsmState` / `FsmIntent` / `FsmEffect` markers, `AppDispatchers`, and `DateFormatter`. Speaks only `java.time` types, so it needs no project dependencies at all. |
| `:core:ui` | Android library | The dark-only `WeatherTheme` and the `Dimen` spacing scale, `WeatherDrawableProvider` and `FlagUrlProvider`, the shared `WeatherIcon` / `LoadingIndicator` / `ErrorState` widgets and `Modifier.shimmerEffect()`, plus the 33 vector drawables and 14 Lottie compositions. |
| `:core:testing` | pure Kotlin | `FakeCityRepository`, `FakeWeatherRepository`, `FakeLocationProvider`, `FakeReverseGeocoder` and `MainDispatcherRule`. Fakes rather than mocks — MockK is deliberately absent. |

### Dependency direction

```
:app          ──▶ :features:search, :features:detail, :core:data, :core:domain, :core:ui, :core:common
:features:*   ──▶ :core:domain, :core:ui, :core:common
:core:ui      ──▶ :core:domain          # WeatherCondition alone, for the drawable providers
:core:data    ──▶ :core:domain, :core:common
:core:domain  ──▶ (none)
:core:common  ──▶ (no project dependencies)
:core:testing ──▶ :core:domain, :core:common          # testImplementation only
```

Packages are `com.interview.weatherforecast.core.{domain,data,common,ui,testing}` and
`com.interview.weatherforecast.feature.{search,detail}`.

---

## Third-party

Everything external, with the reasoning for each choice, is in [`TOOLS.md`](TOOLS.md). The
libraries, in short:

| Purpose | Library |
| --- | --- |
| Build | Gradle 9.5.0, AGP 9.3.1, Kotlin 2.4.10, convention plugins in a `build-logic` composite build |
| UI | Jetpack Compose (BOM 2026.06.01), Material3, `navigation-compose` 2.9.8 |
| DI | Koin 4.2.2 — `singleOf` for dependencies, `factoryOf` for UseCases, `viewModelOf` for ViewModels |
| Networking | Retrofit 3.0.0 + OkHttp 5.4.0, with the kotlinx-serialization converter |
| JSON | kotlinx.serialization 1.11.0 |
| Async | kotlinx.coroutines 1.11.0 |
| Images | Coil 3.5.0 — the country flags are its one remote load; every weather image is a vendored vector |
| Animation | `lottie-compose` 6.7.1 — the detail hero only |
| Location | `play-services-location` 21.4.0 |
| Weather data | [Open-Meteo](https://open-meteo.com/en/docs) forecast and geocoding APIs (no key required) |
| Weather art | [Meteocons](https://meteocons.com/icons/) (MIT), vendored as vectors and Lottie files |
| Function icons | [Google Fonts / Material Symbols](https://fonts.google.com/icons) — clear, location pin, back and offline |
| Flags | [flagcdn.com](https://flagpedia.net/download/api) |
| Testing | JUnit4, Turbine 1.2.1, `kotlinx-coroutines-test`, and the Compose UI test harness on `androidx.test` |

Deliberately not used: MockK, MockWebServer, Robolectric, Accompanist, Hilt.

---

## Building and running

Requirements: JDK 17, Android SDK with `compileSdk` 37. `minSdk` is 26 and `targetSdk` is 36. The
Gradle wrapper brings its own Gradle, and no API key or local configuration is needed.

```bash
./gradlew :app:installDebug          # build and install the debug APK
./gradlew test                       # unit tests, every module
./gradlew connectedAndroidTest       # instrumented tests, needs a device or emulator
./gradlew :app:assembleRelease       # release APK — R8, resource shrinking, signing
```

Release signing reads either `keystore.properties` at the repo root (copy
`keystore.properties.example`) or four `RELEASE_*` environment variables; with neither, the build
still succeeds and emits an unsigned APK. The details are in
[`docs/release-build.md`](docs/release-build.md).

---

## Testing

Unit tests cover the parts where a mistake is silent:

| Where | What |
| --- | --- |
| `:core:data` | The mappers — parallel arrays collapsing to the shortest column, the hourly front cut against the provider's clock, `take(24)`, `is_day`, WMO codes mapping to nine conditions with an `UNKNOWN` fallback, a geocoding response with no `results` key, and a zone name that fails to parse falling back to the offset. |
| `:features:search` | `SearchViewModel` — the card state machine, `CardBecameVisible` deduplication, the debounce cancelling the previous query, blank queries, all three permission branches, the current-location flow, and the entry guard that re-asks on a tap but never on a rotation. |
| `:features:detail` | `DetailViewModel` — `Init` → `Loading` → `Content` / `Failed`, Retry, and the guard that stops a repeated `Load` re-fetching over an already-loaded ViewModel. |
| `:core:common` | `FsmViewModel` itself, and `DateFormatter`. |

Instrumented tests cover the composables, both screens over the real ViewModel with the repository
fakes swapped in, and the navigation between them.

State is asserted with Turbine: a `StateFlow` replays its current value and emits intermediate
states, so terminal state always goes through `expectMostRecentItem()`, while effects — a `Channel` —
use ordered `awaitItem()`. Colours and string contents are not asserted; transitions and structure
are.

CI runs the unit tests on every pull request against `main`
([`.github/workflows/unit-test.yml`](.github/workflows/unit-test.yml)), restoring a Gradle cache that
`main` publishes.

---

## Documentation

| File | Contents |
| --- | --- |
| [`.scratch/weather-forecast/spec.md`](.scratch/weather-forecast/spec.md) | The single source of truth — requirements, module structure, the Open-Meteo contract and its traps, every layer's design, and a 34-entry decision log. |
| [`.scratch/weather-forecast/issues/`](.scratch/weather-forecast/issues/) | The implementation tickets the spec was built through, in order. |
| [`TOOLS.md`](TOOLS.md) | External tools, services and assets, and why each was chosen. |
| [`docs/release-build.md`](docs/release-build.md) | Signing, R8 and what the mapping output answers. |
| [`docs/agents/`](docs/agents/) | The repo's conventions for issue tracking, triage labels and domain docs. |
