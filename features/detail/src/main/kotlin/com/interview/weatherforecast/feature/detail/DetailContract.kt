package com.interview.weatherforecast.feature.detail

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.runtime.Immutable
import com.interview.weatherforecast.core.common.mvi.FsmIntent
import com.interview.weatherforecast.core.common.mvi.FsmState
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.DetailedForecast

/**
 * There is no `DetailEffect`: back navigation leaves through the screen's `onBack` callback, and an
 * empty sealed type would only be there for symmetry. The ViewModel names `FsmEffect` instead.
 */
@Immutable
data class DetailUiState(
    val city: City,
    /** "Tokyo". */
    val title: String,
    /** "Tokyo, Japan". */
    val subtitle: String,
    val flagUrl: String?,
    val content: DetailContent,
) : FsmState

/** The header above it renders from the navigation argument, so it never waits on any of this. */
sealed interface DetailContent {

    data object Init : DetailContent

    data object Loading : DetailContent

    data class Failed(val message: String) : DetailContent

    @Immutable
    data class Content(
        /** "31°". */
        val temperature: String,
        /** "Partly cloudy". */
        val conditionText: String,
        /** "H:31° L:23°". */
        val highLow: String,
        @RawRes val heroAnimationRes: Int,
        /** Twenty-four entries. */
        val hours: List<HourCellUi>,
        /** Seven entries. */
        val days: List<DayRowUi>,
    ) : DetailContent
}

@Immutable
data class HourCellUi(
    /** "15:00". */
    val label: String,
    @DrawableRes val iconRes: Int,
    /** "31°". */
    val temperature: String,
)

@Immutable
data class DayRowUi(
    /** "Today" / "Mon". */
    val label: String,
    @DrawableRes val iconRes: Int,
    /** "23°". */
    val low: String,
    /** "31°". */
    val high: String,
)

sealed interface DetailIntent : FsmIntent {

    /**
     * Fired when the screen is entered, which happens again after a configuration change. It is
     * accepted from [DetailContent.Init] alone; from anywhere else the reducer ignores it, so the
     * forecast already on screen survives. [Retry] is the one that reloads from any state.
     */
    data object Load : DetailIntent

    data object Retry : DetailIntent

    // Results fed back as intents.
    data class ForecastLoaded(val forecast: DetailedForecast) : DetailIntent

    data class ForecastFailed(val error: Throwable) : DetailIntent
}
