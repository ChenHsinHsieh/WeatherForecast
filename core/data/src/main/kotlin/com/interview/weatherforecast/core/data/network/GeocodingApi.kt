package com.interview.weatherforecast.core.data.network

import com.interview.weatherforecast.core.data.network.dto.CitySearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

internal interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int,
        @Query("language") language: String,
        @Query("format") format: String,
    ): CitySearchResponse
}
