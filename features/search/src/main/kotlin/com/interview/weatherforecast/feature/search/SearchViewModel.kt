package com.interview.weatherforecast.feature.search

import androidx.lifecycle.viewModelScope
import com.interview.weatherforecast.core.common.datetime.DateFormatter
import com.interview.weatherforecast.core.common.mvi.FsmViewModel
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.domain.usecase.GetCityForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.SearchCitiesUseCase
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider
import com.interview.weatherforecast.feature.search.text.SearchTextProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Long enough to swallow a burst of typing, short enough that the list still feels live. */
private const val SEARCH_DEBOUNCE_MILLIS = 400L

private const val SUBTITLE_SEPARATOR = ", "

class SearchViewModel(
    private val searchCities: SearchCitiesUseCase,
    private val getCityForecast: GetCityForecastUseCase,
    private val text: SearchTextProvider,
    private val drawables: WeatherDrawableProvider,
    private val flagUrls: FlagUrlProvider,
    private val dateFormatter: DateFormatter,
) : FsmViewModel<SearchUiState, SearchEffect, SearchIntent>(SearchUiState()) {

    private var searchJob: Job? = null

    override fun reduce(currentState: SearchUiState, intent: SearchIntent): SearchUiState =
        when (intent) {
            is SearchIntent.QueryChanged -> currentState.copy(
                query = intent.query,
                results = if (intent.query.isBlank()) {
                    SearchResults.Idle
                } else {
                    SearchResults.Searching
                },
            )

            is SearchIntent.SearchSucceeded -> currentState.copy(
                results = if (intent.cities.isEmpty()) {
                    SearchResults.Empty
                } else {
                    SearchResults.Loaded(intent.cities.map { notRequestCard(it) })
                },
            )

            is SearchIntent.SearchFailed ->
                currentState.copy(results = SearchResults.Failed(text.errorMessage(intent.error)))

            // Anything but `NotRequested` comes back unchanged, and an unchanged state neither
            // updates nor fires `onTransition` — that no-op is the whole deduplication.
            is SearchIntent.CardBecameVisible -> currentState.replaceCard(intent.cityId) { card ->
                if (card is CityCardUi.NotRequested) loadingCard(card.city) else card
            }

            // Only a failed card retries; every other card navigates instead of transitioning.
            is SearchIntent.CardClicked -> currentState.replaceCard(intent.cityId) { card ->
                if (card is CityCardUi.Failed) loadingCard(card.city) else card
            }

            is SearchIntent.ForecastLoaded -> currentState.replaceCard(intent.cityId) { card ->
                loadedCard(card.city, intent.forecast)
            }

            is SearchIntent.ForecastFailed -> currentState.replaceCard(intent.cityId) { card ->
                failedCard(card.city, text.errorMessage(intent.error))
            }

            // The Current Location card's own machine lands with the current-location ticket.
            is SearchIntent.CurrentLocationClicked,
            is SearchIntent.PermissionResult,
            is SearchIntent.CurrentLocationLoaded,
            is SearchIntent.CurrentLocationFailed,
            -> currentState
        }

    override fun onTransition(from: SearchUiState, to: SearchUiState, intent: SearchIntent) {
        when (intent) {
            is SearchIntent.QueryChanged -> restartSearch(intent.query)
            is SearchIntent.CardBecameVisible -> fetchForecast(to, intent.cityId)
            is SearchIntent.CardClicked -> fetchForecast(to, intent.cityId)
            else -> Unit
        }
    }

    /** Cancelling the previous job is the debounce: only the last keystroke survives the delay. */
    private fun restartSearch(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            searchCities(query).fold(
                onSuccess = { onIntent(SearchIntent.SearchSucceeded(it)) },
                onFailure = { onIntent(SearchIntent.SearchFailed(it)) },
            )
        }
    }

    /** A card that just entered [CityCardUi.Loading] is the one and only trigger for a fetch. */
    private fun fetchForecast(state: SearchUiState, cityId: Long) {
        val card = state.cardOrNull(cityId)
        if (card !is CityCardUi.Loading) return
        viewModelScope.launch {
            getCityForecast(card.city).fold(
                onSuccess = { onIntent(SearchIntent.ForecastLoaded(cityId, it)) },
                onFailure = { onIntent(SearchIntent.ForecastFailed(cityId, it)) },
            )
        }
    }

    private fun loadedCard(city: City, forecast: CityForecast): CityCardUi.Loaded {
        val current = forecast.current
        return CityCardUi.Loaded(
            city = city,
            flagUrl = city.countryCode?.let(flagUrls::flagUrl),
            subtitle = listOfNotNull(city.admin1, city.country).joinToString(SUBTITLE_SEPARATOR),
            temperature = text.temperature(current.temperature),
            conditionText = text.condition(current.condition),
            highLow = forecast.daily.firstOrNull()
                ?.let { text.highLow(high = it.maxTemperature, low = it.minTemperature) }
                .orEmpty(),
            backgroundRes = drawables.background(current.condition, current.isDay),
            days = forecast.daily.mapIndexed(::dayCell),
        )
    }

    private fun loadingCard(city: City): CityCardUi.Loading {
        return CityCardUi.Loading(
            city = city,
            flagUrl = city.countryCode?.let(flagUrls::flagUrl),
            subtitle = listOfNotNull(city.admin1, city.country).joinToString(SUBTITLE_SEPARATOR),
            backgroundRes = drawables.background(WeatherCondition.UNKNOWN, isDay = true)
        )
    }

    private fun failedCard(city: City, errorMessage: String): CityCardUi.Failed {
        return CityCardUi.Failed(
            city = city,
            flagUrl = city.countryCode?.let(flagUrls::flagUrl),
            subtitle = listOfNotNull(city.admin1, city.country).joinToString(SUBTITLE_SEPARATOR),
            backgroundRes = drawables.background(WeatherCondition.UNKNOWN, isDay = true),
            message = errorMessage,
        )
    }

    private fun notRequestCard(city: City): CityCardUi.NotRequested {
        return CityCardUi.NotRequested(
            city = city,
            flagUrl = city.countryCode?.let(flagUrls::flagUrl),
            subtitle = listOfNotNull(city.admin1, city.country).joinToString(SUBTITLE_SEPARATOR),
            backgroundRes = drawables.background(WeatherCondition.UNKNOWN, isDay = true),
        )
    }

    /**
     * Index 0 is the city's own today: with `timezone=auto` the provider's first day already is.
     * A daily entry carries no is-day of its own, so it wears the daytime icon.
     */
    private fun dayCell(index: Int, day: DailyForecast) = DayCellUi(
        label = if (index == 0) text.today else dateFormatter.weekdayShort(day.date),
        iconRes = drawables.icon(day.condition, isDay = true),
        high = text.temperature(day.maxTemperature),
        low = text.temperature(day.minTemperature),
    )
}

/** Internal rather than private so the ViewModel's tests read a card the same way it does. */
internal fun SearchUiState.cardOrNull(cityId: Long): CityCardUi? =
    (results as? SearchResults.Loaded)?.cards?.firstOrNull { it.city.id == cityId }

/**
 * A [transform] that hands the card back unchanged leaves the whole state equal, which the reducer
 * contract already treats as "ignore this intent".
 */
private fun SearchUiState.replaceCard(
    cityId: Long,
    transform: (CityCardUi) -> CityCardUi,
): SearchUiState {
    val loaded = results as? SearchResults.Loaded ?: return this
    val cards = loaded.cards.map { if (it.city.id == cityId) transform(it) else it }
    return copy(results = SearchResults.Loaded(cards))
}
