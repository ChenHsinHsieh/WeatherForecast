package com.interview.weatherforecast.feature.detail

import androidx.lifecycle.viewModelScope
import com.interview.weatherforecast.core.common.datetime.DateFormatter
import com.interview.weatherforecast.core.common.mvi.FsmEffect
import com.interview.weatherforecast.core.common.mvi.FsmViewModel
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.DailyForecast
import com.interview.weatherforecast.core.domain.model.DetailedForecast
import com.interview.weatherforecast.core.domain.model.HourlyForecast
import com.interview.weatherforecast.core.domain.usecase.GetDetailedForecastUseCase
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider
import com.interview.weatherforecast.feature.detail.text.DetailTextProvider
import kotlinx.coroutines.launch

private const val SUBTITLE_SEPARATOR = ", "

/**
 * The `City` arrives through Koin `parametersOf`, which is what lets the header render from the
 * first frame. `FsmEffect` stands in for an effect type this screen does not need.
 */
class DetailViewModel(
    private val city: City,
    private val getDetailedForecast: GetDetailedForecastUseCase,
    private val text: DetailTextProvider,
    private val drawables: WeatherDrawableProvider,
    private val dateFormatter: DateFormatter,
    flagUrls: FlagUrlProvider,
) : FsmViewModel<DetailUiState, FsmEffect, DetailIntent>(
    DetailUiState(
        city = city,
        title = city.name,
        subtitle = listOfNotNull(city.admin1, city.country).joinToString(SUBTITLE_SEPARATOR),
        flagUrl = city.countryCode?.let(flagUrls::flagUrl),
        content = DetailContent.Init,
    ),
) {
    override fun reduce(currentState: DetailUiState, intent: DetailIntent): DetailUiState =
        when (intent) {
            // `Load` is the first load and nothing else: from any other state it returns the state
            // unchanged, which is a free no-op. That is what stops the screen re-fetching when a
            // configuration change composes it again over an already-loaded ViewModel.
            DetailIntent.Load -> if (currentState.content is DetailContent.Init) {
                currentState.copy(content = DetailContent.Loading)
            } else {
                currentState
            }

            // `Retry` reloads from anywhere, but from `Loading` it too is an unchanged state.
            DetailIntent.Retry -> currentState.copy(content = DetailContent.Loading)

            is DetailIntent.ForecastLoaded ->
                currentState.copy(content = content(intent.forecast))

            is DetailIntent.ForecastFailed ->
                currentState.copy(content = DetailContent.Failed(text.errorMessage(intent.error)))
        }

    override fun onTransition(from: DetailUiState, to: DetailUiState, intent: DetailIntent) {
        when (intent) {
            DetailIntent.Load, DetailIntent.Retry -> fetchForecast()
            else -> Unit
        }
    }

    private fun fetchForecast() {
        viewModelScope.launch {
            getDetailedForecast(city).fold(
                onSuccess = { onIntent(DetailIntent.ForecastLoaded(it)) },
                onFailure = { onIntent(DetailIntent.ForecastFailed(it)) },
            )
        }
    }

    private fun content(forecast: DetailedForecast): DetailContent.Content {
        val current = forecast.current
        return DetailContent.Content(
            temperature = text.temperature(current.temperature),
            conditionText = text.condition(current.condition),
            highLow = forecast.daily.firstOrNull()
                ?.let { text.highLow(high = it.maxTemperature, low = it.minTemperature) }
                .orEmpty(),
            heroAnimationRes = drawables.animation(current.condition, current.isDay),
            hours = forecast.hourly.map(::hourCell),
            days = forecast.daily.mapIndexed(::dayRow),
        )
    }

    /**
     * Both the label and the day/night icon come from the response: the timestamp is city-local,
     * and `isDay` is the provider's own answer rather than a window of the clock.
     */
    private fun hourCell(hour: HourlyForecast) = HourCellUi(
        label = dateFormatter.hourLabel(hour.time),
        iconRes = drawables.icon(hour.condition, hour.isDay),
        temperature = text.temperature(hour.temperature),
    )

    /**
     * Index 0 is the city's own today: with `timezone=auto` the provider's first day already is.
     * A daily entry carries no is-day of its own, so it wears the daytime icon.
     */
    private fun dayRow(index: Int, day: DailyForecast) = DayRowUi(
        label = if (index == 0) text.today else dateFormatter.weekdayShort(day.date),
        iconRes = drawables.icon(day.condition, isDay = true),
        low = text.temperature(day.minTemperature),
        high = text.temperature(day.maxTemperature),
    )
}
