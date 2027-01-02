package com.onmind.app.core

import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.config.ModuleConfigRepository
import com.onmind.app.core.api.event.CoreEventBus
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.core.api.registry.ModuleRegistry
import com.onmind.app.core.api.storage.ModuleStorageProvider
import com.onmind.app.core.config.InMemoryModuleConfigRepository
import com.onmind.app.core.data.local.CoreDatabase
import com.onmind.app.core.data.repository.createModuleConfigRepository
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
 *
 * Platform entry points create exactly one instance per process (Android: `OnMindApplication`)
 * and pass in platform-specific resources such as [coreDatabase]. No global database
 * singleton exists; repositories receive the database from here.
 *
 * @param coreDatabase Central Core database (`core.db`). `null` on targets without a
 * persistent database yet (web, see #46) and in pure unit tests, where in-memory
 * implementations are used instead.
 * @param configRepository Module configuration storage. Defaults to the Room implementation
 * in [coreDatabase] (#35) and falls back to in-memory storage when no database is available.
 */
class AppContainer(
    val coreDatabase: CoreDatabase? = null,
    val eventBus: CoreEventBus = DefaultCoreEventBus(),
    val storageProvider: ModuleStorageProvider = InMemoryModuleStorageProvider(),
    val configRepository: ModuleConfigRepository =
        coreDatabase?.createModuleConfigRepository() ?: InMemoryModuleConfigRepository(),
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
