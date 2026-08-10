package com.interview.weatherforecast.core.ui.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ErrorStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheMessageAndTheRetryLabelItWasGiven() {
        composeRule.setContent {
            ErrorState(message = "message", retryLabel = "retry", onRetry = {})
        }

        composeRule.onNodeWithText("message").assertIsDisplayed()
        composeRule.onNodeWithText("retry").assertIsDisplayed()
    }

    @Test
    fun retryingCallsBack() {
        var retries = 0
        composeRule.setContent {
            ErrorState(message = "message", retryLabel = "retry", onRetry = { retries++ })
        }

        composeRule.onNodeWithText("retry").performClick()

        assertEquals(1, retries)
    }
}
