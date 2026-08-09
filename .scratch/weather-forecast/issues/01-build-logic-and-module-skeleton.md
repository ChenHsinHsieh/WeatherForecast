# 01 — build-logic and module skeleton

Status: ready-for-agent
Blocked by: —

Set up the composite build with its convention plugins and create the seven empty modules, so that
`./gradlew build` passes.

## Scope

### `build-logic/`

A composite build (`includeBuild("build-logic")` in `settings.gradle.kts`) containing a `convention`
module.

| Plugin id | Class | Contents |
|---|---|---|
| `weather.android.application` | `AndroidApplicationConventionPlugin` | AGP application, `compileSdk 37` / `minSdk 26` / `targetSdk 36`, JDK 17 toolchain |
| `weather.android.library` | `AndroidLibraryConventionPlugin` | AGP library plus the same SDK and JDK settings |
| `weather.android.compose` | `AndroidComposeConventionPlugin` | `buildFeatures.compose = true`, the Compose compiler plugin, the Compose BOM and the base Compose dependencies |
| `weather.kotlin.library` | `KotlinLibraryConventionPlugin` | `java-library` plus `kotlin("jvm")` and the JDK 17 toolchain |
| `weather.android.feature` | `AndroidFeatureConventionPlugin` | Applies library and compose, then adds `:core:domain`, `:core:common`, `:core:ui`, lifecycle-viewmodel-compose, lifecycle-runtime-compose, koin-compose-viewmodel, navigation-compose, `testImplementation(:core:testing)` and the test trio |

SDK and JDK versions become constants inside `build-logic`, declared once.

### Modules

Create and register in `settings.gradle.kts`:

```
:core:domain        weather.kotlin.library
:core:data          weather.android.library
:core:common        weather.kotlin.library
:core:ui            weather.android.library + weather.android.compose
:core:testing       weather.kotlin.library
:features:search    weather.android.feature
:features:detail    weather.android.feature
:app                weather.android.application
```

Create the package directory for each module (`com.interview.weatherforecast.core.domain` and so
on).

### `gradle/libs.versions.toml`

Add every version and plugin alias listed in spec section 3, including aliases for the five
convention plugins.

### `gradle.properties`

Add `org.gradle.parallel=true` and `org.gradle.caching=true`.

### `settings.gradle.kts`

Add `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")` so that `projects.core.domain` resolves.

## Rules

- **Every dependency uses `implementation`; `api` is forbidden.**
- `:core:common` declares lifecycle-viewmodel with `implementation`; the transitive types the
  features need are declared for them by `weather.android.feature`.
- `:core:testing` is always pulled in with `testImplementation` and never reaches the production
  classpath.

## Done when

- `./gradlew build` passes
- Every module's `build.gradle.kts` is under ten lines
- `:core:domain` and `:core:common` carry no Android dependency — check with
  `./gradlew :core:domain:dependencies`
