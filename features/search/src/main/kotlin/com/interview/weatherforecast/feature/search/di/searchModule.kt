package com.interview.weatherforecast.feature.search.di

import com.interview.weatherforecast.feature.search.SearchViewModel
import com.interview.weatherforecast.feature.search.text.SearchTextProvider
import com.interview.weatherforecast.feature.search.text.SearchTextProviderImpl
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val searchModule = module {
    singleOf(::SearchTextProviderImpl) bind SearchTextProvider::class
    viewModelOf(::SearchViewModel)
}
