# Tools used

The external tools, services and assets this project was built with, and what each one contributed.

## AI tooling

**[Claude Code](https://claude.com/claude-code)** — the agent this codebase was written through. Used
for the whole cycle: specification, implementation, running the build and tests, and driving the
release APK on a real device over `adb` to verify each screen.

**[mattpocock/skills](https://github.com/mattpocock/skills)** — the workflow skills that gave that
work its shape rather than leaving it ad hoc. Features went from a specification, through per-ticket
plans, into implementation ticket by ticket, with a review pass at the end. The staged tickets under
`.scratch/weather-forecast/issues/` are the output of that workflow;
[`.scratch/weather-forecast/spec.md`](.scratch/weather-forecast/spec.md) is its starting point.

## Data

**[Open-Meteo](https://open-meteo.com/en/docs)** — the weather provider, and the only backend this
app has. Two endpoints are used:

- the forecast API (`api.open-meteo.com`) for current conditions and the seven-day outlook;
- the geocoding API (`geocoding-api.open-meteo.com`) for city search.

Chosen partly because it needs no API key, so the repository has no secret to manage and a reviewer
can clone and run it with nothing to configure. Its two quirks were verified against the live
service rather than taken from the documentation, and both are the kind that fail loudly later: the
daily block arrives as four parallel arrays rather than a list of day objects, and a search that
matches nothing omits the `results` key entirely rather than sending an empty array.

## Assets

**[Meteocons](https://meteocons.com/icons/)** (MIT) — the weather condition icons, in both of the
forms this app draws them:

- the still ones, vendored into `core/ui/src/main/res/drawable/` as vector drawables — the seven
  small icons in each card's daily row, and the rows of hours and days on the detail screen;
- the moving ones, the animated variants of the same drawings at the same version, vendored into
  `core/ui/src/main/res/raw/` as Lottie compositions from the set's `@meteocons/lottie` package —
  the current conditions at the top of the detail screen.

Vendored rather than fetched, both of them, because the condition is the headline of whatever is
drawing it and a headline that arrives a network round trip late — or not at all offline — is not
the headline. Vendoring also pins the set for real, where a URL only pins whichever bytes the CDN
served that day. Fourteen animations come to 165K, which is less than one of the illustrated card
backgrounds.

**[Flagpedia](https://flagpedia.net/download/api)** — the country flag beside each city name, fetched
from `flagcdn.com` by lowercased ISO 3166-1 alpha-2 code. Fetched rather than vendored, unlike the
weather icons: there are around 250 of them, and a flag that fails to load costs the reader nothing
because the country is already spelled out in the subtitle underneath.

**[Google Fonts / Material Symbols](https://fonts.google.com/icons)** — the four function icons: the
search field's clear button (`ic_close`) and the pin on a loaded Current Location card
(`ic_location`) in `:features:search`, the detail screen's back arrow (`ic_back`) in
`:features:detail`, and the offline indicator (`ic_offline`) that `:core:ui`'s shared `ErrorState`
draws. Taken as vector drawables and left untinted so the composable that draws each one owns its
colour.

## Build and libraries

The full technology list, with the reasoning for each choice, is in
[`.scratch/weather-forecast/spec.md`](.scratch/weather-forecast/spec.md) — §3 for the versions and
§13 for the decision log behind them. In brief: Gradle with convention plugins in a `build-logic`
composite build, Kotlin and Jetpack Compose, Navigation Compose, Retrofit and OkHttp,
kotlinx.serialization, Koin, Coil, Lottie, Play services location, and R8 for the release build.
Unit tests use JUnit4, Turbine and kotlinx-coroutines-test; instrumented tests use the Compose UI
test harness on `androidx.test`.

Verification during development used the Android SDK platform tools — `adb` for installing and
launching builds, `adb shell input` for driving the UI, `uiautomator dump` for checking hit targets,
and `screencap` for capturing each screen — against a physical ASUS Z01RD on Android 10, which is
also the device that produced the finding behind the `SettingsClient` gate in front of the location
fix (spec decisions 14 and 34).
