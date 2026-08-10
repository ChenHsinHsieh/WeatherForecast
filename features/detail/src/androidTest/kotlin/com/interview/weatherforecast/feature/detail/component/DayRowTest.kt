package com.interview.weatherforecast.feature.detail.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.detail.DayRowUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DayRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** The icon is deliberately undescribed, so the weekday and both temperatures are the row. */
    @Test
    fun showsTheWeekdayAndBothTemperatures() {
        composeRule.setContent {
            WeatherTheme {
                DayRow(
                    day = DayRowUi(
                        label = "today",
                        iconRes = R.drawable.ic_weather_clear_day,
                        low = "10°",
                        high = "40°",
                    ),
                )
            }
        }

        composeRule.onNodeWithText("today").assertIsDisplayed()
        composeRule.onNodeWithText("10°").assertIsDisplayed()
        composeRule.onNodeWithText("40°").assertIsDisplayed()
    }
}
