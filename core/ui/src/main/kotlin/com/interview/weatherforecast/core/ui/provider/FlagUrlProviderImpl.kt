package com.interview.weatherforecast.core.ui.provider

class FlagUrlProviderImpl : FlagUrlProvider {

    override fun flagUrl(countryCode: String): String =
        "https://flagcdn.com/w40/${countryCode.lowercase()}.png"
}
