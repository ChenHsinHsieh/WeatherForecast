package com.interview.weatherforecast.feature.search.component

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.CurrentLocationUi
import com.interview.weatherforecast.feature.search.TAIPEI
import com.interview.weatherforecast.feature.search.loadedCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Every state but `Loaded` is the same greyed-out card wearing a different prompt, so these tests
 * are mostly about which prompt each state puts up and whether it stays tappable while it does.
 */
@RunWith(AndroidJUnit4::class)
class CurrentLocationCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0

    private fun setCard(state: CurrentLocationUi) {
        composeRule.setContent {
            WeatherTheme {
                CurrentLocationCard(state = state, onClick = { clicks++ })
            }
        }
    }

    /** Nothing has been asked yet, and without the permission nothing will be until this is tapped. */
    @Test
    fun anUntouchedCardShowsItsTitleAndStaysTappable() {
        setCard(CurrentLocationUi.Init("request-permission"))

        composeRule.onNodeWithText("request-permission").assertIsDisplayed()
        composeRule.onNodeWithText("request-permission").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun anIdleCardShowsItsTitleAndStaysTappable() {
        setCard(CurrentLocationUi.Idle("request-permission"))

        composeRule.onNodeWithText("request-permission").assertIsDisplayed()
        composeRule.onNodeWithText("request-permission").performClick()

        assertEquals(1, clicks)
    }

    /** Asking is not a state of its own on screen: the card looks exactly as it did before. */
    @Test
    fun aCardAwaitingThePermissionDialogLooksIdle() {
        setCard(CurrentLocationUi.RequestingPermission("request-permission"))

        composeRule.onNodeWithText("request-permission").assertIsDisplayed()
        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertDoesNotExist()
    }

    @Test
    fun aLocatingCardSpins() {
        // The spinner animates forever, so the clock is held rather than left to advance itself.
        composeRule.mainClock.autoAdvance = false
        setCard(CurrentLocationUi.Locating("locating"))

        composeRule.onNodeWithText("locating").assertIsDisplayed()
        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
    }

    @Test
    fun aPermanentlyDeniedCardExplainsWhereToGo() {
        setCard(
            CurrentLocationUi.PermanentlyDenied(
                title = "request-permission",
                message = "open-settings",
            ),
        )

        composeRule.onNodeWithText("request-permission").assertIsDisplayed()
        composeRule.onNodeWithText("open-settings").assertIsDisplayed()
    }

    @Test
    fun aFailedCardShowsWhyTheFixFailed() {
        setCard(CurrentLocationUi.Failed(title = "request-location", message = "location-error"))

        composeRule.onNodeWithText("request-location").assertIsDisplayed()
        composeRule.onNodeWithText("location-error").assertIsDisplayed()
    }

    /** Once loaded it is an ordinary city card, forecast and all. */
    @Test
    fun aLoadedCardShowsTheForecast() {
        val card = loadedCard(TAIPEI)
        setCard(CurrentLocationUi.Loaded(title = "current-location", city = TAIPEI, card = card))

        composeRule.onNodeWithText(TAIPEI.name).assertIsDisplayed()
        composeRule.onNodeWithText(card.temperature).assertIsDisplayed()
        composeRule.onNodeWithText(card.highLow).assertIsDisplayed()
    }

    @Test
    fun aLoadedCardIsTappable() {
        setCard(
            CurrentLocationUi.Loaded(
                title = "current-location",
                city = TAIPEI,
                card = loadedCard(TAIPEI),
            ),
        )

        composeRule.onNodeWithText(TAIPEI.name).performClick()

        assertEquals(1, clicks)
    }
}
