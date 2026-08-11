package com.interview.weatherforecast.feature.search

import app.cash.turbine.test
import com.interview.weatherforecast.core.common.datetime.DateFormatterImpl
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.usecase.GetCityForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.GetCurrentLocationForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.SearchCitiesUseCase
import com.interview.weatherforecast.core.testing.MainDispatcherRule
import com.interview.weatherforecast.core.testing.repository.FALLBACK_CITY_NAME
import com.interview.weatherforecast.core.testing.repository.FakeCityRepository
import com.interview.weatherforecast.core.testing.repository.FakeLocationProvider
import com.interview.weatherforecast.core.testing.repository.FakeReverseGeocoder
import com.interview.weatherforecast.core.testing.repository.FakeWeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Virtual time is what makes the 400 ms debounce assertable, and it is still opt-in. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cityRepository = FakeCityRepository()
    private val weatherRepository = FakeWeatherRepository()
    private val locationProvider = FakeLocationProvider()
    private val reverseGeocoder = FakeReverseGeocoder()

    @Test
    fun `typing searches after the debounce and every card starts unrequested`() = runTest {
        cityRepository.result = Result.success(listOf(TOKYO, OSAKA))
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.QueryChanged("tok"))
            advanceUntilIdle()

            val results = expectMostRecentItem().results
            assertTrue(results is SearchResults.Loaded)
            assertEquals(listOf(TOKYO, OSAKA), (results as SearchResults.Loaded).cards.map { it.city })
            assertTrue(results.cards.all { it is CityCardUi.NotRequested })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `typing several times in a row issues a single call`() = runTest {
        cityRepository.result = Result.success(listOf(TOKYO))
        val viewModel = viewModel()

        viewModel.onIntent(SearchIntent.QueryChanged("t"))
        advanceTimeBy(100)
        viewModel.onIntent(SearchIntent.QueryChanged("to"))
        advanceTimeBy(100)
        viewModel.onIntent(SearchIntent.QueryChanged("tok"))
        advanceUntilIdle()

        assertEquals(listOf("tok"), cityRepository.queries)
    }

    @Test
    fun `a blank query returns to idle and calls nothing`() = runTest {
        val viewModel = searchedViewModel(listOf(TOKYO))

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.QueryChanged("   "))
            advanceUntilIdle()

            assertEquals(SearchResults.Idle, expectMostRecentItem().results)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(QUERY), cityRepository.queries)
    }

    @Test
    fun `a search with no matches is empty`() = runTest {
        cityRepository.result = Result.success(emptyList())
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.QueryChanged(QUERY))
            advanceUntilIdle()

            assertEquals(SearchResults.Empty, expectMostRecentItem().results)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failed search reports a failure`() = runTest {
        cityRepository.result = Result.failure(WeatherError.Network)
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.QueryChanged(QUERY))
            advanceUntilIdle()

            assertTrue(expectMostRecentItem().results is SearchResults.Failed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a card entering the viewport loads through loading`() = runTest {
        val viewModel = searchedViewModel(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.CardBecameVisible(TOKYO.id))
            assertTrue(expectMostRecentItem().cardOrNull(TOKYO.id) is CityCardUi.Loading)

            advanceUntilIdle()
            assertTrue(expectMostRecentItem().cardOrNull(TOKYO.id) is CityCardUi.Loaded)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `repeating the visibility intent for one card fetches once`() = runTest {
        val viewModel = searchedViewModel(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }

        viewModel.onIntent(SearchIntent.CardBecameVisible(TOKYO.id))
        viewModel.onIntent(SearchIntent.CardBecameVisible(TOKYO.id))
        advanceUntilIdle()
        viewModel.onIntent(SearchIntent.CardBecameVisible(TOKYO.id))
        advanceUntilIdle()

        assertEquals(1, weatherRepository.cityForecastCalls.size)
    }

    @Test
    fun `a failed fetch marks that card failed and a tap retries it`() = runTest {
        val viewModel = searchedViewModel(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.failure(WeatherError.Network) }

        viewModel.onIntent(SearchIntent.CardBecameVisible(TOKYO.id))
        advanceUntilIdle()

        viewModel.state.test {
            assertTrue(expectMostRecentItem().cardOrNull(TOKYO.id) is CityCardUi.Failed)

            weatherRepository.cityForecasts = { Result.success(cityForecast()) }
            viewModel.onIntent(SearchIntent.CardClicked(TOKYO.id))
            assertTrue(expectMostRecentItem().cardOrNull(TOKYO.id) is CityCardUi.Loading)

            advanceUntilIdle()
            assertTrue(expectMostRecentItem().cardOrNull(TOKYO.id) is CityCardUi.Loaded)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `one card failing leaves its neighbours untouched`() = runTest {
        val viewModel = searchedViewModel(listOf(TOKYO, OSAKA))
        weatherRepository.cityForecasts = { coordinates ->
            if (coordinates.latitude == TOKYO.latitude) {
                Result.failure(WeatherError.Network)
            } else {
                Result.success(cityForecast())
            }
        }

        viewModel.onIntent(SearchIntent.CardBecameVisible(TOKYO.id))
        viewModel.onIntent(SearchIntent.CardBecameVisible(OSAKA.id))
        advanceUntilIdle()

        viewModel.state.test {
            val state = expectMostRecentItem()
            assertTrue(state.cardOrNull(TOKYO.id) is CityCardUi.Failed)
            assertTrue(state.cardOrNull(OSAKA.id) is CityCardUi.Loaded)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** Without the permission the screen sends nothing, so `Init` is what a launch renders. */
    @Test
    fun `the card names what a tap will do before anything has been asked`() = runTest {
        val viewModel = viewModel()

        val initial = viewModel.state.value.currentLocationUi
        assertTrue(initial is CurrentLocationUi.Init)
        assertEquals(FakeSearchTextProvider().requestLocationPermission, initial.title)
    }

    @Test
    fun `tapping the idle current location card asks for the permission`() = runTest {
        val viewModel = viewModel()

        viewModel.effect.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)

            assertEquals(SearchEffect.RequestLocationPermission, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(
            viewModel.state.value.currentLocationUi is CurrentLocationUi.RequestingPermission
        )
    }

    /** A rotation and a trip back from Detail both re-enter over a surviving ViewModel. */
    @Test
    fun `entering the screen asks once, and re-entering it never asks again`() = runTest {
        val viewModel = viewModel()

        viewModel.effect.test {
            viewModel.onIntent(SearchIntent.CurrentLocationEntered)
            assertEquals(SearchEffect.RequestLocationPermission, awaitItem())

            viewModel.onIntent(denied(permanently = false))
            advanceUntilIdle()
            assertTrue(viewModel.state.value.currentLocationUi is CurrentLocationUi.Idle)

            viewModel.onIntent(SearchIntent.CurrentLocationEntered)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(viewModel.state.value.currentLocationUi is CurrentLocationUi.Idle)
    }

    /** Entry is guarded; a tap is deliberate and must still work from the same state. */
    @Test
    fun `tapping still asks after a decline that entry would ignore`() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(SearchIntent.CurrentLocationEntered)
        viewModel.onIntent(denied(permanently = false))
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)

            assertEquals(SearchEffect.RequestLocationPermission, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `granting the permission locates and loads`() = runTest {
        locationProvider.result = Result.success(HERE)
        reverseGeocoder.city = TAIPEI
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)
            viewModel.onIntent(granted())
            assertTrue(expectMostRecentItem().currentLocationUi is CurrentLocationUi.Locating)

            advanceUntilIdle()
            val loaded = expectMostRecentItem().currentLocationUi
            assertTrue(loaded is CurrentLocationUi.Loaded)
            assertEquals(TAIPEI, (loaded as CurrentLocationUi.Loaded).city)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(HERE), weatherRepository.cityForecastCalls)
    }

    @Test
    fun `denying the permission once returns the card to idle`() = runTest {
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)
            viewModel.onIntent(denied(permanently = false))
            advanceUntilIdle()

            assertTrue(expectMostRecentItem().currentLocationUi is CurrentLocationUi.Idle)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, locationProvider.calls)
    }

    @Test
    fun `denying the permission for good leaves a tap with nothing to do`() = runTest {
        val viewModel = viewModel()

        // Collected from the first tap onwards: the effect channel buffers, so an earlier
        // request would still be waiting and `expectNoEvents` would read it as this tap's.
        viewModel.effect.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)
            assertEquals(SearchEffect.RequestLocationPermission, awaitItem())

            viewModel.onIntent(denied(permanently = true))
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.currentLocationUi is CurrentLocationUi.PermanentlyDenied
            )

            viewModel.onIntent(SearchIntent.CurrentLocationClicked)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(viewModel.state.value.currentLocationUi is CurrentLocationUi.PermanentlyDenied)
    }

    @Test
    fun `a location failure is retried by tapping the card again`() = runTest {
        locationProvider.result = Result.failure(WeatherError.LocationUnavailable)
        val viewModel = viewModel()

        viewModel.onIntent(SearchIntent.CurrentLocationClicked)
        viewModel.onIntent(granted())
        advanceUntilIdle()

        assertTrue(viewModel.state.value.currentLocationUi is CurrentLocationUi.Failed)

        locationProvider.result = Result.success(HERE)
        reverseGeocoder.city = TAIPEI
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)
            assertTrue(
                expectMostRecentItem().currentLocationUi is CurrentLocationUi.RequestingPermission
            )

            viewModel.onIntent(granted())
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().currentLocationUi is CurrentLocationUi.Loaded)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, locationProvider.calls)
    }

    /** The geocoder's fallback names the card; nothing about it may block the forecast. */
    @Test
    fun `a nameless reverse geocode still loads the forecast`() = runTest {
        locationProvider.result = Result.success(HERE)
        reverseGeocoder.city = null
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(SearchIntent.CurrentLocationClicked)
            viewModel.onIntent(granted())
            advanceUntilIdle()

            val loaded = expectMostRecentItem().currentLocationUi
            assertTrue(loaded is CurrentLocationUi.Loaded)
            assertEquals(FALLBACK_CITY_NAME, (loaded as CurrentLocationUi.Loaded).city.name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun granted() = SearchIntent.PermissionResult(
        granted = true,
        permanentlyDenied = false,
    )

    private fun denied(permanently: Boolean) = SearchIntent.PermissionResult(
        granted = false,
        permanentlyDenied = permanently,
    )

    /** A ViewModel whose search has already settled into [SearchResults.Loaded]. */
    private fun TestScope.searchedViewModel(cities: List<City>): SearchViewModel {
        cityRepository.result = Result.success(cities)
        val viewModel = viewModel()
        viewModel.onIntent(SearchIntent.QueryChanged(QUERY))
        advanceUntilIdle()
        return viewModel
    }

    private fun viewModel() = SearchViewModel(
        searchCities = SearchCitiesUseCase(cityRepository),
        getCityForecast = GetCityForecastUseCase(weatherRepository),
        getCurrentLocationForecast = GetCurrentLocationForecastUseCase(
            locationProvider = locationProvider,
            reverseGeocoder = reverseGeocoder,
            weatherRepository = weatherRepository,
        ),
        text = FakeSearchTextProvider(),
        drawables = FakeWeatherDrawableProvider(),
        flagUrls = FakeFlagUrlProvider(),
        dateFormatter = DateFormatterImpl(),
    )
}

private const val QUERY = "tok"
