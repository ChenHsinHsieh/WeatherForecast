package com.interview.weatherforecast.core.ui.di

import com.interview.weatherforecast.core.ui.provider.FlagUrlProvider
import com.interview.weatherforecast.core.ui.provider.FlagUrlProviderImpl
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProvider
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProviderImpl
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val uiModule = module {
    singleOf(::WeatherDrawableProviderImpl) bind WeatherDrawableProvider::class
    singleOf(::FlagUrlProviderImpl) bind FlagUrlProvider::class
}
