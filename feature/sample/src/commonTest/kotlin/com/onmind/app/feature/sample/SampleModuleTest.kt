package com.onmind.app.feature.sample

import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.event.CoreEvent
import com.onmind.app.core.api.event.CoreEventBus
import com.onmind.app.core.api.storage.ModuleKeyValueStore
import com.onmind.app.core.api.storage.ModuleStorageProvider
import com.onmind.app.feature.sample.internal.SampleStateStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class SampleModuleTest {

    @Test
    fun tracksLifecycleAndRetainsCounterAcrossDisable() = runTest {
        val core = FakeCoreServices()
        val module = SampleModule()
        val stateStore = SampleStateStore()
        val received = mutableListOf<CoreEvent>()

        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            core.eventBus.events.collect { received.add(it) }
        }

        assertNotNull(module.dashboardWidget)
        module.onRegister(core)
        module.onEnable(core)

        assertEquals(0, stateStore.readCounter(core))
        assertEquals(1, stateStore.incrementAndPublish(core))
        assertEquals(2, stateStore.incrementAndPublish(core))

        // Disable must NOT delete persisted counter data (F09)
        module.onDisable()
        module.onEnable(core)

        assertEquals(2, stateStore.readCounter(core))
        assertEquals(
            listOf(
                SampleModule.EVENT_REGISTER,
                SampleModule.EVENT_ENABLE,
                SampleModule.EVENT_DISABLE,
                SampleModule.EVENT_ENABLE
            ),
            module.lifecycleHistory
        )
        assertEquals(
            listOf<CoreEvent>(
                CoreEvent.NoteCreated(noteId = 1L, sourceModuleId = SampleModule.MODULE_ID),
                CoreEvent.NoteCreated(noteId = 2L, sourceModuleId = SampleModule.MODULE_ID)
            ),
            received
        )

        collectorJob.cancel()
    }

    private class FakeCoreServices : CoreServices {
        override val eventBus: CoreEventBus = object : CoreEventBus {
            private val _events = MutableSharedFlow<CoreEvent>(
                replay = 0,
                extraBufferCapacity = 16,
                onBufferOverflow = BufferOverflow.DROP_OLDEST
            )
            override val events: SharedFlow<CoreEvent> = _events.asSharedFlow()
            override suspend fun publish(event: CoreEvent) {
                _events.tryEmit(event)
            }
        }

        private val kvStores = mutableMapOf<String, FakeKeyValueStore>()

        override val storage: ModuleStorageProvider = object : ModuleStorageProvider {
            override fun databasePathFor(moduleId: String): String = "fake/${databaseNameFor(moduleId)}"
            override fun keyValueStore(moduleId: String): ModuleKeyValueStore =
                kvStores.getOrPut(moduleId) { FakeKeyValueStore() }

            override suspend fun storageSizeBytes(moduleId: String): Long = 0L
        }
    }

    private class FakeKeyValueStore : ModuleKeyValueStore {
        private val map = mutableMapOf<String, String>()
        override suspend fun getString(key: String): String? = map[key]
        override suspend fun putString(key: String, value: String) {
            map[key] = value
        }

        override suspend fun getBoolean(key: String, defaultValue: Boolean): Boolean =
            map[key]?.toBooleanStrictOrNull() ?: defaultValue

        override suspend fun putBoolean(key: String, value: Boolean) {
            map[key] = value.toString()
        }

        override suspend fun getInt(key: String, defaultValue: Int): Int =
            map[key]?.toIntOrNull() ?: defaultValue

        override suspend fun putInt(key: String, value: Int) {
            map[key] = value.toString()
        }

        override suspend fun getLong(key: String, defaultValue: Long): Long =
            map[key]?.toLongOrNull() ?: defaultValue

        override suspend fun putLong(key: String, value: Long) {
            map[key] = value.toString()
        }

        override suspend fun remove(key: String) {
            map.remove(key)
        }

        override suspend fun clear() {
            map.clear()
        }
    }
}
