package com.onmind.app.core.registry

import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.api.config.ModuleConfigRepository
import com.onmind.app.core.api.config.RegisteredModule
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.core.api.registry.ModuleRegistry
import com.onmind.app.core.config.InMemoryModuleConfigRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Default [ModuleRegistry] implementation managing registered [OnMindModule] instances,
 * lifecycle transitions, favorite slots, and configuration persistence (TS-01, US-01..US-04).
 */
class DefaultModuleRegistry(
    private val coreServices: CoreServices,
    private val configRepository: ModuleConfigRepository = InMemoryModuleConfigRepository(),
    private val maxFavoriteSlots: Int = ModuleRegistry.MAX_FAVORITE_SLOTS
) : ModuleRegistry {

    init {
        require(maxFavoriteSlots > 0) { "maxFavoriteSlots must be positive." }
    }

    private val mutex = Mutex()
    private val modules = linkedMapOf<String, RegisteredModule>()

    private val _allModules = MutableStateFlow<List<RegisteredModule>>(emptyList())
    override val allModules: StateFlow<List<RegisteredModule>> = _allModules.asStateFlow()

    private val _enabledModules = MutableStateFlow<List<OnMindModule>>(emptyList())
    override val enabledModules: StateFlow<List<OnMindModule>> = _enabledModules.asStateFlow()

    private val _favoriteModules = MutableStateFlow<List<OnMindModule>>(emptyList())
    override val favoriteModules: StateFlow<List<OnMindModule>> = _favoriteModules.asStateFlow()

    private val _moreModules = MutableStateFlow<List<OnMindModule>>(emptyList())
    override val moreModules: StateFlow<List<OnMindModule>> = _moreModules.asStateFlow()

    override suspend fun register(module: OnMindModule) {
        val descriptor = module.descriptor
        val resolvedConfig = mutex.withLock {
            require(descriptor.id !in modules) {
                "Module with id '${descriptor.id}' is already registered."
            }

            val savedConfig = configRepository.getByModuleId(descriptor.id)
            val initialConfig = sanitizeConfigLocked(
                candidate = savedConfig ?: ModuleConfig(
                    moduleId = descriptor.id,
                    isEnabled = descriptor.defaultEnabled
                ),
                canBeDisabled = descriptor.canBeDisabled
            )

            if (savedConfig == null || savedConfig != initialConfig) {
                configRepository.upsert(initialConfig)
            }

            modules[descriptor.id] = RegisteredModule(module = module, config = initialConfig)
            emitSnapshotLocked()
            initialConfig
        }

        // Invoke lifecycle hooks outside the mutex to prevent re-entrancy deadlocks.
        module.onRegister(coreServices)
        if (resolvedConfig.isEnabled) {
            module.onEnable(coreServices)
        }
    }

    override suspend fun unregister(moduleId: String) {
        val removed = mutex.withLock {
            val existing = modules[moduleId] ?: return
            require(existing.module.descriptor.canBeDisabled) {
                "Core module '$moduleId' cannot be unregistered."
            }
            check(!hasEnabledDependentLocked(moduleId)) {
                "Module '$moduleId' cannot be unregistered while an enabled module depends on it."
            }

            rollbackOnFailureLocked {
                modules.remove(moduleId)
                val compacted = if (existing.config.isFavorite) compactFavoritesLocked() else emptyList()
                // Delete first: if the compaction write fails afterwards, the stored favorite
                // orders merely contain a gap, which sorting and the next compaction tolerate.
                configRepository.deleteByModuleId(moduleId)
                if (compacted.isNotEmpty()) {
                    configRepository.upsertAll(compacted)
                }
            }
            emitSnapshotLocked()
            existing
        }

        if (removed.config.isEnabled) {
            removed.module.onDisable()
        }
        removed.module.onUninstall()
    }

    override suspend fun setEnabled(moduleId: String, enabled: Boolean): Boolean {
        val transition = mutex.withLock {
            val existing = modules[moduleId] ?: return false
            if (existing.config.isEnabled == enabled) return true

            if (!enabled) {
                if (!existing.module.descriptor.canBeDisabled) return false
                if (hasEnabledDependentLocked(moduleId)) return false

                val updatedConfig = ModuleConfig(
                    moduleId = moduleId,
                    isEnabled = false,
                    isFavorite = false,
                    favoriteOrder = null
                )
                rollbackOnFailureLocked {
                    modules[moduleId] = existing.copy(config = updatedConfig)

                    val changedConfigs = buildList {
                        add(updatedConfig)
                        if (existing.config.isFavorite) {
                            addAll(compactFavoritesLocked())
                        }
                    }
                    configRepository.upsertAll(changedConfigs)
                }
            } else {
                val dependenciesSatisfied = existing.module.descriptor.requiredModuleIds.all { reqId ->
                    modules[reqId]?.config?.isEnabled == true
                }
                if (!dependenciesSatisfied) return false

                val updatedConfig = ModuleConfig(
                    moduleId = moduleId,
                    isEnabled = true,
                    isFavorite = false,
                    favoriteOrder = null
                )
                rollbackOnFailureLocked {
                    modules[moduleId] = existing.copy(config = updatedConfig)
                    configRepository.upsert(updatedConfig)
                }
            }

            emitSnapshotLocked()
            existing.module
        }

        if (enabled) {
            transition.onEnable(coreServices)
        } else {
            transition.onDisable()
        }
        return true
    }

    override suspend fun setFavorite(moduleId: String, isFavorite: Boolean): Boolean = mutex.withLock {
        val existing = modules[moduleId] ?: return false
        if (existing.config.isFavorite == isFavorite) return true

        if (isFavorite) {
            if (!existing.config.isEnabled) return false
            val currentFavorites = sortedFavoritesLocked()
            if (currentFavorites.size >= maxFavoriteSlots) return false

            val updatedConfig = existing.config.copy(
                isFavorite = true,
                favoriteOrder = currentFavorites.size
            )
            rollbackOnFailureLocked {
                modules[moduleId] = existing.copy(config = updatedConfig)
                configRepository.upsert(updatedConfig)
            }
        } else {
            val updatedConfig = existing.config.copy(
                isFavorite = false,
                favoriteOrder = null
            )
            rollbackOnFailureLocked {
                modules[moduleId] = existing.copy(config = updatedConfig)

                val changedConfigs = buildList {
                    add(updatedConfig)
                    addAll(compactFavoritesLocked())
                }
                configRepository.upsertAll(changedConfigs)
            }
        }

        emitSnapshotLocked()
        true
    }

    override suspend fun reorderFavorites(orderedModuleIds: List<String>) {
        mutex.withLock {
            val currentFavorites = sortedFavoritesLocked()
            if (currentFavorites.isEmpty()) return

            val currentFavoriteIds = currentFavorites.map { it.module.descriptor.id }
            val currentFavoriteSet = currentFavoriteIds.toSet()

            val requestedValidOrder = orderedModuleIds
                .distinct()
                .filter { it in currentFavoriteSet }
            val remainingInOldOrder = currentFavoriteIds.filterNot { it in requestedValidOrder }
            val finalOrder = requestedValidOrder + remainingInOldOrder

            val changed = rollbackOnFailureLocked {
                val changedConfigs = mutableListOf<ModuleConfig>()
                finalOrder.forEachIndexed { index, id ->
                    val existing = modules.getValue(id)
                    if (existing.config.favoriteOrder != index) {
                        val updated = existing.config.copy(favoriteOrder = index)
                        modules[id] = existing.copy(config = updated)
                        changedConfigs.add(updated)
                    }
                }
                if (changedConfigs.isNotEmpty()) {
                    configRepository.upsertAll(changedConfigs)
                }
                changedConfigs.isNotEmpty()
            }

            if (changed) {
                emitSnapshotLocked()
            }
        }
    }

    override fun getModule(moduleId: String): OnMindModule? =
        _allModules.value.firstOrNull { it.module.descriptor.id == moduleId }?.module

    /**
     * Runs [block], which mutates [modules] and persists the change, and restores the previous
     * in-memory state if persisting fails (#35).
     *
     * Keeps the registry consistent with the database: the public StateFlows are only updated
     * via [emitSnapshotLocked] after [block] succeeded, so observers never see a state that was
     * not stored. The exception is rethrown to the caller.
     */
    private inline fun <T> rollbackOnFailureLocked(block: () -> T): T {
        val snapshot = LinkedHashMap(modules)
        try {
            return block()
        } catch (e: Throwable) {
            modules.clear()
            modules.putAll(snapshot)
            throw e
        }
    }

    private fun sanitizeConfigLocked(
        candidate: ModuleConfig,
        canBeDisabled: Boolean
    ): ModuleConfig {
        val effectiveEnabled = if (!canBeDisabled) true else candidate.isEnabled
        if (!effectiveEnabled) {
            return ModuleConfig(
                moduleId = candidate.moduleId,
                isEnabled = false,
                isFavorite = false,
                favoriteOrder = null
            )
        }
        val currentFavoriteCount = modules.values.count { it.config.isEnabled && it.config.isFavorite }
        val keepFavorite = candidate.isFavorite && currentFavoriteCount < maxFavoriteSlots
        return if (keepFavorite) {
            ModuleConfig(
                moduleId = candidate.moduleId,
                isEnabled = true,
                isFavorite = true,
                favoriteOrder = candidate.favoriteOrder ?: currentFavoriteCount
            )
        } else {
            ModuleConfig(
                moduleId = candidate.moduleId,
                isEnabled = true,
                isFavorite = false,
                favoriteOrder = null
            )
        }
    }

    private fun hasEnabledDependentLocked(moduleId: String): Boolean =
        modules.values.any { other ->
            other.module.descriptor.id != moduleId &&
                other.config.isEnabled &&
                moduleId in other.module.descriptor.requiredModuleIds
        }

    private fun sortedFavoritesLocked(): List<RegisteredModule> =
        modules.values
            .filter { it.config.isEnabled && it.config.isFavorite }
            .sortedBy { it.config.favoriteOrder ?: Int.MAX_VALUE }

    private fun compactFavoritesLocked(): List<ModuleConfig> {
        val updated = mutableListOf<ModuleConfig>()
        sortedFavoritesLocked().forEachIndexed { index, registered ->
            if (registered.config.favoriteOrder != index) {
                val compactedConfig = registered.config.copy(favoriteOrder = index)
                modules[registered.module.descriptor.id] = registered.copy(config = compactedConfig)
                updated.add(compactedConfig)
            }
        }
        return updated
    }

    private fun emitSnapshotLocked() {
        val all = modules.values.toList()
        val enabled = all.filter { it.config.isEnabled }.map { it.module }
        val favorites = all
            .filter { it.config.isEnabled && it.config.isFavorite }
            .sortedBy { it.config.favoriteOrder ?: Int.MAX_VALUE }
            .map { it.module }
        val favoriteIds = favorites.mapTo(HashSet()) { it.descriptor.id }
        val more = enabled.filterNot { it.descriptor.id in favoriteIds }

        _allModules.value = all
        _enabledModules.value = enabled
        _favoriteModules.value = favorites
        _moreModules.value = more
    }
}
