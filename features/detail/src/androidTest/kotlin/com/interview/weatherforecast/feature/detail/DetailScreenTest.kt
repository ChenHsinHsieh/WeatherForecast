package com.interview.weatherforecast.feature.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The stateless screen, driven straight from a [DetailUiState]. The header sits outside the state
 * machine's reach — it is painted from the navigation argument — so it is asserted on separately
 * from whatever the forecast is doing.
 */
@RunWith(AndroidJUnit4::class)
class DetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val text = FakeDetailTextProvider()
    private val intents = mutableListOf<DetailIntent>()
    private var backs = 0

    /**
     * Both the hero animation and the loading shimmer run forever, so a clock left to advance
     * itself never reaches a frame the test framework calls idle.
     */
    @Before
    fun holdTheClock() {
        composeRule.mainClock.autoAdvance = false
    }

    private fun setScreen(content: DetailContent) {
        composeRule.setContent {
            WeatherTheme {
                DetailScreen(
                    uiState = detailUiState(content),
                    text = text,
                    onIntent = { intents += it },
                    onBack = { backs++ },
                )
            }
        }
    }

    /** The header renders from the navigation argument, so it is up before anything is asked for. */
    @Test
    fun theHeaderIsOnScreenWhileTheForecastIsStillInFlight() {
        setScreen(DetailContent.Loading)

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo, Japan").assertIsDisplayed()
    }

    /** A placeholder must not claim to have a forecast it has not been given. */
    @Test
    fun aLoadingScreenShowsNoForecast() {
        setScreen(DetailContent.Loading)

        composeRule.onNodeWithText(text.nextHours).assertDoesNotExist()
        composeRule.onNodeWithText(text.nextDays).assertDoesNotExist()
    }

    @Test
    fun aFailedScreenShowsTheMessageAndKeepsTheHeader() {
        setScreen(DetailContent.Failed("detail-error"))

        composeRule.onNodeWithText("detail-error").assertIsDisplayed()
        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
    }

    @Test
    fun retryingAsksTheStateMachineToReload() {
        setScreen(DetailContent.Failed("detail-error"))

        composeRule.onNodeWithText(text.retry).performClick()

        assertEquals(listOf(DetailIntent.Retry), intents)
    }

    @Test
    fun theWayBackIsReachableEvenWhenTheForecastFailed() {
        setScreen(DetailContent.Failed("detail-error"))

        composeRule.onNodeWithContentDescription(text.back).performClick()

        assertEquals(1, backs)
    }

    @Test
    fun aLoadedScreenShowsTheCurrentConditions() {
        val content = loadedContent()
        setScreen(content)

        composeRule.onNodeWithText(content.temperature).assertIsDisplayed()
        composeRule.onNodeWithText(content.conditionText).assertIsDisplayed()
        composeRule.onNodeWithText(content.highLow).assertIsDisplayed()
        composeRule.onNodeWithText(text.nextHours).assertIsDisplayed()
    }

    @Test
    fun theHourlyRowScrollsThroughAllTwentyFour() {
        val content = loadedContent()
        setScreen(content)

        composeRule.onNodeWithText(content.hours.first().label).assertIsDisplayed()
        composeRule.onNodeWithText(content.hours.first().temperature).assertIsDisplayed()

        // The lazy row composes only what fits, so the last cell has to be scrolled into being.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(content.hours.lastIndex)

        composeRule.onNodeWithText(content.hours.last().label).assertIsDisplayed()
        composeRule.onNodeWithText(content.hours.last().temperature).assertIsDisplayed()
    }

    /**
     * The seven days sit below the fold in one scrolling column, which composes all of them
     * whether or not they are in view — so existence, not visibility, is what there is to assert.
     */
    @Test
    fun everyOneOfTheSevenDaysIsRendered() {
        val content = loadedContent()
        setScreen(content)

        content.days.forEach { day ->
            composeRule.onNodeWithText(day.label).assertExists()
            composeRule.onNodeWithText(day.high).assertExists()
            composeRule.onNodeWithText(day.low).assertExists()
        }
    }

    @Test
    fun aLoadedScreenStillCarriesItsHeaderAndTheWayBack() {
        setScreen(loadedContent())

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(text.back).performClick()

        assertEquals(1, backs)
    }
}
