package com.interview.weatherforecast.feature.search

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The stateless screen, driven straight from a [SearchUiState]. Every test here answers one of two
 * questions: what a given state puts on screen, and which intent a given gesture sends back.
 */
@RunWith(AndroidJUnit4::class)
class SearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val text = FakeSearchTextProvider()
    private val intents = mutableListOf<SearchIntent>()
    private val clickedCities = mutableListOf<City>()
    private var openedAppSettings = 0

    /**
     * The query in these states is always the prefix that would have produced the results, never a
     * city's whole name: the search field's own text is a node in the tree, so a query of "Tokyo"
     * would leave `onNodeWithText("Tokyo")` meaning both the field and the card.
     */
    private fun setScreen(uiState: SearchUiState) {
        composeRule.setContent {
            WeatherTheme {
                SearchScreen(
                    uiState = uiState,
                    text = text,
                    onIntent = { intents += it },
                    onCityClick = { clickedCities += it },
                    onOpenAppSettings = { openedAppSettings++ },
                )
            }
        }
    }

    @Test
    fun showsTheTitleAndTheSearchHint() {
        setScreen(SearchUiState())

        composeRule.onNodeWithText(text.title).assertIsDisplayed()
        composeRule.onNodeWithText(text.searchHint).assertIsDisplayed()
    }

    @Test
    fun typingSendsTheQueryOnAsAnIntent() {
        setScreen(SearchUiState())

        // Matched by its edit action rather than its placeholder: the hint is the only text on the
        // field, and asking for it by text would not say whether the field or the label was found.
        composeRule.onNode(hasSetTextAction()).performTextInput("Tok")

        assertEquals(
            listOf(SearchIntent.QueryChanged("Tok")),
            intents.filterIsInstance<SearchIntent.QueryChanged>(),
        )
    }

    /** An empty query has nothing to clear, so the button is not there to be pressed. */
    @Test
    fun theClearButtonIsAbsentUntilSomethingIsTyped() {
        setScreen(SearchUiState(query = ""))

        composeRule.onNodeWithContentDescription(text.clearQuery).assertDoesNotExist()
    }

    @Test
    fun clearingEmptiesTheQuery() {
        setScreen(SearchUiState(query = "tok"))

        composeRule.onNodeWithContentDescription(text.clearQuery).performClick()

        assertEquals(listOf(SearchIntent.QueryChanged("")), intents)
    }

    @Test
    fun aSearchInFlightShowsASpinner() {
        // The spinner animates forever, so a self-advancing clock never reaches an idle frame.
        composeRule.mainClock.autoAdvance = false
        setScreen(SearchUiState(query = "tok", results = SearchResults.Searching))

        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
    }

    @Test
    fun searchingWithNoMatchesSaysSo() {
        setScreen(SearchUiState(query = "zzz", results = SearchResults.Empty))

        composeRule.onNodeWithText(text.noResults).assertIsDisplayed()
    }

    @Test
    fun aFailedSearchShowsItsMessage() {
        setScreen(SearchUiState(query = "tok", results = SearchResults.Failed("search-error")))

        composeRule.onNodeWithText("search-error").assertIsDisplayed()
    }

    @Test
    fun resultsAreListedByName() {
        setScreen(
            SearchUiState(
                query = "tok",
                results = SearchResults.Loaded(
                    listOf(notRequestedCard(TOKYO), notRequestedCard(OSAKA)),
                ),
            ),
        )

        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
        composeRule.onNodeWithText(OSAKA.name).assertIsDisplayed()
    }

    /** Entering the viewport is what asks for a card's forecast; nothing else does. */
    @Test
    fun everyCardOnScreenReportsThatItBecameVisible() {
        setScreen(
            SearchUiState(
                query = "tok",
                results = SearchResults.Loaded(
                    listOf(notRequestedCard(TOKYO), notRequestedCard(OSAKA)),
                ),
            ),
        )
        // Nothing is asserted on the tree first, so the effects each card launches have to be let
        // through before the recorded intents mean anything.
        composeRule.waitForIdle()

        assertEquals(
            listOf(TOKYO.id, OSAKA.id),
            intents.filterIsInstance<SearchIntent.CardBecameVisible>().map { it.cityId },
        )
    }

    @Test
    fun tappingALoadedCardNavigatesToIt() {
        setScreen(
            SearchUiState(query = "tok", results = SearchResults.Loaded(listOf(loadedCard(TOKYO)))),
        )

        composeRule.onNodeWithText(TOKYO.name).performClick()

        assertEquals(listOf(TOKYO), clickedCities)
        assertTrue(intents.none { it is SearchIntent.CardClicked })
    }

    /** A failed card is the one card a tap retries rather than opens. */
    @Test
    fun tappingAFailedCardRetriesItInsteadOfNavigating() {
        setScreen(
            SearchUiState(query = "tok", results = SearchResults.Loaded(listOf(failedCard(TOKYO)))),
        )

        composeRule.onNodeWithText(TOKYO.name).performClick()

        assertEquals(listOf(SearchIntent.CardClicked(TOKYO.id)), intents.filterIsInstance<SearchIntent.CardClicked>())
        assertTrue(clickedCities.isEmpty())
    }

    @Test
    fun theCurrentLocationCardIsAboveTheResults() {
        setScreen(
            SearchUiState(
                currentLocationUi = CurrentLocationUi.Idle(text.requestLocationPermission),
                results = SearchResults.Loaded(listOf(notRequestedCard(TOKYO))),
            ),
        )

        composeRule.onNodeWithText(text.requestLocationPermission).assertIsDisplayed()
        composeRule.onNodeWithText(TOKYO.name).assertIsDisplayed()
    }

    @Test
    fun tappingAnIdleCurrentLocationCardAsksAgain() {
        setScreen(
            SearchUiState(currentLocationUi = CurrentLocationUi.Idle(text.requestLocationPermission)),
        )

        composeRule.onNodeWithText(text.requestLocationPermission).performClick()

        assertEquals(listOf(SearchIntent.CurrentLocationClicked), intents)
    }

    /** The app has spent its two asks, so the card leaves the app rather than asking a third time. */
    @Test
    fun tappingAPermanentlyDeniedCardOpensSettings() {
        setScreen(
            SearchUiState(
                currentLocationUi = CurrentLocationUi.PermanentlyDenied(
                    title = text.requestLocationPermission,
                    message = text.locationPermissionDenied,
                ),
            ),
        )

        composeRule.onNodeWithText(text.locationPermissionDenied).assertIsDisplayed()
        composeRule.onNodeWithText(text.requestLocationPermission).performClick()

        assertEquals(1, openedAppSettings)
        assertTrue(intents.isEmpty())
    }

    @Test
    fun tappingALoadedCurrentLocationCardNavigatesToItsCity() {
        setScreen(
            SearchUiState(
                currentLocationUi = CurrentLocationUi.Loaded(
                    title = text.currentLocation,
                    city = TAIPEI,
                    card = loadedCard(TAIPEI),
                ),
            ),
        )

        composeRule.onNodeWithText(TAIPEI.name).performClick()

        assertEquals(listOf(TAIPEI), clickedCities)
    }
}
