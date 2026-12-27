package com.onmind.app.core

import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.event.CoreEventBus
import com.onmind.app.core.api.storage.ModuleStorageProvider

/**
 * Default facade wiring [CoreEventBus] and [ModuleStorageProvider] for registered modules.
 */
class DefaultCoreServices(
    override val eventBus: CoreEventBus,
    override val storage: ModuleStorageProvider
) : CoreServices
