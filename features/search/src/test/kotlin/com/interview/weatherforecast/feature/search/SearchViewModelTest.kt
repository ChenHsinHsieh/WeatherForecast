package com.interview.weatherforecast.feature.search

import app.cash.turbine.test
import com.interview.weatherforecast.core.common.datetime.DateFormatterImpl
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.usecase.GetCityForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.SearchCitiesUseCase
import com.interview.weatherforecast.core.testing.MainDispatcherRule
import com.interview.weatherforecast.core.testing.repository.FakeCityRepository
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
        text = FakeSearchTextProvider(),
        drawables = FakeWeatherDrawableProvider(),
        flagUrls = FakeFlagUrlProvider(),
        dateFormatter = DateFormatterImpl(),
    )
}

private const val QUERY = "tok"
