package com.interview.weatherforecast.feature.search

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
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
    val context = LocalContext.current
    val activity = LocalActivity.current

    // The launcher answers `granted` immediately and without UI when the permission is already
    // held, which is why no separate permission checker exists. A denial with no rationale left to
    // show is the second one: the system will not ask again.
    val permissionLauncher = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        viewModel.onIntent(
            SearchIntent.PermissionResult(
                granted = granted,
                permanentlyDenied = !granted &&
                    activity?.shouldShowRequestPermissionRationale(LOCATION_PERMISSION) == false,
            ),
        )
    }

    // Settings reports nothing back, so a granted permission would otherwise never reach the state
    // machine and `PermanentlyDenied` would be terminal. Asking again on the way back delivers it:
    // the launcher answers `granted` without UI, and a still-denied answer is a free no-op.
    var returningFromSettings by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(permissionLauncher) {
        if (returningFromSettings) {
            returningFromSettings = false
            permissionLauncher.launch(LOCATION_PERMISSION)
        }
        onPauseOrDispose { }
    }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.effect.flowWithLifecycle(lifecycle, Lifecycle.State.STARTED).collect { effect ->
            when (effect) {
                SearchEffect.RequestLocationPermission ->
                    permissionLauncher.launch(LOCATION_PERMISSION)

                SearchEffect.OpenAppSettings -> context.openAppSettings()
            }
        }
    }

    // Only an already-held permission enters on its own: entering the app is not a request to be
    // asked for location, so without it the card stays untouched and the ask waits for a tap. The
    // read is the screen's rather than the reducer's because it is an Android question, and the one
    // Android question the launcher cannot answer without a dialog.
    //
    // Fired on every entry, including a rotation or a return from Detail. Whether an entry counts
    // is still the reducer's call, not this effect's: it may leave `Init` alone, so a card that has
    // moved on is not restarted.
    LaunchedEffect(viewModel) {
        if (context.hasLocationPermission()) {
            viewModel.onIntent(SearchIntent.CurrentLocationEntered)
        }
    }

    SearchScreen(
        modifier = modifier,
        uiState = uiState,
        text = text,
        onIntent = viewModel::onIntent,
        onCityClick = onCityClick,
        onOpenAppSettings = {
            returningFromSettings = true
            context.openAppSettings()
        },
    )
}

private const val LOCATION_PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

/**
 * A read, not a request: the launcher is still the only thing that asks. Entering needs the answer
 * without a dialog, which the launcher cannot give and `shouldShowRequestPermissionRationale` cannot
 * either — it is `false` both before the first ask and after the last.
 */
private fun Context.hasLocationPermission(): Boolean =
    checkSelfPermission(LOCATION_PERMISSION) == PackageManager.PERMISSION_GRANTED

/** Where a permanently denied card sends the user; the app can no longer ask for itself. */
private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

@Composable
internal fun SearchScreen(
    modifier: Modifier = Modifier,
    uiState: SearchUiState,
    text: SearchTextProvider,
    onIntent: (SearchIntent) -> Unit,
    onCityClick: (City) -> Unit,
    onOpenAppSettings: () -> Unit,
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
            // An empty query has nothing to clear, and the button leaves with the text it cleared.
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = { onIntent(SearchIntent.QueryChanged("")) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = text.clearQuery,
                        )
                    }
                }
            },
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
                val currentLocationUi = uiState.currentLocationUi
                CurrentLocationCard(
                    state = currentLocationUi,
                    onClick = {
                        when (currentLocationUi) {
                            // The app has spent its two asks, so the card sends the user out.
                            is CurrentLocationUi.PermanentlyDenied -> onOpenAppSettings()
                            is CurrentLocationUi.Loaded -> onCityClick(currentLocationUi.city)
                            else -> onIntent(SearchIntent.CurrentLocationClicked)
                        }
                    },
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
            LoadingIndicator(modifier = Modifier.fillMaxWidth().padding(top = Dimen.spaceM))
        }

        SearchResults.Empty -> item {
            Text(
                text = text.noResults,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Dimen.spaceM),
            )
        }

        is SearchResults.Failed -> item {
            Text(
                text = results.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Dimen.spaceM),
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
            onOpenAppSettings = {},
        )
    }
}

private class PreviewSearchTextProvider : SearchTextProvider {
    override val title = "Weather"
    override val searchHint = "Search for a city"
    override val clearQuery = "Clear search"
    override val currentLocation = "Current Location"
    override val requestLocationPermission = "Request Location Permission"
    override val requestCurrentLocation = "Request Current Location"
    override val findingLocation = "Locating..."
    override val locationPermissionDenied = "Location access is off. Tap to open settings."
    override val noResults = "No cities match that name"
    override val today = "Today"
    override fun temperature(celsius: Double) = "31°"
    override fun highLow(high: Double, low: Double) = "H:31° L:23°"
    override fun condition(condition: WeatherCondition) = "Partly cloudy"
    override fun errorMessage(error: Throwable) = "Something went wrong"
}
