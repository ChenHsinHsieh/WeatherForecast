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

- Initial state: `city` and the three header strings already populated, `content = Init`
- The screen fires `Load` on entry — **do not expect a no-op `reduce` to fire `onTransition`**,
  which is why `Init` exists and the initial state is not `Loading`
- `Load` sets `content = Loading` **from `Init` only**; `Retry` sets it from anywhere. Both run
  `GetDetailedForecastUseCase` in `onTransition`
- Results come back as `ForecastLoaded` / `ForecastFailed`

**Formatting happens here**: the `15:00` hour labels, the `Today` / `Mon` weekday labels, the
temperatures, `H:__° L:__°`, and the icon and animation resource ids. Times come from the city-local
timestamps in the response — **never from the device clock**.

"Today" is decided by index 0 of `daily`.

### `DetailTextProvider`, its implementation, and `strings.xml`

`Next 24 hours`, `Next 7 days`, `Today`, the error copy, `31°`, `H:%1$s L:%2$s`.

### UI (`DetailScreen.kt` and `component/`)

- `DetailScreen(uiState, onIntent, onBack)`, plus a stateful overload holding the ViewModel. The
  entry-time `Load` is fired from the **stateful** one; the stateless one is pure presentation and
  never launches an effect
- Header: city name, flag via Coil's `AsyncImage`, and the `admin1, country` subtitle — **visible
  during `Init` and `Loading`**
- `Init` and `Loading`: a shimmer skeleton of the screen's own shape, not a spinner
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

- Construction waits in `Init` and fetches nothing
- `Load` enters `Loading`, then `Content` on success, with 24 `hours` and 7 `days`
- Failure produces `Failed`
- `Retry` from `Failed` returns to `Loading` and then `Content` on success
- A repeated `Load` — in flight, loaded, or failed — neither re-fetches nor disturbs the state
- The three header strings are present in both `Init` and `Content`

Terminal state asserted with `expectMostRecentItem()`.

## Done when

- `./gradlew :features:detail:test` passes

## Comments

### Resolved: `DetailContent.Init` is what makes the first load an ordinary transition

The ticket originally asked for both `content = Loading` as the initial state and
`init { onIntent(Load) }`. Those cannot hold at once: `Load` reduces to `content = Loading`, which
from that initial state is an unchanged state, and `FsmViewModel.onIntent` drops unchanged states
without firing `onTransition` — the trap the ticket warns about.

The first attempt called `fetchForecast()` straight from the ViewModel's `init`. That worked but
left `Load` as dead code and made the first fetch the one side effect not driven by an intent.

Replaced by an `Init` state. `Init → Loading` is a real transition, so the entry load goes through
the intent path like every other one, and the screen fires it with `LaunchedEffect(viewModel)` in
the stateful `DetailScreen` overload. The stateless overload is not told about it.

Because that `LaunchedEffect` re-runs on every fresh composition, `Load` is guarded to leave `Init`
only — otherwise a configuration change would re-fetch over an already-loaded ViewModel. The guard
is in the reducer, not the UI, matching how Search deduplicates `CardBecameVisible`. See spec
decisions 28 and 29.

### Resolved: hourly icons follow the provider's own `is_day`

`HourCellUi.iconRes` was originally built with `drawables.icon(hour.condition, isDay = true)`, so an
hour at 03:00 wore a daytime icon.

Deriving it from the timestamp was rejected: daylight is not a fixed window of the hour number, so
any `06:00..18:00` rule is wrong for most of the year outside the tropics and wrong all year above
the Arctic Circle — and spec section 4 already says daylight is the provider's answer, not something
to compute from a clock.

`is_day` turned out to be available as an **hourly** column, verified against the official docs on
2026-08-10. It is now requested, carried through `HourlyDto` → `HourlyForecast` → `HourCellUi`, and
the mapper collapses it with the other columns. See spec decision 30; tickets 02 and 03 carry the
amendment.

This does **not** apply to the daily rows in either screen: a row summarising a whole day wears the
daytime icon by convention, and `:features:search` is correct as it stands.
