package com.onmind.app.core.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.onmind.app.core.data.local.dao.ModuleConfigDao
import com.onmind.app.core.data.local.entity.ModuleConfigEntity

/**
 * Central Core database (`core.db`) owned by `:core:data` (ADR-01 §2.4, #43).
 *
 * Holds Core-owned data only (module configurations; scoped module key-value entries follow
 * in #44). Feature modules never add their entities here; they own isolated per-module databases.
 *
 * Access goes through public factory functions such as `createModuleConfigRepository()`;
 * DAOs and entities stay `internal` to this module (NF10).
 */
@Database(
    entities = [ModuleConfigEntity::class],
    version = 1,
    exportSchema = true
)
@ConstructedBy(CoreDatabaseConstructor::class)
abstract class CoreDatabase : RoomDatabase() {

    internal abstract fun moduleConfigDao(): ModuleConfigDao

    companion object {
        /** Default file name of the Core database. */
        const val DATABASE_NAME: String = "core.db"
    }
}

@Suppress("KotlinNoActualForExpect")
expect object CoreDatabaseConstructor : RoomDatabaseConstructor<CoreDatabase> {
    override fun initialize(): CoreDatabase
}
