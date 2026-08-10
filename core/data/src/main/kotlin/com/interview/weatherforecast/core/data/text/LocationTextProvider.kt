package com.interview.weatherforecast.core.data.text

/**
 * The one string this module renders. It names the city a failed reverse geocode falls back to, so
 * it is data rather than a feature's copy — `:features:search` owns its own wording for the card.
 */
interface LocationTextProvider {

    /** "Current Location". */
    fun currentLocation(): String
}
