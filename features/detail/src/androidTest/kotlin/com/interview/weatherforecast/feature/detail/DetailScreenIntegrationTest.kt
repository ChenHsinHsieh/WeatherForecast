package com.interview.weatherforecast.feature.detail

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.common.datetime.DateFormatterImpl
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.usecase.GetDetailedForecastUseCase
import com.interview.weatherforecast.core.testing.repository.FakeWeatherRepository
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The stateful screen over a real [DetailViewModel], with only the repository faked. Both the
 * ViewModel and the text provider are passed in rather than injected: the screen takes them as
 * parameters, so this test needs no Koin graph to stand one up.
 */
@RunWith(AndroidJUnit4::class)
class DetailScreenIntegrationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val weatherRepository = FakeWeatherRepository()
    private val text = FakeDetailTextProvider()
    private var backs = 0

    /**
     * Both the loading shimmer and the hero animation run forever, so a clock left to advance
     * itself never reaches a frame the test framework calls idle and assertions on the tree time
     * out. Holding it is the escape hatch — but only once the screen has got where it is going,
     * because the entry effect that asks for the forecast runs on that same clock.
     */
    private fun holdTheClock() {
        composeRule.mainClock.autoAdvance = false
    }

    private fun setScreen() {
        val viewModel = DetailViewModel(
            city = TOKYO,
            getDetailedForecast = GetDetailedForecastUseCase(weatherRepository),
            text = text,
            drawables = FakeWeatherDrawableProvider(),
            dateFormatter = DateFormatterImpl(),
            flagUrls = FakeFlagUrlProvider(),
        )
        composeRule.setContent {
            WeatherTheme {
                DetailScreen(viewModel = viewModel, onBack = { backs++ }, text = text)
            }
        }
    }

    private fun awaitText(value: String) =
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()
        }

    /** Entering the screen is what asks for the forecast; nothing in the test triggers it. */
    @Test
    fun enteringTheScreenLoadsTheForecast() {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        setScreen()

        awaitText("31°")
        holdTheClock()

        composeRule.onNodeWithText("condition-PARTLY_CLOUDY").assertIsDisplayed()
        composeRule.onNodeWithText(text.nextHours).assertIsDisplayed()
        assertEquals(1, weatherRepository.detailedForecastCalls.size)
    }

    /**
     * The header is built from the `City` the ViewModel was constructed with rather than from the
     * forecast, which is what lets it render on the first frame. That it survives a forecast still
     * in flight is pinned down by the stateless test, where the state can be held at `Loading`.
     */
    @Test
    fun theHeaderShowsTheCityTheViewModelWasBuiltWith() {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        holdTheClock()
        setScreen()

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo, Japan").assertIsDisplayed()
    }

    @Test
    fun aFailedLoadShowsTheErrorAndRetryingFetchesAgain() {
        var attempts = 0
        weatherRepository.detailedForecasts = {
            attempts++
            if (attempts == 1) {
                Result.failure(WeatherError.Network)
            } else {
                Result.success(detailedForecast())
            }
        }
        setScreen()

        // The error state is the one screen here that does not animate, so it can be read as is.
        awaitText(text.errorMessage(WeatherError.Network))
        composeRule.onNodeWithText(text.retry).performClick()

        awaitText("31°")
        holdTheClock()
        assertEquals(2, attempts)
    }

    @Test
    fun theWayBackIsReachableWhileTheForecastIsStillInFlight() {
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        holdTheClock()
        setScreen()

        composeRule.onNodeWithContentDescription(text.back).performClick()

        assertEquals(1, backs)
    }
}

private const val TIMEOUT_MILLIS = 5_000L
