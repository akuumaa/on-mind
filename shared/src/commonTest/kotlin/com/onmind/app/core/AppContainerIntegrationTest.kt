package com.onmind.app.core

import com.onmind.app.core.api.event.CoreEvent
import com.onmind.app.core.config.InMemoryModuleConfigRepository
import com.onmind.app.core.storage.InMemoryModuleStorageProvider
import com.onmind.app.feature.sample.SampleModule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppContainerIntegrationTest {

    @Test
    fun sampleModuleEndToEndLifecycleEventBusAndDataRetention() = runTest {
        val container = AppContainer()

        // Calling initialize twice is idempotent
        container.initialize()
        container.initialize()

        val registered = container.moduleRegistry.getModule(SampleModule.MODULE_ID)
        val sampleModule = assertIs<SampleModule>(registered)

        // Add-on module starts disabled by default
        assertEquals(listOf(SampleModule.EVENT_REGISTER), sampleModule.lifecycleHistory)
        assertTrue(container.moduleRegistry.enabledModules.value.isEmpty())

        // Subscribe to CoreEventBus before enabling and publishing
        val observedEvents = mutableListOf<CoreEvent>()
        val eventJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            container.eventBus.events.collect { observedEvents.add(it) }
        }

        // Enable -> store scoped data & publish event -> disable -> re-enable
        assertTrue(container.moduleRegistry.setEnabled(SampleModule.MODULE_ID, true))
        assertEquals(listOf(SampleModule.MODULE_ID), container.moduleRegistry.moreModules.value.map { it.descriptor.id })

        val store = container.coreServices.storage.keyValueStore(SampleModule.MODULE_ID)
        store.putInt("counter", 42)
        val publishedEvent = CoreEvent.NoteCreated(noteId = 42L, sourceModuleId = SampleModule.MODULE_ID)
        container.coreServices.eventBus.publish(publishedEvent)

        // Disable must preserve stored data (F09) and remove module from active lists
        assertTrue(container.moduleRegistry.setEnabled(SampleModule.MODULE_ID, false))
        assertTrue(container.moduleRegistry.enabledModules.value.isEmpty())
        assertTrue(container.moduleRegistry.moreModules.value.isEmpty())

        // Re-enable -> data and lifecycle intact
        assertTrue(container.moduleRegistry.setEnabled(SampleModule.MODULE_ID, true))
        assertEquals(42, store.getInt("counter", defaultValue = 0))
        assertEquals(listOf<CoreEvent>(publishedEvent), observedEvents)
        assertEquals(
            listOf(
                SampleModule.EVENT_REGISTER,
                SampleModule.EVENT_ENABLE,
                SampleModule.EVENT_DISABLE,
                SampleModule.EVENT_ENABLE
            ),
            sampleModule.lifecycleHistory
        )

        eventJob.cancel()
    }

    @Test
    fun sampleModuleStateAndFavoriteRestoredAcrossSimulatedAppRestart() = runTest {
        val sharedConfigRepo = InMemoryModuleConfigRepository()
        val sharedStorage = InMemoryModuleStorageProvider()

        // First app session: enable, favorite, and persist data
        val firstSession = AppContainer(
            storageProvider = sharedStorage,
            configRepository = sharedConfigRepo
        )
        firstSession.initialize()
        assertTrue(firstSession.moduleRegistry.setEnabled(SampleModule.MODULE_ID, true))
        assertTrue(firstSession.moduleRegistry.setFavorite(SampleModule.MODULE_ID, true))
        firstSession.coreServices.storage.keyValueStore(SampleModule.MODULE_ID).putInt("counter", 7)

        // Second app session (simulated cold restart with fresh module instances)
        val secondSession = AppContainer(
            storageProvider = sharedStorage,
            configRepository = sharedConfigRepo
        )
        secondSession.initialize()

        val restoredModule = assertIs<SampleModule>(
            secondSession.moduleRegistry.getModule(SampleModule.MODULE_ID)
        )
        assertEquals(
            listOf(SampleModule.EVENT_REGISTER, SampleModule.EVENT_ENABLE),
            restoredModule.lifecycleHistory
        )
        assertEquals(
            listOf(SampleModule.MODULE_ID),
            secondSession.moduleRegistry.favoriteModules.value.map { it.descriptor.id }
        )
        assertEquals(
            7,
            secondSession.coreServices.storage.keyValueStore(SampleModule.MODULE_ID).getInt("counter")
        )
    }
}
