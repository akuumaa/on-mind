package com.onmind.app.core

import com.onmind.app.feature.sample.SampleModule
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AppContainerIntegrationTest {

    @Test
    fun initializeRegistersSampleModuleAndSupportsFullLifecycleWithDataRetention() = runTest {
        val container = AppContainer()

        // Calling initialize twice is idempotent
        container.initialize()
        container.initialize()

        val registered = container.moduleRegistry.getModule(SampleModule.MODULE_ID)
        val sampleModule = assertIs<SampleModule>(registered)

        // Add-on module starts disabled by default
        assertEquals(listOf(SampleModule.EVENT_REGISTER), sampleModule.lifecycleHistory)
        assertTrue(container.moduleRegistry.enabledModules.value.isEmpty())

        // Enable module and store data in its isolated key-value store
        assertTrue(container.moduleRegistry.setEnabled(SampleModule.MODULE_ID, true))
        val store = container.coreServices.storage.keyValueStore(SampleModule.MODULE_ID)
        store.putInt("counter", 42)

        // Disable and re-enable -> stored data must remain intact (F09)
        assertTrue(container.moduleRegistry.setEnabled(SampleModule.MODULE_ID, false))
        assertTrue(container.moduleRegistry.setEnabled(SampleModule.MODULE_ID, true))

        assertEquals(42, store.getInt("counter", defaultValue = 0))
        assertEquals(
            listOf(
                SampleModule.EVENT_REGISTER,
                SampleModule.EVENT_ENABLE,
                SampleModule.EVENT_DISABLE,
                SampleModule.EVENT_ENABLE
            ),
            sampleModule.lifecycleHistory
        )
    }
}
