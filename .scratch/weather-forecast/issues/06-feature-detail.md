# 06 — :features:detail

Status: ready-for-agent
Blocked by: 02, 04

The Detail screen: city header, Lottie hero, next 24 hours, next 7 days.

## Scope

### Contract (`DetailContract.kt`)

`DetailUiState`, `DetailContent`, `HourCellUi`, `DayRowUi`, `DetailIntent`, `DetailEffect` — see
spec section 9.

`DetailIntent`: `Load`, `Retry`, `ForecastLoaded(forecast)`, `ForecastFailed(error)`.
`DetailEffect`: nothing is needed yet — back navigation goes through a UI callback. If it stays
empty, do not declare an empty sealed type for the sake of symmetry.

### `DetailViewModel`

Extends `FsmViewModel<DetailUiState, DetailEffect, DetailIntent>` and takes a `City` in its
constructor, injected via Koin `parametersOf`.

- Initial state: `city` and the three header strings already populated, `content = Loading`
- `init { onIntent(Load) }` — **do not expect a no-op `reduce` to fire `onTransition`**
- `Load` and `Retry` set `content = Loading`, and `onTransition` runs
  `GetDetailedForecastUseCase`
- Results come back as `ForecastLoaded` / `ForecastFailed`

**Formatting happens here**: the `15:00` hour labels, the `Today` / `Mon` weekday labels, the
temperatures, `H:__° L:__°`, and the icon and animation resource ids. Times come from the city-local
timestamps in the response — **never from the device clock**.

"Today" is decided by index 0 of `daily`.

### `DetailTextProvider`, its implementation, and `strings.xml`

`Next 24 hours`, `Next 7 days`, `Today`, the error copy, `31°`, `H:%1$s L:%2$s`.

### UI (`DetailScreen.kt` and `component/`)

- `DetailScreen(uiState, onIntent, onBack)`
- Header: city name, flag via Coil's `AsyncImage`, and the `admin1, country` subtitle — **visible
  during `Loading`**
- Hero: `LottieAnimation` with `rememberLottieComposition(RawRes(...))` and `IterateForever`
- `Next 24 hours`: a `LazyRow` of 24 cells
- `Next 7 days`: seven rows laid out vertically — do not nest a `LazyColumn` inside an already
  scrollable parent
- `Failed`: a full-screen `ErrorState` (the shared widget from `:core:ui`) with Retry
- **No pull-to-refresh and no local clock**

### DI (`di/detailModule.kt`)

```kotlin
viewModel { params -> DetailViewModel(city = params.get(), getDetailedForecast = get()) }
singleOf(::DetailTextProviderImpl) bind DetailTextProvider::class
```

## Tests (`src/test/`)

`DetailViewModelTest`, using `FakeWeatherRepository` with the real UseCase and Turbine.

- Construction enters `Loading`, then `Content` on success, with 24 `hours` and 7 `days`
- Failure produces `Failed`
- `Retry` from `Failed` returns to `Loading` and then `Content` on success
- The three header strings are present in both `Loading` and `Content`

Terminal state asserted with `expectMostRecentItem()`.

## Done when

- `./gradlew :features:detail:test` passes
