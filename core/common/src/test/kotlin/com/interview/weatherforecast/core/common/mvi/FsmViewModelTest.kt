package com.interview.weatherforecast.core.common.mvi

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FsmViewModelTest {

    @Test
    fun `an accepted intent updates the state and reports the transition`() {
        val viewModel = CounterViewModel()

        viewModel.onIntent(CounterIntent.Increment)

        assertEquals(CounterState(1), viewModel.state.value)
        assertEquals(listOf(CounterState(0) to CounterState(1)), viewModel.transitions)
    }

    @Test
    fun `an intent the reducer answers with the current state is a no-op`() {
        val viewModel = CounterViewModel()

        viewModel.onIntent(CounterIntent.Ignored)

        assertEquals(CounterState(0), viewModel.state.value)
        assertEquals(emptyList<Pair<CounterState, CounterState>>(), viewModel.transitions)
    }

    @Test
    fun `effects arrive in the order they were emitted`() = runBlocking {
        val viewModel = CounterViewModel()

        viewModel.announce(1)
        viewModel.announce(2)

        assertEquals(listOf(Announced(1), Announced(2)), viewModel.effect.take(2).toList())
    }
}

private data class CounterState(val count: Int) : FsmState

private sealed interface CounterIntent : FsmIntent {
    data object Increment : CounterIntent
    data object Ignored : CounterIntent
}

private data class Announced(val count: Int) : FsmEffect

private class CounterViewModel :
    FsmViewModel<CounterState, Announced, CounterIntent>(CounterState(count = 0)) {

    val transitions = mutableListOf<Pair<CounterState, CounterState>>()

    suspend fun announce(count: Int) = emitEffect(Announced(count))

    override fun reduce(currentState: CounterState, intent: CounterIntent): CounterState =
        when (intent) {
            CounterIntent.Increment -> currentState.copy(count = currentState.count + 1)
            CounterIntent.Ignored -> currentState
        }

    override fun onTransition(from: CounterState, to: CounterState, intent: CounterIntent) {
        transitions += from to to
    }
}
