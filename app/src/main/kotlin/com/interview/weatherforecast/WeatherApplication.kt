package com.interview.weatherforecast

import android.app.Application
import com.interview.weatherforecast.core.common.di.commonModule
import com.interview.weatherforecast.core.data.di.dataModule
import com.interview.weatherforecast.core.domain.di.domainModule
import com.interview.weatherforecast.core.ui.di.uiModule
import com.interview.weatherforecast.feature.detail.di.detailModule
import com.interview.weatherforecast.feature.search.di.searchModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/**
 * The one place every module's Koin definitions meet: `:core:data` is visible here and nowhere else,
 * which is what keeps the features from reaching past their repository interfaces.
 */
class WeatherApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@WeatherApplication)
            modules(
                commonModule,
                uiModule,
                domainModule,
                dataModule,
                searchModule,
                detailModule,
            )
        }
    }
}
