package com.onmind.app.core.event

import com.onmind.app.core.api.event.CoreEvent
import com.onmind.app.core.api.event.CoreEventBus
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Default [CoreEventBus] backed by a buffered [MutableSharedFlow].
 *
 * Uses [BufferOverflow.DROP_OLDEST] with [extraBufferCapacity] so publishing never suspends
 * or blocks callers even when zero subscribers (e.g. Kiri disabled) or slow subscribers exist.
 */
class DefaultCoreEventBus(
    extraBufferCapacity: Int = DEFAULT_EXTRA_BUFFER_CAPACITY
) : CoreEventBus {

    init {
        require(extraBufferCapacity > 0) { "extraBufferCapacity must be positive." }
    }

    private val _events = MutableSharedFlow<CoreEvent>(
        replay = 0,
        extraBufferCapacity = extraBufferCapacity,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    override val events: SharedFlow<CoreEvent> = _events.asSharedFlow()

    override suspend fun publish(event: CoreEvent) {
        _events.tryEmit(event)
    }

    /** Non-suspending convenience wrapper for callers outside a coroutine context. */
    fun tryPublish(event: CoreEvent): Boolean = _events.tryEmit(event)

    companion object {
        const val DEFAULT_EXTRA_BUFFER_CAPACITY: Int = 64
    }
}
