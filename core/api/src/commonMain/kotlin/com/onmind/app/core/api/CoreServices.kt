package com.onmind.app.core.api

import com.onmind.app.core.api.event.CoreEventBus
import com.onmind.app.core.api.storage.ModuleStorageProvider

/**
 * Facade aggregating all Core services accessible to feature and add-on modules (TS-01, NF10).
 *
 * Modules communicate exclusively with the Core through this interface rather than
 * reaching into internal core classes or other modules.
 */
interface CoreServices {
    /** Publish-subscribe bus for cross-module domain events. */
    val eventBus: CoreEventBus

    /** Isolated per-module storage and key-value persistence provider. */
    val storage: ModuleStorageProvider
}
