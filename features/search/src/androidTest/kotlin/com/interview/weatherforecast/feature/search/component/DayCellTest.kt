package com.interview.weatherforecast.feature.search.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.DayCellUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DayCellTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** The icon is deliberately undescribed, so the three labels are the whole readable cell. */
    @Test
    fun showsTheLabelAndBothTemperatures() {
        composeRule.setContent {
            WeatherTheme {
                DayCell(
                    day = DayCellUi(
                        label = "today",
                        iconRes = R.drawable.ic_weather_clear_day,
                        high = "40°",
                        low = "10°",
                    ),
                )
            }
        }

        composeRule.onNodeWithText("today").assertIsDisplayed()
        composeRule.onNodeWithText("40°").assertIsDisplayed()
        composeRule.onNodeWithText("10°").assertIsDisplayed()
    }
}
