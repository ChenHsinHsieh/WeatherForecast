# 04 — :core:common and :core:ui

Status: ready-for-agent
Blocked by: 01

The MVI base, dispatchers and date formatting, plus the theme and image assets.

## `:core:common` (pure Kotlin)

### MVI base (`mvi/`)

The `FsmState` / `FsmIntent` / `FsmEffect` marker interfaces and
`FsmViewModel<State, Effect, Intent>`.

Port the shape verbatim from section 0 of the `/mvi-structure` skill's `templates.md`, changing only
the package. The essentials:

- `state: StateFlow<State>` — conflated, latest wins
- `effect: Flow<Effect>` backed by `Channel(BUFFERED)` — one-shot, ordered, never dropped while
  backgrounded
- `onIntent()` runs `reduce` and **returns immediately if the new state equals the current one** —
  a no-op that never fires `onTransition`
- `reduce(currentState, intent): State` is `protected abstract` and **pure**
- `onTransition(from, to, intent)` is `protected open` and is the only place side effects live
- `emitEffect(effect)` is `protected suspend`

The marker interfaces carry **no `@Immutable`** — that belongs on the concrete `UiState` classes in
the features, and `:core:common` must not depend on compose-runtime.

### Everything else

- `AppDispatchers` interface and `AppDispatchersImpl` (`io` / `default` / `main`)
- `DateFormatter` interface and `DateFormatterImpl`:
  - `weekdayShort(date: LocalDate, zoneId: String, offsetSeconds: Int): String`
  - `hourLabel(time: LocalDateTime): String`
  - Zone resolution:
    `runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneOffset.ofTotalSeconds(offsetSeconds) }`
  - **It produces nothing that needs translating** — "Today" belongs to a feature's `TextProvider`
  - It takes primitives rather than `CityZone` so that `:core:common` keeps zero project
    dependencies
- Kotlin extension functions
- `di/commonModule.kt` with `singleOf` bindings

Dependencies: `implementation("androidx.lifecycle:lifecycle-viewmodel")`, coroutines-core,
koin-core. **No `api`.**

## `:core:ui` (Android)

### Assets

Copy from `/Users/chenhsin/Desktop/weather-app-reference/res`:

- `res/drawable/*` — 33 vectors
- `res/raw/*` — 14 Lottie JSON files

The full-bleed backgrounds trip lint's `VectorRaster` check (over 200×200); suppress it in
`lint.xml` or in the files.

### `theme/`

`Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`. **Dark only**: `WeatherTheme` hard-codes the dark
colour scheme, and the template's `dynamicColor` and `isSystemInDarkTheme()` branches are removed.

### Providers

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

**Three naming traps** — the easiest thing to get wrong in this ticket:

1. Only `CLEAR`, `PARTLY_CLOUDY`, `CLOUDY`, `FOG` and `THUNDERSTORM` have day/night **icons and
   animations**. `DRIZZLE`, `RAIN`, `SNOW` and `UNKNOWN` ship one file each, so day and night return
   the same resource. **Backgrounds are the exception: all nine have both, 18 files.**
2. `CLOUDY` is **`overcast`** in the icon and animation sets but **`cloudy`** in the backgrounds.
3. `THUNDERSTORM` maps to the filename **`thunderstorms`** — plural.

### Shared widgets (`component/`)

`WeatherIcon` (**no content description**), `LoadingIndicator`, `ErrorState` (`ic_offline`, a
message, a Retry callback).

Card composables do not belong here — they go to `:features:search`.

### DI (`di/uiModule.kt`)

`singleOf` bindings for both providers; the implementations inject the application context.

## Done when

- `./gradlew :core:common:build :core:ui:build` passes
- `./gradlew :core:common:dependencies` shows no `com.android.*` and no project dependencies
- All 9 × 2 combinations of `WeatherDrawableProvider` resolve to resource ids that exist
