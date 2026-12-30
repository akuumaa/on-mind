package com.onmind.app.core.api.module

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Distinguishes permanently available core modules from optional add-on modules (ADR-02).
 */
enum class ModuleCategory {
    CORE,
    ADD_ON
}

/**
 * Static metadata describing an OnMind module.
 *
 * Used by the App Shell (bottom navigation bar, "More" view, and Module Management screen)
 * to display and manage modules without depending on module internals.
 *
 * @property id Stable, unique module identifier (lowercase alphanumeric, `-`, `_`), e.g. `"tasks"`, `"kiri"`.
 * @property name User-facing display name, e.g. `"Aufgaben"`.
 * @property shortDescription Concise subtitle shown in Module Management and Catalog lists.
 * @property detailsDescription Expanded description shown in Module Management details.
 * @property version Semantic version string displayed in Module Management (e.g. `"1.0.0"`).
 * @property icon Compose icon representing the module in navigation and management screens.
 * @property accentColorHex ARGB color hex for the module badge/accent (e.g. `0xFF4CAF50`).
 * @property category Whether this module is a core feature or an optional add-on.
 * @property canBeDisabled Whether the user is allowed to disable this module in Module Management.
 * @property defaultEnabled Initial enabled state when no persisted configuration exists yet.
 * @property requiredModuleIds Optional IDs of other modules that must be enabled for this module.
 */
data class ModuleDescriptor(
    val id: String,
    val name: String,
    val shortDescription: String,
    val detailsDescription: String = "",
    val version: String = "1.0.0",
    val icon: ImageVector,
    val accentColorHex: Long,
    val category: ModuleCategory,
    val canBeDisabled: Boolean = (category == ModuleCategory.ADD_ON),
    val defaultEnabled: Boolean = (category == ModuleCategory.CORE),
    val requiredModuleIds: Set<String> = emptySet()
) {
    init {
        require(id.isNotBlank()) { "Module id must not be blank." }
        require(VALID_ID_REGEX.matches(id)) {
            "Module id '$id' must start with a lowercase letter or digit and contain only [a-z0-9_-]."
        }
        require(name.isNotBlank()) { "Module name must not be blank." }
        require(version.isNotBlank()) { "Module version must not be blank." }
        require(id !in requiredModuleIds) { "Module '$id' cannot declare itself in requiredModuleIds." }
        require(canBeDisabled || defaultEnabled) {
            "Module '$id' cannot have canBeDisabled = false and defaultEnabled = false."
        }
    }

    companion object {
        private val VALID_ID_REGEX = Regex("^[a-z0-9][a-z0-9_-]*$")
    }
}
