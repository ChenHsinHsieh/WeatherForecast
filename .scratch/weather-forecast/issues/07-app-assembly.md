# 07 — :app assembly and navigation

Status: ready-for-agent
Blocked by: 03, 05, 06

Wire every module together so the app actually runs.

## Scope

### `WeatherApplication`

```kotlin
startKoin {
    androidContext(this@WeatherApplication)
    modules(commonModule, uiModule, domainModule, dataModule, searchModule, detailModule)
}
```

### `MainActivity`

A single activity with `enableEdgeToEdge()`, wrapped in `WeatherTheme`, hosting the NavHost.

### Navigation (`navigation/`)

Type-safe routes, using navigation-compose 2.9.8:

```kotlin
@Serializable data object SearchRoute

@Serializable data class DetailRoute(
    val cityId: Long, val name: String, val admin1: String?, val country: String?,
    val countryCode: String?, val latitude: Double, val longitude: Double,
)
```

```kotlin
NavHost(navController, startDestination = SearchRoute) {
    composable<SearchRoute> {
        SearchScreen(onCityClick = { navController.navigate(it.toDetailRoute()) })
    }
    composable<DetailRoute> { entry ->
        val city = entry.toRoute<DetailRoute>().toCity()
        DetailScreen(
            viewModel = koinViewModel { parametersOf(city) },
            onBack = { navController.popBackStack() },
        )
    }
}
```

The `City ↔ DetailRoute` conversion lives in `:app`. `City` sits in `:core:domain` and should not
gain `@Serializable` for navigation's sake.

Argument extraction is centralised in the NavHost — **not `SavedStateHandle` with `requireNotNull`
inside the ViewModel**.

### `AndroidManifest.xml`

- `android:name=".WeatherApplication"`
- `<uses-permission android:name="android.permission.INTERNET" />`
- `<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />` — used by ticket
  08, declared here

### Theme

Lock `res/values/themes.xml` to dark and delete the three Android Studio template files under
`ui/theme/`, which have moved to `:core:ui`.

### Template cleanup

Remove `ExampleUnitTest.kt`, `ExampleInstrumentedTest.kt` and the generated `MainActivity` body.

## Done when

- `./gradlew assembleDebug` passes
- Manual check: search `tokyo` → cards appear → scrolling fills them in one by one → tapping a card
  opens Detail → back returns
- **This step needs you on a device or emulator** — the agent cannot run the UI
