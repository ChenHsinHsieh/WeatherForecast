package com.interview.weatherforecast.navigation

import com.interview.weatherforecast.core.domain.model.City
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {

    @Serializable
    data object SearchRoute : AppRoute

    @Serializable
    data class DetailRoute(
        val cityId: Long,
        val name: String,
        val admin1: String?,
        val country: String?,
        val countryCode: String?,
        val latitude: Double,
        val longitude: Double,
    ) : AppRoute
}

// `City` is a domain type and cannot know about routes, so that direction has to be an extension.
// The inverse matches it, which leaves `AppRoute` a navigation contract and nothing else.
fun City.toDetailRoute(): AppRoute.DetailRoute = AppRoute.DetailRoute(
    cityId = id,
    name = name,
    admin1 = admin1,
    country = country,
    countryCode = countryCode,
    latitude = latitude,
    longitude = longitude,
)

fun AppRoute.DetailRoute.toCity(): City = City(
    id = cityId,
    name = name,
    admin1 = admin1,
    country = country,
    countryCode = countryCode,
    latitude = latitude,
    longitude = longitude,
)
