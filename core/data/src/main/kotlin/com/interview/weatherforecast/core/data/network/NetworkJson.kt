package com.interview.weatherforecast.core.data.network

import kotlinx.serialization.json.Json

/** The provider adds fields; unknown keys are ignored rather than fatal. */
internal fun networkJson(): Json = Json { ignoreUnknownKeys = true }
