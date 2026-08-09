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
