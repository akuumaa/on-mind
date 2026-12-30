package com.onmind.app.core.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.onmind.app.core.data.local.dao.ExampleDao
import com.onmind.app.core.data.local.entity.ExampleEntity

/**
 * Central Core database (`core.db`) owned by `:core:data` (ADR-01 §2.4, #43).
 *
 * Holds Core-owned data only (e.g. module configurations, scoped module key-value entries).
 * Feature modules never add their entities here; they own isolated per-module databases.
 *
 * Note: [ExampleEntity] is a temporary placeholder because Room requires at least one entity.
 * It is replaced by the module configuration entity in #35.
 */
@Database(
    entities = [ExampleEntity::class],
    version = 1,
    exportSchema = true
)
@ConstructedBy(CoreDatabaseConstructor::class)
abstract class CoreDatabase : RoomDatabase() {

    abstract fun exampleDao(): ExampleDao

    companion object {
        /** Default file name of the Core database. */
        const val DATABASE_NAME: String = "core.db"
    }
}

@Suppress("KotlinNoActualForExpect")
expect object CoreDatabaseConstructor : RoomDatabaseConstructor<CoreDatabase> {
    override fun initialize(): CoreDatabase
}
