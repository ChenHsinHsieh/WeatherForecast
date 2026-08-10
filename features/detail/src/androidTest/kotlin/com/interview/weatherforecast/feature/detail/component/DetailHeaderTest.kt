package com.interview.weatherforecast.feature.detail.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetailHeaderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var backs = 0

    private fun setHeader(title: String = "Tokyo", subtitle: String = "Tokyo, Japan") {
        composeRule.setContent {
            WeatherTheme {
                DetailHeader(
                    title = title,
                    subtitle = subtitle,
                    flagUrl = null,
                    backLabel = "back",
                    onBack = { backs++ },
                )
            }
        }
    }

    @Test
    fun showsTheTitleAndSubtitle() {
        setHeader()

        composeRule.onNodeWithText("Tokyo").assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo, Japan").assertIsDisplayed()
    }

    /** The back arrow is the one icon here that is not decorative, so it is labelled. */
    @Test
    fun theBackButtonIsLabelledAndCallsBack() {
        setHeader()

        composeRule.onNodeWithContentDescription("back").performClick()

        assertEquals(1, backs)
    }

    /** A city with no region and no country has an empty subtitle, which draws nothing. */
    @Test
    fun anEmptySubtitleIsLeftOut() {
        setHeader(title = "Current Location", subtitle = "")

        composeRule.onNodeWithText("Current Location").assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo, Japan").assertDoesNotExist()
    }
}
