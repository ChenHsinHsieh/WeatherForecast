package com.interview.weatherforecast.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.component.LoadingIndicator
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.component.CityWeatherCard
import com.interview.weatherforecast.feature.search.component.CurrentLocationCard
import com.interview.weatherforecast.feature.search.text.SearchTextProvider
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * The stateful entry point: it holds the ViewModel so that the content composable below never has
 * to. Navigation leaves through [onCityClick] rather than an effect.
 */
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    onCityClick: (City) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
    text: SearchTextProvider = koinInject(),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.effect.flowWithLifecycle(lifecycle, Lifecycle.State.STARTED).collect { effect ->
            when (effect) {
                // Both belong to the current location card, which arrives with its own ticket.
                SearchEffect.RequestLocationPermission,
                SearchEffect.OpenAppSettings,
                -> Unit
            }
        }
    }

    SearchScreen(
        modifier = modifier,
        uiState = uiState,
        text = text,
        onIntent = viewModel::onIntent,
        onCityClick = onCityClick,
    )
}

@Composable
internal fun SearchScreen(
    modifier: Modifier = Modifier,
    uiState: SearchUiState,
    text: SearchTextProvider,
    onIntent: (SearchIntent) -> Unit,
    onCityClick: (City) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = text.title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(
                start = Dimen.spaceM,
                end = Dimen.spaceM,
                top = Dimen.spaceL,
            ),
        )
        OutlinedTextField(
            value = uiState.query,
            onValueChange = { query -> onIntent(SearchIntent.QueryChanged(query)) },
            placeholder = { Text(text = text.searchHint) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimen.spaceM),
        )
        LazyColumn(
            contentPadding = PaddingValues(
                start = Dimen.spaceM,
                end = Dimen.spaceM,
                bottom = Dimen.spaceL,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            item(key = CURRENT_LOCATION_KEY) {
                CurrentLocationCard(
                    title = text.currentLocation,
                    onClick = { onIntent(SearchIntent.CurrentLocationClicked) },
                )
            }
            results(uiState = uiState, text = text, onIntent = onIntent, onCityClick = onCityClick)
        }
    }
}

private const val CURRENT_LOCATION_KEY = "current-location"

private fun LazyListScope.results(
    uiState: SearchUiState,
    text: SearchTextProvider,
    onIntent: (SearchIntent) -> Unit,
    onCityClick: (City) -> Unit,
) {
    when (val results = uiState.results) {
        SearchResults.Idle -> Unit

        SearchResults.Searching -> item {
            LoadingIndicator(modifier = Modifier.fillMaxWidth())
        }

        SearchResults.Empty -> item {
            Text(
                text = text.noResults,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is SearchResults.Failed -> item {
            Text(
                text = results.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is SearchResults.Loaded -> items(
            items = results.cards,
            key = { card -> card.city.id },
        ) { card ->
            // Entering the viewport is what asks for the forecast; the reducer drops repeats.
            LaunchedEffect(card.city.id) {
                onIntent(SearchIntent.CardBecameVisible(card.city.id))
            }
            CityWeatherCard(
                card = card,
                onClick = {
                    if (card is CityCardUi.Failed) {
                        onIntent(SearchIntent.CardClicked(card.city.id))
                    } else {
                        onCityClick(card.city)
                    }
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SearchScreenPreview() {
    WeatherTheme {
        SearchScreen(
            uiState = SearchUiState(
                query = "Tokyo",
                results = SearchResults.Loaded(
                    cards = listOf(
                        CityCardUi.NotRequested(
                            City(
                                id = 1L,
                                name = "Tokyo",
                                admin1 = "Tokyo",
                                country = "Japan",
                                countryCode = "JP",
                                latitude = 35.6895,
                                longitude = 139.6917,
                            ),
                            flagUrl = null,
                            subtitle = "",
                            backgroundRes = com.interview.weatherforecast.core.ui.R.drawable.bg_weather_unknown_night
                        ),
                    ),
                ),
            ),
            text = PreviewSearchTextProvider(),
            onIntent = {},
            onCityClick = {},
        )
    }
}

private class PreviewSearchTextProvider : SearchTextProvider {
    override val title = "Weather"
    override val searchHint = "Search for a city"
    override val currentLocation = "Current Location"
    override val noResults = "No cities match that name"
    override val today = "Today"
    override fun temperature(celsius: Double) = "31°"
    override fun highLow(high: Double, low: Double) = "H:31° L:23°"
    override fun condition(condition: WeatherCondition) = "Partly cloudy"
    override fun errorMessage(error: Throwable) = "Something went wrong"
}
