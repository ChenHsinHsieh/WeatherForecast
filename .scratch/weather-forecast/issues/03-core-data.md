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
