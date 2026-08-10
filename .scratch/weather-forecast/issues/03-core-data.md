# 03 — :core:data and the mapper tests

Status: ready-for-agent
Blocked by: 02

The network layer, DTOs, mappers, repository implementations, and the highest-risk tests in the
project.

## Scope

### Network (`network/`)

- One shared `OkHttpClient`
- **Two named Retrofit instances** (Koin qualifiers): `api.open-meteo.com` and
  `geocoding-api.open-meteo.com`
- `Json { ignoreUnknownKeys = true }` with `converter-kotlinx-serialization`
- `WeatherApi` (`GET v1/forecast`) and `GeocodingApi` (`GET v1/search`)

Parameters are in spec section 4. The Detail request adds `hourly` and `forecast_hours=24`; the
Search request does not.

### DTOs (`network/dto/`)

Declare only the fields actually read. **`CitySearchResponse.results` must be both nullable and
defaulted** (`val results: List<CityDto>? = null`) — a no-match response omits the key entirely.

### Mappers (`mapper/`)

- `WeatherCodeMapper`: WMO code → one of the nine `WeatherCondition` values; unknown codes fall
  through to `UNKNOWN` rather than throwing
- `ForecastMapper`:
  - Zip the parallel arrays by index, letting the **shortest column** decide the length
  - Trim the hourly list against `current.time` truncated to the hour:
    `dropWhile { it.time < anchor }.take(24)`
  - Zones: prefer the `timezone` name, falling back to `utc_offset_seconds` when parsing throws
  - Map `is_day` 1/0 to a Boolean
- `CityMapper`: a null `results` becomes `emptyList()`

### Repository implementations (`repository/`)

`CityRepositoryImpl`, `WeatherRepositoryImpl`, `LocationProviderImpl`, `ReverseGeocoderImpl`. The
two location-related implementations can wait for ticket 08; write the first two here.

Error mapping:

```kotlin
runCatching { api.xxx().let(mapper::map) }
    .recoverCatching { throw it.toWeatherError() }
```

`toWeatherError()` is an extension internal to `:core:data`: `IOException` → `Network`, HTTP 404 →
`NotFound`, everything else → `Unknown(message)`.

All network calls run on `AppDispatchers.io`.

### DI (`di/dataModule.kt`)

`singleOf` bindings from interface to implementation, with the two Retrofit instances behind named
qualifiers.

## Tests — the point of this ticket

Under `:core:data/src/test/`:

| Test | Covers |
|---|---|
| `WeatherCodeMapperTest` | A representative code for each of the nine conditions, plus an unknown code falling through to `UNKNOWN` |
| `ForecastMapperTest` | Equal-length arrays; **a short column collapsing the result to the shortest**; the hourly front cut discarding entries before the anchor; `take(24)`; fewer than 24 hourly entries not blowing up; an invalid zone name falling back to the offset; `is_day` mapping |
| `CityMapperTest` | A null `results` becoming `emptyList()`; missing `admin1` / `country` / `country_code` |

Use hand-written JSON fixtures or construct the DTOs directly. **Do not assert strings or colours.**

## Done when

- `./gradlew :core:data:test` passes
- Feature modules cannot see `:core:data` — only `:app` depends on it

## Comments

### Implemented — 2026-08-09

Both "Done when" checks pass:

- `./gradlew :core:data:test` — 19 tests, 0 failures. `./gradlew build` across every module is green
  and lint is clean.
- `:core:data`'s compile classpath is `:core:domain`, `:core:common`, koin-core, coroutines-core,
  kotlinx-serialization-json, okhttp and retrofit — nothing else. No module depends on `:core:data`:
  `AndroidFeatureConventionPlugin` hands features only `:core:domain`, `:core:common` and `:core:ui`,
  and `:app` picks `:core:data` up in ticket 07.

Twenty-one files: two APIs, five DTOs across two files, three mapper interfaces with their impls,
two repository impls, `toWeatherError()`, `dataModule`, and four test files.

Mappers were written test-first — the interfaces and DTOs first, then the three test classes (red,
`Unresolved reference 'ForecastMapperImpl'`), then the impls.

**`:core:common` gained the minimum this ticket needed.** `AppDispatchers` / `AppDispatchersImpl`
(spec §6's `io` / `default` / `main`, nothing more) plus a one-binding `commonModule`, because
"all network calls run on `AppDispatchers.io`" cannot be honoured otherwise. `FsmViewModel`,
`DateFormatter` and the extensions remain ticket 04's.

**Flag for the user — spec §2's graph now understates one edge.** It reads
`:core:data ──▶ :core:domain`, but injecting `AppDispatchers` makes the real edge
`:core:data ──▶ :core:domain, :core:common`. The code follows this ticket ("All network calls run on
`AppDispatchers.io`") and spec §6, which places `AppDispatchers` in `:core:common`; the stale
artefact is the diagram. Per the precedent set in ticket 02, that is reported rather than amended
unilaterally — **the spec needs a one-line amendment to §2**.

`:core:common` also took koin-core via the BOM, which is the second consumer ticket 02 said would
force the convention-plugin question. **It is still not moved into `KotlinLibraryConventionPlugin`**,
because that plugin also builds `:core:testing`, which does not want koin. Ticket 04 owns the call.

**Two-axis review, both axes acted on.**

Spec: no requirement missing, partial or wrong; the reviewer verified the shortest-column zip, the
front cut and its ordering, the zone fallback, `is_day`, the WMO table and both §4 parameter tables
line by line. Its one finding — a `this is WeatherError -> this` pass-through at the head of
`toWeatherError()` — was **removed**: it is unreachable from these call sites, and §5 names exactly
three outcomes.

Standards: the duplication finding was **actioned** — `WeatherRepositoryImpl`'s two methods now
share a private `forecast(...)` helper and differ only in the `hourly` / `forecastHours` pair. The
axis also read spec §11's "they are `runCatching` plus a mapper call" as prescribing the method
body; it is the stated reason for *not testing* repositories, so `withContext(dispatchers.io)`
stands.

**Not built, offered instead.** A Retrofit contract check — an OkHttp `Interceptor` returning canned
JSON, no MockWebServer — was written to verify the API declarations, then deleted, because the
ticket's test table and spec §11 scope `:core:data`'s tests to the mappers. It confirmed, before
deletion, that Retrofit accepts both interfaces, the converter parses the DTOs, `timezone=auto` and
`forecast_hours=24` reach the URL, null queries are omitted, and a no-match geocoding response
decodes to `results = null`. **Nothing else guards the §4 query parameters** — `timezone=auto`
silently disappearing is a wrong-day bug in Auckland, not a compile error. Say the word and it comes
back as `NetworkContractTest`.

**One judgement worth knowing about.** `ForecastResponse.timezone` is non-null and undefaulted, so a
response without it fails to decode and surfaces as `WeatherError.Unknown`. That is safe while every
request sends `timezone=auto` (§4 calls it mandatory); a caller that ever drops it turns a
missing-label problem into a failed screen.

### Amendment (2026-08-10, from ticket 06)

The Detail request's `hourly` list gains `is_day`, verified as a supported hourly column against the
official docs on 2026-08-10 ("1 if the current time step has daylight, 0 at night"). `HourlyDto`
gains the matching `is_day` column and `ForecastMapperImpl` maps `1` to true, collapsing it with the
other columns in the same `minOf`. Two `ForecastMapperTest` cases cover it: the 1/0 mapping and a
short `is_day` column shortening the result. Spec §4, §5, §11 and decision 30 updated.
