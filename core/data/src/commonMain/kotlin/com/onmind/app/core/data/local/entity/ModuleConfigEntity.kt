package com.onmind.app.core.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Room row for a Core-owned module configuration (#35).
 *
 * Maps to [com.onmind.app.core.api.config.ModuleConfig]; never exposed outside `:core:data`.
 */
@Entity(tableName = "module_configs")
internal data class ModuleConfigEntity(
    @PrimaryKey
    @ColumnInfo(name = "module_id")
    val moduleId: String,

    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean,

    /** Zero-based bottom bar slot; `null` when the module is not a favorite. */
    @ColumnInfo(name = "favorite_order")
    val favoriteOrder: Int?
)
