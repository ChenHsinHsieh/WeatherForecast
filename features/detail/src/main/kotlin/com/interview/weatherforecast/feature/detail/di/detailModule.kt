package com.interview.weatherforecast.feature.detail.di

import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.feature.detail.DetailViewModel
import com.interview.weatherforecast.feature.detail.text.DetailTextProvider
import com.interview.weatherforecast.feature.detail.text.DetailTextProviderImpl
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val detailModule = module {
    singleOf(::DetailTextProviderImpl) bind DetailTextProvider::class

    // The `City` comes from the NavHost through `parametersOf`, not from a `SavedStateHandle`.
    viewModel { params ->
        DetailViewModel(
            city = params.get<City>(),
            getDetailedForecast = get(),
            text = get(),
            drawables = get(),
            dateFormatter = get(),
            flagUrls = get(),
        )
    }
}
