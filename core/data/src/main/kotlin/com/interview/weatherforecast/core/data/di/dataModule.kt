package com.interview.weatherforecast.core.data.di

import com.google.android.gms.location.LocationServices
import com.interview.weatherforecast.core.data.location.LocationProviderImpl
import com.interview.weatherforecast.core.data.location.ReverseGeocoderImpl
import com.interview.weatherforecast.core.data.mapper.CityMapper
import com.interview.weatherforecast.core.data.mapper.CityMapperImpl
import com.interview.weatherforecast.core.data.mapper.ForecastMapper
import com.interview.weatherforecast.core.data.mapper.ForecastMapperImpl
import com.interview.weatherforecast.core.data.mapper.WeatherCodeMapper
import com.interview.weatherforecast.core.data.mapper.WeatherCodeMapperImpl
import com.interview.weatherforecast.core.data.network.GeocodingApi
import com.interview.weatherforecast.core.data.network.WeatherApi
import com.interview.weatherforecast.core.data.network.networkJson
import com.interview.weatherforecast.core.data.repository.CityRepositoryImpl
import com.interview.weatherforecast.core.data.repository.WeatherRepositoryImpl
import com.interview.weatherforecast.core.data.text.LocationTextProvider
import com.interview.weatherforecast.core.data.text.LocationTextProviderImpl
import com.interview.weatherforecast.core.domain.repository.CityRepository
import com.interview.weatherforecast.core.domain.repository.LocationProvider
import com.interview.weatherforecast.core.domain.repository.ReverseGeocoder
import com.interview.weatherforecast.core.domain.repository.WeatherRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private const val WEATHER_HOST = "api.open-meteo.com"
private const val GEOCODING_HOST = "geocoding-api.open-meteo.com"

private val weatherRetrofit = named(WEATHER_HOST)
private val geocodingRetrofit = named(GEOCODING_HOST)

val dataModule = module {
    single { OkHttpClient.Builder().build() }
    single { networkJson() }

    // Two hosts, one client.
    single(weatherRetrofit) { retrofit(WEATHER_HOST, get(), get()) }
    single(geocodingRetrofit) { retrofit(GEOCODING_HOST, get(), get()) }

    single { get<Retrofit>(weatherRetrofit).create(WeatherApi::class.java) }
    single { get<Retrofit>(geocodingRetrofit).create(GeocodingApi::class.java) }

    singleOf(::WeatherCodeMapperImpl) bind WeatherCodeMapper::class
    singleOf(::ForecastMapperImpl) bind ForecastMapper::class
    singleOf(::CityMapperImpl) bind CityMapper::class

    singleOf(::WeatherRepositoryImpl) bind WeatherRepository::class
    singleOf(::CityRepositoryImpl) bind CityRepository::class

    single { LocationServices.getFusedLocationProviderClient(androidContext()) }
    single { LocationServices.getSettingsClient(androidContext()) }
    singleOf(::LocationTextProviderImpl) bind LocationTextProvider::class
    singleOf(::LocationProviderImpl) bind LocationProvider::class
    singleOf(::ReverseGeocoderImpl) bind ReverseGeocoder::class
}

private fun retrofit(host: String, client: OkHttpClient, json: Json): Retrofit =
    Retrofit.Builder()
        .baseUrl("https://$host/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
