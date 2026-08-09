# 05 — :features:search

Status: ready-for-agent
Blocked by: 02, 04

The Search screen: search field, city card list, and the state machine that fetches a forecast only
once a card enters the viewport.

**The Current Location card's behaviour is out of scope here.** Define the `CurrentLocationUi` type
and render its `Idle` state, but leave the permission and location flow to ticket 08.

## Scope

### Contract (`SearchContract.kt`)

`SearchUiState`, `SearchResults`, `CityCardUi`, `DayCellUi`, `CurrentLocationUi`, `SearchIntent`,
`SearchEffect` — full definitions in spec section 8.

`@Immutable` goes only on data classes holding a `List` and on the sealed types that take part in
recomposition.

### `SearchViewModel`

Extends `FsmViewModel<SearchUiState, SearchEffect, SearchIntent>`.

**Key `reduce` branches:**

| Intent | Transition |
|---|---|
| `QueryChanged` | `copy(query = ...)`; a blank query sets `results = Idle`, otherwise `Searching` |
| `SearchSucceeded` | Empty list → `Empty`; otherwise `Loaded(cities.map { NotRequested(it) })` |
| `SearchFailed` | `results = Failed(message)` |
| `CardBecameVisible` | If the card is **not `NotRequested`, return `currentState`** — deduplication rides on this no-op, so no `requestedIds` field. Otherwise mark the card `Loading` |
| `CardClicked` | Only a `Failed` card moves to `Loading` (retry); anything else is a no-op |
| `ForecastLoaded` / `ForecastFailed` | Replace the card matching `cityId` |

**Side effects in `onTransition`:**

- `QueryChanged` → `searchJob?.cancel()`, then
  `searchJob = launch { delay(400); searchCities(query) ... }`
- A card entering `Loading` → `launch { getCityForecast(city).fold(::ForecastLoaded, ::ForecastFailed) }`,
  with every result fed back through `onIntent`

**Formatting happens here**: temperature, `H:__° L:__°`, `Today` / `Mon`, the
`admin1, country` subtitle, background and icon resource ids, and the flag URL — all assembled into
`CityCardUi.Loaded`.

"Today" is decided by index 0 of `daily`.

### `SearchTextProvider`, its implementation, and `strings.xml`

`Weather`, `Search for a city`, `Current Location`, the error copy, `31°`,
`H:%1$s L:%2$s`, `Today` — **every string this feature renders**. The implementation injects the
application context and calls `getString`.

Duplicating the error copy and temperature format with `:features:detail` is deliberate
(spec decision #19).

### UI (`SearchScreen.kt` and `component/`)

- `SearchScreen(uiState, onIntent, onCityClick)` — **no ViewModel and no NavController parameters**
- Collect state with `collectAsStateWithLifecycle()` and effects with
  `flowWithLifecycle(lifecycle, STARTED)`
- `LazyColumn` with `items(key = { it.cityId })`
- Inside each item: `LaunchedEffect(card.cityId) { onIntent(CardBecameVisible(card.cityId)) }`
- Card taps: `Failed` → `onIntent(CardClicked(id))`; everything else → `onCityClick(card.city)`
- `component/CityWeatherCard.kt`, `component/CurrentLocationCard.kt`, `component/DayCell.kt`
- Flags render through Coil's `AsyncImage`; a null `countryCode` draws nothing
- Card backgrounds come from `WeatherDrawableProvider.background()` — **static vectors, never
  Lottie**

### DI (`di/searchModule.kt`)

`viewModelOf(::SearchViewModel)` plus a `singleOf` binding for `SearchTextProvider`.

## Tests (`src/test/`)

`SearchViewModelTest`, using `FakeCityRepository` and `FakeWeatherRepository` with the **real
UseCases** and Turbine.

- Typing triggers a search after the debounce; the result is `Loaded` with every card
  `NotRequested`
- Typing several times in a row issues only one API call (the previous job is cancelled)
- A blank query returns `Idle` and issues no call
- A search with no matches returns `Empty`
- A failed search returns `Failed`
- `CardBecameVisible` moves the card to `Loading`, then `Loaded` on success
- **Repeating `CardBecameVisible` for the same card fetches only once** (no-op deduplication)
- A failed fetch marks that card `Failed`; a subsequent `CardClicked` returns it to `Loading`
- One card's failure leaves the others untouched

Terminal state is always asserted with `expectMostRecentItem()`. **Do not assert colours or string
contents.**

## Done when

- `./gradlew :features:search:test` passes
- No composable performs a data transformation or holds business logic
