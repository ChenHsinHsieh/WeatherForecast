package com.interview.weatherforecast.feature.detail

import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider

internal const val DAY_ICON = 1
internal const val NIGHT_ICON = -1

/**
 * The real implementation answers with `R` ids, which say nothing a state-machine test can use.
 * Only the icon separates day from night, because only the icon is asserted on.
 */
internal class FakeWeatherDrawableProvider : WeatherDrawableProvider {
    override fun icon(condition: WeatherCondition, isDay: Boolean) =
        if (isDay) DAY_ICON else NIGHT_ICON

    override fun background(condition: WeatherCondition, isDay: Boolean) = 2
    override fun animation(condition: WeatherCondition, isDay: Boolean) = 3
}

internal class FakeFlagUrlProvider : FlagUrlProvider {
    override fun flagUrl(countryCode: String) = "flag/$countryCode"
}
