package com.interview.weatherforecast.core.ui.component

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoadingIndicatorTest {

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * An indeterminate spinner animates forever, so a clock that advances itself never reaches a
     * frame the test framework calls idle and every assertion below would time out instead.
     */
    @Before
    fun holdTheClock() {
        composeRule.mainClock.autoAdvance = false
    }

    @Test
    fun readsAsAnIndeterminateProgressIndicator() {
        composeRule.setContent { LoadingIndicator() }

        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
    }
}
