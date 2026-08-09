package com.interview.weatherforecast.core.common.dispatcher

import kotlinx.coroutines.CoroutineDispatcher

/** Injected rather than referenced directly so that tests can substitute a single test scheduler. */
interface AppDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}
