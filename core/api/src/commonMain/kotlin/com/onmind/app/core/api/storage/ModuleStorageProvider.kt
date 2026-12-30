package com.onmind.app.core.api.storage

/**
 * Platform-agnostic storage gateway provided by Core to all modules (TS-01, TS-02, NF10).
 *
 * Keeps `:core:api` free of Room and Android `Context` dependencies while enforcing
 * per-module storage isolation:
 * - Modules with relational data obtain their isolated database name/path here and
 *   construct their own Room `@Database` via `:core:data`'s platform Room builder helper.
 * - Modules needing only preferences or simple state use [keyValueStore].
 */
interface ModuleStorageProvider {

    /**
     * Returns a deterministic, isolated database filename scoped to [moduleId]
     * (e.g. `"onmind_module_tasks.db"`).
     */
    fun databaseNameFor(moduleId: String): String = "onmind_module_$moduleId.db"

    /**
     * Returns the platform-resolved path or identifier for the module's isolated database.
     * Implemented per platform in `:core:data` (Android app database path / Web storage key).
     */
    fun databasePathFor(moduleId: String): String

    /**
     * Returns a [ModuleKeyValueStore] whose keys are strictly isolated to [moduleId].
     */
    fun keyValueStore(moduleId: String): ModuleKeyValueStore

    /**
     * Returns the approximate local storage footprint (database + module files) in bytes
     * for [moduleId], used in Module Management.
     */
    suspend fun storageSizeBytes(moduleId: String): Long
}
