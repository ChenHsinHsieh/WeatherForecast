package com.interview.weatherforecast.feature.search

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.interview.weatherforecast.core.common.datetime.DateFormatter
import com.interview.weatherforecast.core.common.datetime.DateFormatterImpl
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.repository.CityRepository
import com.interview.weatherforecast.core.domain.repository.LocationProvider
import com.interview.weatherforecast.core.domain.repository.ReverseGeocoder
import com.interview.weatherforecast.core.domain.repository.WeatherRepository
import com.interview.weatherforecast.core.domain.usecase.GetCityForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.GetCurrentLocationForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.SearchCitiesUseCase
import com.interview.weatherforecast.core.testing.repository.FakeCityRepository
import com.interview.weatherforecast.core.testing.repository.FakeLocationProvider
import com.interview.weatherforecast.core.testing.repository.FakeReverseGeocoder
import com.interview.weatherforecast.core.testing.repository.FakeWeatherRepository
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.text.SearchTextProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The stateful screen over a real [SearchViewModel], with only the repositories faked. What these
 * tests add over the ViewModel's own is the wiring in between: that a keystroke reaches the state
 * machine, and that the state it produces comes back out as pixels.
 *
 * The permission is granted up front so the launcher answers without putting a system dialog in
 * front of the test — the same answer a user who has already agreed would give.
 */
@RunWith(AndroidJUnit4::class)
class SearchScreenIntegrationTest {

    @get:Rule(order = 0)
    val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.ACCESS_COARSE_LOCATION)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val cityRepository = FakeCityRepository()
    private val weatherRepository = FakeWeatherRepository()
    private val locationProvider = FakeLocationProvider()
    private val reverseGeocoder = FakeReverseGeocoder()
    private val text = FakeSearchTextProvider()

    private val clickedCities = mutableListOf<City>()

    @Before
    fun startGraph() {
        startKoin {
            modules(
                module {
                    single<CityRepository> { cityRepository }
                    single<WeatherRepository> { weatherRepository }
                    single<LocationProvider> { locationProvider }
                    single<ReverseGeocoder> { reverseGeocoder }
                    single<SearchTextProvider> { text }
                    single<WeatherDrawableProvider> { FakeWeatherDrawableProvider() }
                    single<FlagUrlProvider> { FakeFlagUrlProvider() }
                    single<DateFormatter> { DateFormatterImpl() }
                    factoryOf(::SearchCitiesUseCase)
                    factoryOf(::GetCityForecastUseCase)
                    factoryOf(::GetCurrentLocationForecastUseCase)
                    viewModelOf(::SearchViewModel)
                },
            )
        }
    }

    @After
    fun stopGraph() = stopKoin()

    private fun setScreen() {
        composeRule.setContent {
            WeatherTheme {
                SearchScreen(onCityClick = { clickedCities += it })
            }
        }
    }

    /** The real 400 ms debounce runs in real time here, so every wait is generous. */
    private fun awaitText(value: String) =
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun typingSearchesAndEachCardFillsInWithItsForecast() {
        cityRepository.result = Result.success(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        setScreen()

        composeRule.onNode(hasSetTextAction()).performTextInput("tok")

        awaitText(TOKYO.name)
        // The card arrives unrequested and only asks for a forecast once it is on screen, so a
        // temperature here is the whole visible-then-fetch round trip having completed.
        awaitText("31°")
        composeRule.onNodeWithText("31°").assertIsDisplayed()
        assertEquals(listOf("tok"), cityRepository.queries)
    }

    @Test
    fun aCardWhoseForecastFailsShowsTheErrorAndRetriesWhenTapped() {
        cityRepository.result = Result.success(listOf(TOKYO))
        var attempts = 0
        weatherRepository.cityForecasts = {
            attempts++
            if (attempts == 1) Result.failure(WeatherError.Network) else Result.success(cityForecast())
        }
        setScreen()

        composeRule.onNode(hasSetTextAction()).performTextInput("tok")
        awaitText(text.errorMessage(WeatherError.Network))

        composeRule.onNodeWithText(TOKYO.name).performClick()

        awaitText("31°")
        assertEquals(2, attempts)
    }

    @Test
    fun clearingTheQueryTakesTheResultsAwayWithIt() {
        cityRepository.result = Result.success(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        setScreen()

        composeRule.onNode(hasSetTextAction()).performTextInput("tok")
        awaitText(TOKYO.name)

        composeRule.onNodeWithContentDescription(text.clearQuery).performClick()

        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(TOKYO.name).fetchSemanticsNodes().isEmpty()
        }
    }

    /** Entering the screen is the only trigger: nothing here taps the card. */
    @Test
    fun theCurrentLocationCardLocatesItselfOnEntry() {
        locationProvider.result = Result.success(HERE)
        reverseGeocoder.city = TAIPEI
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        setScreen()

        awaitText(TAIPEI.name)
        composeRule.onNodeWithText("31°").assertIsDisplayed()
        assertEquals(listOf(HERE), reverseGeocoder.calls)
    }

    @Test
    fun aLocationThatCannotBeFoundLeavesTheCardExplainingWhy() {
        locationProvider.result = Result.failure(WeatherError.LocationUnavailable)
        setScreen()

        awaitText(text.errorMessage(WeatherError.LocationUnavailable))
        composeRule.onNodeWithText(text.requestCurrentLocation).assertIsDisplayed()
    }

    @Test
    fun tappingALoadedCardHandsTheCityToTheCaller() {
        cityRepository.result = Result.success(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        setScreen()

        composeRule.onNode(hasSetTextAction()).performTextInput("tok")
        awaitText("31°")

        composeRule.onNodeWithText(TOKYO.name).performClick()

        assertEquals(listOf(TOKYO), clickedCities)
    }
}

private const val TIMEOUT_MILLIS = 5_000L
