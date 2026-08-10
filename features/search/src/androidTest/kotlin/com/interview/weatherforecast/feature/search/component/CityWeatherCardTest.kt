package com.interview.weatherforecast.feature.search.component

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.CityCardUi
import com.interview.weatherforecast.feature.search.TOKYO
import com.interview.weatherforecast.feature.search.failedCard
import com.interview.weatherforecast.feature.search.loadedCard
import com.interview.weatherforecast.feature.search.loadingCard
import com.interview.weatherforecast.feature.search.notRequestedCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * One card, one state at a time. The name and the subtitle are on every card, so each test here is
 * really about what the card adds — or withholds — beyond them.
 */
@RunWith(AndroidJUnit4::class)
class CityWeatherCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0

    private fun setCard(card: CityCardUi) {
        composeRule.setContent {
            WeatherTheme {
                CityWeatherCard(card = card, onClick = { clicks++ })
            }
        }
    }

    @Test
    fun aLoadedCardShowsTheForecastItWasGiven() {
        val card = loadedCard(TOKYO)
        setCard(card)

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText(card.subtitle).assertIsDisplayed()
        composeRule.onNodeWithText(card.temperature).assertIsDisplayed()
        composeRule.onNodeWithText(card.conditionText).assertIsDisplayed()
        composeRule.onNodeWithText(card.highLow).assertIsDisplayed()
    }

    @Test
    fun aLoadedCardShowsAllSevenDays() {
        val card = loadedCard(TOKYO)
        setCard(card)

        card.days.forEach { day ->
            composeRule.onNodeWithText(day.label).assertIsDisplayed()
            composeRule.onNodeWithText(day.high).assertIsDisplayed()
            composeRule.onNodeWithText(day.low).assertIsDisplayed()
        }
    }

    /** A loading card is the placeholder for a forecast, so it must not claim to have one yet. */
    @Test
    fun aLoadingCardNamesTheCityAndNothingElse() {
        // The shimmer runs forever, so the clock is held rather than left to advance itself.
        composeRule.mainClock.autoAdvance = false
        val card = loadingCard(TOKYO)
        setCard(card)

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText(card.subtitle).assertIsDisplayed()
        composeRule.onNodeWithText(loadedCard(TOKYO).temperature).assertDoesNotExist()
    }

    @Test
    fun aFailedCardShowsWhyItFailed() {
        setCard(failedCard(TOKYO, message = "card-error"))

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText("card-error").assertIsDisplayed()
    }

    /** Unrequested and failed share a layout; the empty message is what tells them apart. */
    @Test
    fun anUnrequestedCardCarriesNoMessage() {
        setCard(notRequestedCard(TOKYO))

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText("card-error").assertDoesNotExist()
    }

    @Test
    fun theWholeCardIsTheTapTarget() {
        setCard(loadedCard(TOKYO))

        composeRule.onNodeWithText(TOKYO.name).performClick()

        assertEquals(1, clicks)
    }

    /** The Current Location card rides on this slot to add its pin. */
    @Test
    fun theRightCornerSlotIsRendered() {
        composeRule.setContent {
            WeatherTheme {
                CityWeatherCard(
                    card = loadedCard(TOKYO),
                    rightCornerContent = { Text(text = "corner") },
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithText("corner").assertIsDisplayed()
    }
}
