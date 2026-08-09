package com.interview.weatherforecast.core.data.network

import com.interview.weatherforecast.core.data.network.dto.ForecastResponse
import retrofit2.http.GET
import retrofit2.http.Query

internal interface WeatherApi {
    /** `hourly` and `forecastHours` are null for the search cards; Retrofit drops null queries. */
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String,
        @Query("daily") daily: String,
        @Query("timezone") timezone: String,
        @Query("forecast_days") forecastDays: Int,
        @Query("hourly") hourly: String?,
        @Query("forecast_hours") forecastHours: Int?,
    ): ForecastResponse
}
