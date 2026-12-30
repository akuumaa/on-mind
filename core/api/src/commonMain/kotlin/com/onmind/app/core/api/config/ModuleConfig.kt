package com.onmind.app.core.api.config

import com.onmind.app.core.api.module.OnMindModule

/**
 * Persisted user configuration for a registered module, owned by Core (TS-02, US-01, US-02).
 *
 * Stored centrally in `core.db` so the App Shell can restore navigation and module states
 * at startup without opening disabled modules' databases.
 *
 * @property moduleId Identifier matching [com.onmind.app.core.api.module.ModuleDescriptor.id].
 * @property isEnabled Whether the module is currently active and visible to the user.
 * @property isFavorite Whether the module is pinned to the bottom navigation bar.
 * @property favoriteOrder Zero-based slot position in the bottom bar (`null` when not favorited).
 */
data class ModuleConfig(
    val moduleId: String,
    val isEnabled: Boolean,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int? = null
) {
    init {
        require(moduleId.isNotBlank()) { "moduleId must not be blank." }
        if (isFavorite) {
            require(isEnabled) { "A disabled module ('$moduleId') cannot be marked as favorite." }
            require(favoriteOrder != null && favoriteOrder >= 0) {
                "Favorited module '$moduleId' must have a non-negative favoriteOrder."
            }
        } else {
            require(favoriteOrder == null) {
                "Non-favorited module '$moduleId' must have favoriteOrder = null."
            }
        }
    }
}

/**
 * Runtime pairing of a registered [OnMindModule] and its current [ModuleConfig].
 */
data class RegisteredModule(
    val module: OnMindModule,
    val config: ModuleConfig
)
