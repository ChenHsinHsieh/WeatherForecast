package com.interview.weatherforecast.core.common.di

import com.interview.weatherforecast.core.common.datetime.DateFormatter
import com.interview.weatherforecast.core.common.datetime.DateFormatterImpl
import com.interview.weatherforecast.core.common.dispatcher.AppDispatchers
import com.interview.weatherforecast.core.common.dispatcher.AppDispatchersImpl
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val commonModule = module {
    singleOf(::AppDispatchersImpl) bind AppDispatchers::class
    singleOf(::DateFormatterImpl) bind DateFormatter::class
}
