package com.interview.weatherforecast.core.ui.provider

/** Builds the remote flag image URL for an ISO 3166-1 alpha-2 country code. */
interface FlagUrlProvider {
    fun flagUrl(countryCode: String): String
}
