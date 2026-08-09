package com.interview.weatherforecast.feature.search

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.interview.weatherforecast.core.common.mvi.FsmEffect
import com.interview.weatherforecast.core.common.mvi.FsmIntent
import com.interview.weatherforecast.core.common.mvi.FsmState
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.CityForecast

@Immutable
data class SearchUiState(
    val query: String = "",
    val currentLocation: CurrentLocationUi = CurrentLocationUi.Idle,
    val results: SearchResults = SearchResults.Idle,
) : FsmState

@Immutable
sealed interface SearchResults {

    /** Nothing searched yet. */
    data object Idle : SearchResults

    data object Searching : SearchResults

    /** Searched, no matches. */
    data object Empty : SearchResults

    data class Failed(val message: String) : SearchResults

    data class Loaded(val cards: List<CityCardUi>) : SearchResults
}

/**
 * A card starts at [NotRequested] and only leaves it when it enters the viewport. That first step
 * is what deduplicates the fetch: any other state answers `CardBecameVisible` with a no-op.
 */
sealed interface CityCardUi {

    val city: City
    val flagUrl: String?
    /** "Tokyo, Japan". */
    val subtitle: String
    val backgroundRes: Int

    data class NotRequested(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
    ) : CityCardUi

    data class Loading(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
    ) : CityCardUi

    data class Failed(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
        val message: String
    ) : CityCardUi

    @Immutable
    data class Loaded(
        override val city: City,
        override val flagUrl: String?,
        override val subtitle: String,
        override val backgroundRes: Int,
        /** "31°". */
        val temperature: String,
        /** "Partly cloudy". */
        val conditionText: String,
        /** "H:31° L:23°". */
        val highLow: String,
        /** Seven entries. */
        val days: List<DayCellUi>,
    ) : CityCardUi
}

@Immutable
data class DayCellUi(
    /** "Today" / "Mon". */
    val label: String,
    @DrawableRes val iconRes: Int,
    /** "31°". */
    val high: String,
    /** "23°". */
    val low: String,
)

sealed interface CurrentLocationUi {

    /** Initial, unloaded and greyed out. Nothing is fetched until the card is tapped. */
    data object Idle : CurrentLocationUi

    data object RequestingPermission : CurrentLocationUi

    /** Shows an "open settings" prompt. */
    data object PermanentlyDenied : CurrentLocationUi

    data object Locating : CurrentLocationUi

    data class Failed(val message: String) : CurrentLocationUi

    @Immutable
    data class Loaded(val city: City, val card: CityCardUi.Loaded) : CurrentLocationUi
}

sealed interface SearchIntent : FsmIntent {

    // User actions.
    data class QueryChanged(val query: String) : SearchIntent

    data class CardBecameVisible(val cityId: Long) : SearchIntent

    /** Retry, for `Failed` cards only. */
    data class CardClicked(val cityId: Long) : SearchIntent

    data object CurrentLocationClicked : SearchIntent

    // Reported back by the UI.
    data class PermissionResult(
        val granted: Boolean,
        val permanentlyDenied: Boolean,
    ) : SearchIntent

    // Results fed back as intents.
    data class SearchSucceeded(val cities: List<City>) : SearchIntent

    data class SearchFailed(val error: Throwable) : SearchIntent

    data class ForecastLoaded(val cityId: Long, val forecast: CityForecast) : SearchIntent

    data class ForecastFailed(val cityId: Long, val error: Throwable) : SearchIntent

    data class CurrentLocationLoaded(val city: City, val forecast: CityForecast) : SearchIntent

    data class CurrentLocationFailed(val error: Throwable) : SearchIntent
}

/**
 * Navigation is deliberately absent: it travels through the screen's `onCityClick` callback, because
 * routing it through an effect would need an artificial state transition to fire `onTransition`.
 */
sealed interface SearchEffect : FsmEffect {

    data object RequestLocationPermission : SearchEffect

    data object OpenAppSettings : SearchEffect
}
