package com.interview.weatherforecast.core.domain.di

import com.interview.weatherforecast.core.domain.usecase.GetCityForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.GetCurrentLocationForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.GetDetailedForecastUseCase
import com.interview.weatherforecast.core.domain.usecase.SearchCitiesUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(::SearchCitiesUseCase)
    factoryOf(::GetCityForecastUseCase)
    factoryOf(::GetDetailedForecastUseCase)
    factoryOf(::GetCurrentLocationForecastUseCase)
}
