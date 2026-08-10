package com.interview.weatherforecast.feature.detail

import app.cash.turbine.test
import com.interview.weatherforecast.core.common.datetime.DateFormatterImpl
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.usecase.GetDetailedForecastUseCase
import com.interview.weatherforecast.core.testing.MainDispatcherRule
import com.interview.weatherforecast.core.testing.repository.FakeWeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * A `StandardTestDispatcher` is what keeps `Loading` observable: the fetch waits for the virtual
 * clock rather than racing the assertion.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val weatherRepository = FakeWeatherRepository()

    @Test
    fun `construction waits in init and fetches nothing`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = viewModel()

        viewModel.state.test {
            assertEquals(DetailContent.Init, expectMostRecentItem().content)

            // Nothing was scheduled: the machine waits for the screen's `Load`.
            advanceUntilIdle()
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(weatherRepository.detailedForecastCalls.isEmpty())
    }

    @Test
    fun `loading from init goes through loading into content`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onIntent(DetailIntent.Load)
            assertEquals(DetailContent.Loading, expectMostRecentItem().content)

            advanceUntilIdle()
            val content = expectMostRecentItem().content
            assertTrue(content is DetailContent.Content)
            assertEquals(24, (content as DetailContent.Content).hours.size)
            assertEquals(7, content.days.size)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, weatherRepository.detailedForecastCalls.size)
    }

    /** `Loading` reduces to itself, and an unchanged state never reaches `onTransition`. */
    @Test
    fun `loading again while a fetch is in flight does not refetch`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = viewModel()

        viewModel.onIntent(DetailIntent.Load)
        viewModel.onIntent(DetailIntent.Load)
        viewModel.onIntent(DetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(1, weatherRepository.detailedForecastCalls.size)
    }

    /**
     * The screen fires `Load` on entry, and a configuration change enters it again over the
     * surviving ViewModel. Only `Init` may leave, so the loaded forecast stays put.
     */
    @Test
    fun `loading again after the forecast arrived keeps it and does not refetch`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = loadedViewModel()

        viewModel.state.test {
            val before = expectMostRecentItem().content
            assertTrue(before is DetailContent.Content)

            viewModel.onIntent(DetailIntent.Load)
            advanceUntilIdle()
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, weatherRepository.detailedForecastCalls.size)
    }

    /** A failed screen re-entered must not silently clear its error either. */
    @Test
    fun `loading again after a failure keeps the failure`() = runTest {
        weatherRepository.detailedForecasts = { Result.failure(WeatherError.Network) }
        val viewModel = loadedViewModel()

        viewModel.state.test {
            assertTrue(expectMostRecentItem().content is DetailContent.Failed)

            viewModel.onIntent(DetailIntent.Load)
            advanceUntilIdle()
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, weatherRepository.detailedForecastCalls.size)
    }

    /** The night hours must wear the night icon; the provider decides which they are. */
    @Test
    fun `hourly cells follow the forecast's own day and night flag`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = loadedViewModel()

        viewModel.state.test {
            val content = expectMostRecentItem().content as DetailContent.Content

            assertEquals(List(4) { DAY_ICON } + List(20) { NIGHT_ICON },
                content.hours.map { it.iconRes })
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** A day row summarises a whole day, so it wears the daytime icon by convention. */
    @Test
    fun `day rows always use the daytime icon`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = loadedViewModel()

        viewModel.state.test {
            val content = expectMostRecentItem().content as DetailContent.Content

            assertEquals(List(7) { DAY_ICON }, content.days.map { it.iconRes })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failed fetch reports a failure`() = runTest {
        weatherRepository.detailedForecasts = { Result.failure(WeatherError.Network) }
        val viewModel = loadedViewModel()

        viewModel.state.test {
            assertTrue(expectMostRecentItem().content is DetailContent.Failed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `retrying from a failure goes back through loading`() = runTest {
        weatherRepository.detailedForecasts = { Result.failure(WeatherError.Network) }
        val viewModel = loadedViewModel()

        viewModel.state.test {
            assertTrue(expectMostRecentItem().content is DetailContent.Failed)

            weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
            viewModel.onIntent(DetailIntent.Retry)
            assertEquals(DetailContent.Loading, expectMostRecentItem().content)

            advanceUntilIdle()
            assertTrue(expectMostRecentItem().content is DetailContent.Content)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, weatherRepository.detailedForecastCalls.size)
    }

    @Test
    fun `the header is populated before the forecast arrives and survives it`() = runTest {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        val viewModel = viewModel()

        viewModel.state.test {
            val initial = expectMostRecentItem()
            assertEquals(TOKYO.name, initial.title)
            assertEquals("Tokyo, Japan", initial.subtitle)
            assertEquals("flag/JP", initial.flagUrl)

            viewModel.onIntent(DetailIntent.Load)
            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            assertTrue(loaded.content is DetailContent.Content)
            assertEquals(initial.title, loaded.title)
            assertEquals(initial.subtitle, loaded.subtitle)
            assertEquals(initial.flagUrl, loaded.flagUrl)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** A ViewModel whose first load has already settled, the way the screen's `Init` branch does. */
    private fun TestScope.loadedViewModel(): DetailViewModel {
        val viewModel = viewModel()
        viewModel.onIntent(DetailIntent.Load)
        advanceUntilIdle()
        return viewModel
    }

    private fun viewModel() = DetailViewModel(
        city = TOKYO,
        getDetailedForecast = GetDetailedForecastUseCase(weatherRepository),
        text = FakeDetailTextProvider(),
        drawables = FakeWeatherDrawableProvider(),
        flagUrls = FakeFlagUrlProvider(),
        dateFormatter = DateFormatterImpl(),
    )
}
