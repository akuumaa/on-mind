package com.onmind.app.core.data.mapper

import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.data.local.entity.ModuleConfigEntity

internal fun ModuleConfig.toEntity(): ModuleConfigEntity =
    ModuleConfigEntity(
        moduleId = moduleId,
        isEnabled = isEnabled,
        isFavorite = isFavorite,
        favoriteOrder = favoriteOrder
    )

/**
 * Maps a stored row to the domain model.
 *
 * [ModuleConfig] rejects inconsistent favorite states in its constructor. A row that violates
 * these invariants (e.g. written by a buggy or older app version) must not crash app startup,
 * so the favorite flag is dropped instead. The module registry re-sanitizes configurations
 * on registration anyway.
 */
internal fun ModuleConfigEntity.toDomain(): ModuleConfig {
    val favoriteIsValid = isFavorite && isEnabled && favoriteOrder != null && favoriteOrder >= 0
    return ModuleConfig(
        moduleId = moduleId,
        isEnabled = isEnabled,
        isFavorite = favoriteIsValid,
        favoriteOrder = if (favoriteIsValid) favoriteOrder else null
    )
}
