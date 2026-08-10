package com.interview.weatherforecast.feature.detail

import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider

/** The real implementation answers with `R` ids, which say nothing a state-machine test can use. */
internal class FakeWeatherDrawableProvider : WeatherDrawableProvider {
    override fun icon(condition: WeatherCondition, isDay: Boolean) = 1
    override fun background(condition: WeatherCondition, isDay: Boolean) = 2
    override fun animation(condition: WeatherCondition, isDay: Boolean) = 3
}

internal class FakeFlagUrlProvider : FlagUrlProvider {
    override fun flagUrl(countryCode: String) = "flag/$countryCode"
}
