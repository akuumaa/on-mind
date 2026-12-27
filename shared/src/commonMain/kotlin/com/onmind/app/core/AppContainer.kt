package com.onmind.app.core

import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.config.ModuleConfigRepository
import com.onmind.app.core.api.event.CoreEventBus
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.core.api.registry.ModuleRegistry
import com.onmind.app.core.api.storage.ModuleStorageProvider
import com.onmind.app.core.config.InMemoryModuleConfigRepository
import com.onmind.app.core.event.DefaultCoreEventBus
import com.onmind.app.core.registry.DefaultModuleRegistry
import com.onmind.app.core.storage.InMemoryModuleStorageProvider
import com.onmind.app.feature.sample.SampleModule
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Composition Root wiring Core services, persistence repositories, and registered modules
 * in one place (TS-01, NF05).
 *
 * Adding a new bundled feature module requires only adding its entry to [defaultModules]
 * without modifying any existing feature module.
 */
class AppContainer(
    val eventBus: CoreEventBus = DefaultCoreEventBus(),
    val storageProvider: ModuleStorageProvider = InMemoryModuleStorageProvider(),
    val configRepository: ModuleConfigRepository = InMemoryModuleConfigRepository(),
    private val initialModulesFactory: () -> List<OnMindModule> = { defaultModules() }
) {
    val coreServices: CoreServices = DefaultCoreServices(
        eventBus = eventBus,
        storage = storageProvider
    )

    val moduleRegistry: ModuleRegistry = DefaultModuleRegistry(
        coreServices = coreServices,
        configRepository = configRepository
    )

    private val initMutex = Mutex()
    private var initialized: Boolean = false

    /**
     * Registers all initial modules once. Safe to call multiple times (e.g. from Compose
     * `LaunchedEffect`).
     */
    suspend fun initialize() {
        initMutex.withLock {
            if (initialized) return
            initialModulesFactory().forEach { module ->
                moduleRegistry.register(module)
            }
            initialized = true
        }
    }

    companion object {
        fun defaultModules(): List<OnMindModule> = listOf(
            SampleModule()
        )
    }
}
