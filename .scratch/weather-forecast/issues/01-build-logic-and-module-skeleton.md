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

## Comments

### Implemented — 2026-08-09

All three "Done when" checks pass:

- `./gradlew build` — BUILD SUCCESSFUL (338 tasks)
- Longest module script is `core/data/build.gradle.kts` at nine lines; the rest are three to eight
- `:core:domain` and `:core:common` resolve to `kotlin-stdlib` alone on both the compile and the
  runtime classpath — zero `com.android.*`, `androidx.*` or `retrofit` entries
- `:core:testing` appears on `debugUnitTestCompileClasspath` and **not** on
  `releaseRuntimeClasspath`
- No `api(` anywhere in the build scripts
- `MainActivity.class` reports class-file major version 61, so the JDK 17 toolchain reached the
  bytecode

Four things worth recording, none of them a change of direction:

1. **AGP 9 compiles Kotlin itself.** `android.builtInKotlin` defaults to `true`, so the Android
   convention plugins never apply `org.jetbrains.kotlin.android`. AGP derives both `jvmTarget` and
   source/target compatibility from the Java toolchain, so `configureJdkToolchain()` settles every
   JVM level in one place.
2. **`targetSdk` is application-only.** In AGP 9 the property lives on `ApplicationBaseFlavor` and
   `TestBaseFlavor`, not on the library flavor, so `weather.android.library` sets `compileSdk`,
   `minSdk` and the toolchain, and `weather.android.application` adds `targetSdk` on top. That is
   the one place where the two plugins differ from the ticket's "the same SDK and JDK settings".
3. **`rootProject.name` lost its space** — `TYPESAFE_PROJECT_ACCESSORS` rejects any name outside
   `[a-zA-Z]([A-Za-z0-9\-_])*`, so `"Weather Forecast"` became `"WeatherForecast"`.
4. **`activity-compose` sits in `weather.android.compose`.** `:features:search` needs
   `rememberLauncherForActivityResult` for the permission flow (spec §8), so it is a base Compose
   dependency here rather than an `:app`-only one.

Two departures from the ticket's own tables, both forced:

5. **`:app` applies `weather.android.compose` as well as `weather.android.application`.** The
   module table lists only the application plugin, and spec §3 layers compose onto ":core:ui and
   the features" — but `MainActivity` calls `setContent`, so `:app` needs it too.
6. **The generated `buildTypes { release { optimization { enable = false } } }` block is gone**
   and nothing replaces it. Verified harmless: `:app:assembleRelease` runs `dexBuilderRelease` and
   `mergeDexRelease`, not `minifyReleaseWithR8`, so AGP 9 already defaults the optimization off.
   When R8 is wanted later it goes in the application convention plugin.

Consequence of point 4 worth naming: because `activity-compose` sits in the compose convention,
`:core:ui` and `:features:detail` receive it whether they need an Activity or not. One
unconditional dependency beats repeating the declaration in the one module that does need it.

Also folded in, since the spec's dependency graph fixes them and they cost nothing:
`:core:data → :core:domain` and `:core:testing → :core:domain, :core:common`. The generated
`ExampleUnitTest` and `ExampleInstrumentedTest` were deleted — spec §11 rules out instrumented and
Compose UI tests. `:app`'s sources moved from `src/main/java` to `src/main/kotlin`, which every new
module also uses.

Smaller things not in the ticket: `.gitignore` gained `build/` (was `/build`, which missed every
new module) and `.kotlin`; the root build file carries a `kotlin-serialization` `apply false` so
ticket 03 can apply it without touching the root again.

**Deferred, deliberately.** The Rules line "`:core:common` declares lifecycle-viewmodel with
`implementation`" is not satisfied here — `:core:common` has no dependencies yet. Ticket 04 owns
that declaration alongside coroutines-core and koin-core. The convention-plugin half of the rule
*is* done: `weather.android.feature` declares lifecycle-viewmodel-compose and
lifecycle-runtime-compose for the features.

No tests in this ticket: the deliverable is build configuration, and `./gradlew build` plus the
dependency-report assertions above are its verification.

### Review — 2026-08-09

Two-axis review against this ticket. **Spec: no requirement missing or wrongly implemented**; all
three "Done when" criteria re-verified independently. **Standards: no hard violation** — zero
`api(`, comments within the two-line limit, English throughout.

Acted on two findings: `BuildVersions.kt` was holding app release identity under a KDoc promising
"SDK and JDK levels", so `APPLICATION_ID` / `VERSION_CODE` / `VERSION_NAME` moved to
`AppIdentity.kt`; and `AndroidCommon.kt` was renamed `ConfigureAndroid.kt` after its contents.

Left alone: the repository block is duplicated between `settings.gradle.kts` and
`build-logic/settings.gradle.kts`, which a composite build cannot share without more machinery than
two copies cost.

**Open question for the tracker, not for this ticket**: `docs/agents/triage-labels.md` defines no
label for completed work, so `Status:` still reads `ready-for-agent` on a finished ticket.
