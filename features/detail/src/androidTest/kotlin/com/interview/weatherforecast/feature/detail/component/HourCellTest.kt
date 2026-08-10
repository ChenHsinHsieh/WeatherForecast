package com.interview.weatherforecast.feature.detail.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.detail.HourCellUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HourCellTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** The icon is deliberately undescribed, so the hour and its temperature are the whole cell. */
    @Test
    fun showsTheHourAndItsTemperature() {
        composeRule.setContent {
            WeatherTheme {
                HourCell(
                    hour = HourCellUi(
                        label = "15:00",
                        iconRes = R.drawable.ic_weather_clear_day,
                        temperature = "31°",
                    ),
                )
            }
        }

        composeRule.onNodeWithText("15:00").assertIsDisplayed()
        composeRule.onNodeWithText("31°").assertIsDisplayed()
    }
}
