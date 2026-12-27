package com.onmind.app.core.api.registry

import com.onmind.app.core.api.config.RegisteredModule
import com.onmind.app.core.api.module.OnMindModule
import kotlinx.coroutines.flow.StateFlow

/**
 * Central runtime registry managing all installed [OnMindModule] instances and their
 * persisted configurations (TS-01, US-01, US-02, US-03, US-04).
 */
interface ModuleRegistry {

    /** All registered modules paired with their current configuration (for Module Management). */
    val allModules: StateFlow<List<RegisteredModule>>

    /** All currently enabled modules. */
    val enabledModules: StateFlow<List<OnMindModule>>

    /** Enabled modules pinned to the bottom navigation bar, sorted by `favoriteOrder`. */
    val favoriteModules: StateFlow<List<OnMindModule>>

    /** Enabled modules not currently pinned as favorites (displayed in the "More" view). */
    val moreModules: StateFlow<List<OnMindModule>>

    /**
     * Registers a built-in or dynamically installed module at runtime.
     * Throws [IllegalArgumentException] if a module with the same ID is already registered.
     */
    suspend fun register(module: OnMindModule)

    /**
     * Unregisters a dynamically removable module (e.g. uninstall from catalog in US-04).
     */
    suspend fun unregister(moduleId: String)

    /**
     * Enables or disables [moduleId], invoking lifecycle hooks and persisting the change.
     *
     * Disabling a favorited module automatically removes it from favorites (US-02).
     * Returns `false` if the module does not exist or cannot be disabled (`canBeDisabled == false`).
     */
    suspend fun setEnabled(moduleId: String, enabled: Boolean): Boolean

    /**
     * Pins or unpins [moduleId] in the bottom navigation bar.
     *
     * Returns `false` if the module is not enabled or [MAX_FAVORITE_SLOTS] is already full.
     */
    suspend fun setFavorite(moduleId: String, isFavorite: Boolean): Boolean

    /**
     * Updates the display order of pinned favorite modules (US-02).
     */
    suspend fun reorderFavorites(orderedModuleIds: List<String>)

    /** Looks up a registered module by [moduleId], or returns `null` if not registered. */
    fun getModule(moduleId: String): OnMindModule?

    companion object {
        /** Maximum pinned module tabs alongside the fixed "Übersicht" and "Mehr" tabs. */
        const val MAX_FAVORITE_SLOTS: Int = 3
    }
}
