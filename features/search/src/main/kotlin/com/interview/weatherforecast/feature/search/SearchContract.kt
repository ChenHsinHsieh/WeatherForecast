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
    // Blank because no `SearchTextProvider` reaches a default argument. `SearchViewModel` builds its
    // initial state with the real wording, the way `DetailViewModel` builds its header.
    val currentLocationUi: CurrentLocationUi = CurrentLocationUi.Init(title = ""),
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

    val title: String

    /**
     * Entered, nothing asked for yet. Distinct from [Idle] so that the reducer can let entering
     * the screen leave this state and no other — see [SearchIntent.CurrentLocationEntered].
     *
     * Nothing ever transitions back here, but the card stays here for as long as the permission is
     * missing: the screen only sends [SearchIntent.CurrentLocationEntered] when it is already held.
     * That is why this carries a title of its own rather than being an object with a blank one —
     * on a launch without the permission it is the state the user actually reads.
     */
    data class Init(override val title: String) : CurrentLocationUi

    /** Asked once and declined. Unloaded and greyed out; a tap re-enters the flow. */
    data class Idle(override val title: String) : CurrentLocationUi

    data class RequestingPermission(override val title: String) : CurrentLocationUi

    /** Shows an "open settings" prompt. */
    data class PermanentlyDenied(override val title: String, val message: String) : CurrentLocationUi

    data class Locating(override val title: String) : CurrentLocationUi

    data class Failed(override val title: String, val message: String) : CurrentLocationUi

    @Immutable
    data class Loaded(override val title: String, val city: City, val card: CityCardUi.Loaded) : CurrentLocationUi
}

sealed interface SearchIntent : FsmIntent {

    // User actions.
    data class QueryChanged(val query: String) : SearchIntent

    data class CardBecameVisible(val cityId: Long) : SearchIntent

    /** Retry, for `Failed` cards only. */
    data class CardClicked(val cityId: Long) : SearchIntent

    data object CurrentLocationClicked : SearchIntent

    /**
     * The screen was entered. Fired on every entry — a first launch, a rotation, a return from
     * Detail — and reduced only from [CurrentLocationUi.Init], so only the first one counts.
     */
    data object CurrentLocationEntered : SearchIntent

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
