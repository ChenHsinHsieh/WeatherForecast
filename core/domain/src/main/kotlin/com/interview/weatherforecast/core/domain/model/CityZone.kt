package com.interview.weatherforecast.core.domain.model

/**
 * The zone name displays hours and weekdays; the offset converts local timestamps into instants.
 * A range crossing a daylight-saving change keeps the one offset the provider labelled it with.
 */
data class CityZone(val zoneId: String, val offsetSeconds: Int)
