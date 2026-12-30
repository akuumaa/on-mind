package com.onmind.app.core.api.event

import kotlinx.coroutines.flow.SharedFlow

/**
 * Publish-subscribe event bus exposed via [com.onmind.app.core.api.CoreServices] (NF10).
 *
 * Core modules publish [CoreEvent]s without knowing which add-ons are listening;
 * add-on modules collect [events] while enabled and cancel collection in `onDisable()`.
 */
interface CoreEventBus {
    /** Hot stream of one-shot domain events. */
    val events: SharedFlow<CoreEvent>

    /** Broadcasts [event] to all active subscribers. */
    suspend fun publish(event: CoreEvent)
}
