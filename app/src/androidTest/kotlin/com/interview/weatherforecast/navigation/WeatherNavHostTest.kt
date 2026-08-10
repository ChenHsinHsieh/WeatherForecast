package com.interview.weatherforecast.navigation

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
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.interview.weatherforecast.core.common.di.commonModule
import com.interview.weatherforecast.core.domain.di.domainModule
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.CityZone
import com.interview.weatherforecast.core.domain.model.CurrentWeather
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.model.HourlyForecast
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.domain.model.WeatherError
import com.interview.weatherforecast.core.domain.repository.CityRepository
import com.interview.weatherforecast.core.domain.repository.LocationProvider
import com.interview.weatherforecast.core.domain.repository.ReverseGeocoder
import com.interview.weatherforecast.core.domain.repository.WeatherRepository
import com.interview.weatherforecast.core.testing.repository.FakeCityRepository
import com.interview.weatherforecast.core.testing.repository.FakeLocationProvider
import com.interview.weatherforecast.core.testing.repository.FakeReverseGeocoder
import com.interview.weatherforecast.core.testing.repository.FakeWeatherRepository
import com.interview.weatherforecast.core.ui.di.uiModule
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.detail.di.detailModule
import com.interview.weatherforecast.feature.search.di.searchModule
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.time.LocalDate
import java.time.LocalDateTime
import com.interview.weatherforecast.feature.detail.R as DetailR

/**
 * The whole graph, with `:core:data` the one thing swapped out. Everything else — the real
 * ViewModels, the real text providers reading the app's own strings — is what ships, so this is the
 * only test that can say a tap on a card lands on the Detail screen for that city.
 *
 * The content is set here rather than by launching `MainActivity`: the Koin graph has to be
 * replaced before anything composes, and the activity would have composed already.
 */
@RunWith(AndroidJUnit4::class)
class WeatherNavHostTest {

    @get:Rule(order = 0)
    val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.ACCESS_COARSE_LOCATION)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val cityRepository = FakeCityRepository()
    private val weatherRepository = FakeWeatherRepository()
    private val locationProvider = FakeLocationProvider()
    private val reverseGeocoder = FakeReverseGeocoder()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val nextHours = context.getString(DetailR.string.detail_next_hours)
    private val back = context.getString(DetailR.string.detail_back)
    private val networkError = context.getString(DetailR.string.detail_error_network)

    @Before
    fun replaceTheDataLayer() {
        // The application object has already started Koin, so this graph takes over from that one.
        stopKoin()
        startKoin {
            androidContext(context)
            modules(
                commonModule,
                uiModule,
                domainModule,
                searchModule,
                detailModule,
                module {
                    single<CityRepository> { cityRepository }
                    single<WeatherRepository> { weatherRepository }
                    single<LocationProvider> { locationProvider }
                    single<ReverseGeocoder> { reverseGeocoder }
                },
            )
        }
    }

    @After
    fun stopGraph() = stopKoin()

    private fun setContent() {
        composeRule.setContent {
            WeatherTheme { WeatherNavHost() }
        }
    }

    /**
     * Waits for exactly one match rather than at least one: during a navigation transition both
     * screens are briefly in the tree, and "Tokyo" is on the card and on the header it becomes.
     */
    private fun awaitExactlyOne(value: String) =
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(value).fetchSemanticsNodes().size == 1
        }

    private fun awaitGone(value: String) =
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(value).fetchSemanticsNodes().isEmpty()
        }

    private fun searchForTokyo() {
        composeRule.onNode(hasSetTextAction()).performTextInput("tok")
        // A temperature on the card is the search, the debounce and the card's own fetch all done.
        awaitExactlyOne(CARD_TEMPERATURE)
    }

    @Test
    fun tappingACardOpensThatCityAndBackReturnsToTheResults() {
        cityRepository.result = Result.success(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        weatherRepository.detailedForecasts = { Result.success(detailedForecast()) }
        setContent()

        searchForTokyo()
        composeRule.onNodeWithText(TOKYO.name).performClick()

        // Detail is the only screen with an hourly section, so its title is what identifies it.
        awaitExactlyOne(nextHours)

        // The hero animation on Detail runs forever, so the clock is held for the tap: an
        // advancing clock would never reach a frame the framework calls idle.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(back).performClick()
        composeRule.mainClock.autoAdvance = true

        awaitGone(nextHours)
        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
    }

    /** The route carries the city, so Detail names it even when its own forecast never arrives. */
    @Test
    fun theCityTravelsToDetailThroughTheRoute() {
        cityRepository.result = Result.success(listOf(TOKYO))
        weatherRepository.cityForecasts = { Result.success(cityForecast()) }
        weatherRepository.detailedForecasts = { Result.failure(WeatherError.Network) }
        setContent()

        searchForTokyo()
        composeRule.onNodeWithText(TOKYO.name).performClick()

        // The forecast fails, so the header is all that is left — and it is still the right city.
        awaitExactlyOne(networkError)
        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo, Japan").assertIsDisplayed()
    }
}

private const val TIMEOUT_MILLIS = 10_000L

/** What `search_temperature` makes of the fixture's 31.4°, and unique on either screen. */
private const val CARD_TEMPERATURE = "31°"

private val TOKYO = City(
    id = 1L,
    name = "Tokyo",
    admin1 = "Tokyo",
    country = "Japan",
    countryCode = "JP",
    latitude = 35.6895,
    longitude = 139.6917,
)

private val FIRST_HOUR = LocalDateTime.of(2026, 8, 9, 15, 0)

private val FIRST_DAY = LocalDate.of(2026, 8, 9)

private val CURRENT = CurrentWeather(
    temperature = 31.4,
    condition = WeatherCondition.PARTLY_CLOUDY,
    isDay = true,
    time = FIRST_HOUR,
)

private val ZONE = CityZone(zoneId = "Asia/Tokyo", offsetSeconds = 32400)

/** Highs and lows are kept away from the current 31°, so no day's cell reads as the temperature. */
private fun daily() = List(7) { index ->
    DailyForecast(
        date = FIRST_DAY.plusDays(index.toLong()),
        condition = WeatherCondition.CLEAR,
        maxTemperature = 40.0 + index,
        minTemperature = 10.0 + index,
    )
}

private fun cityForecast() = CityForecast(current = CURRENT, daily = daily(), zone = ZONE)

private fun detailedForecast() = DetailedForecast(
    current = CURRENT,
    hourly = List(24) { index ->
        HourlyForecast(
            time = FIRST_HOUR.plusHours(index.toLong()),
            condition = WeatherCondition.CLEAR,
            temperature = 50.0 + index,
            isDay = index < 4,
        )
    },
    daily = daily(),
    zone = ZONE,
)
