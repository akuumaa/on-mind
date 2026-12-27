package com.onmind.app.feature.sample.internal

import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.event.CoreEvent
import com.onmind.app.feature.sample.SampleModule

/**
 * Internal state controller demonstrating scoped key-value persistence and CoreEventBus
 * publishing exclusively through [CoreServices] (NF10).
 */
internal class SampleStateStore {

    suspend fun readCounter(core: CoreServices): Int =
        core.storage.keyValueStore(SampleModule.MODULE_ID).getInt(COUNTER_KEY, defaultValue = 0)

    suspend fun incrementAndPublish(core: CoreServices): Int {
        val store = core.storage.keyValueStore(SampleModule.MODULE_ID)
        val nextValue = store.getInt(COUNTER_KEY, defaultValue = 0) + 1
        store.putInt(COUNTER_KEY, nextValue)
        core.eventBus.publish(
            CoreEvent.NoteCreated(
                noteId = nextValue.toLong(),
                sourceModuleId = SampleModule.MODULE_ID
            )
        )
        return nextValue
    }

    companion object {
        const val COUNTER_KEY: String = "counter"
    }
}
