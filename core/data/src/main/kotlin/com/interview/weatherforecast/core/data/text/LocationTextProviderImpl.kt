package com.interview.weatherforecast.core.data.text

import android.content.Context
import com.interview.weatherforecast.core.data.R

/** Reads through a call rather than caching, so a locale change is picked up. */
internal class LocationTextProviderImpl(private val context: Context) : LocationTextProvider {

    override fun currentLocation(): String = context.getString(R.string.location_current_location)
}
