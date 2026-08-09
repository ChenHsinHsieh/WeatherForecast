package com.interview.weatherforecast.core.common.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Minimal hand-rolled MVI contracts (no external framework).
 *
 * - [FsmIntent] — everything that drives the state machine (user actions **and** the
 *   results of side effects fed back in).
 * - [FsmState] — the single source of truth. Plain immutable data; it holds **no**
 *   transition logic (that lives in one centralized reducer — see [FsmViewModel.reduce]).
 * - [FsmEffect] — one-shot events (Snackbar, navigation) delivered through a `Channel`.
 */
interface FsmIntent

interface FsmEffect

/** Marker for a UI state. States are pure data — transitions belong to the reducer. */
interface FsmState

/**
 * Base ViewModel for the hand-rolled MVI architecture, using a **centralized reducer**:
 * all transition logic lives in one pure [reduce] function.
 *
 * - holds the current [state] as a [StateFlow];
 * - exposes one-shot [effect]s through a `Channel` (buffered, ordered, never dropped);
 * - runs the pure [reduce] on every [onIntent].
 *
 * Subclasses implement [reduce] (pure state transitions) and put **only** side effects
 * (network, navigation, [emitEffect]) in [onTransition].
 */
abstract class FsmViewModel<State : FsmState, Effect : FsmEffect, Intent : FsmIntent>(
    initialState: State,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _effect = Channel<Effect>(Channel.BUFFERED)
    val effect: Flow<Effect> = _effect.receiveAsFlow()

    /**
     * Feed an [intent] through the reducer. [reduce] runs synchronously (cheap pure
     * function), so UI-driven state updates instantly. If the reducer returns the current
     * state unchanged, the intent is a no-op: neither the state nor [onTransition] fire.
     */
    fun onIntent(intent: Intent) {
        val current = _state.value
        val next = reduce(current, intent)
        if (next == current) return
        _state.value = next
        onTransition(from = current, to = next, intent = intent)
    }

    /** The single, centralized, **pure** reducer. Never perform side effects here. */
    protected abstract fun reduce(currentState: State, intent: Intent): State

    /** Hook after an accepted transition. Launch async work + [emitEffect] here. */
    protected open fun onTransition(from: State, to: State, intent: Intent) = Unit

    protected suspend fun emitEffect(effect: Effect) {
        _effect.send(effect)
    }
}
