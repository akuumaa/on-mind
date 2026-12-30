package com.onmind.app.core.api.storage

/**
 * Lightweight, offline-first key-value store scoped strictly to a single module ID (TS-02, NF10).
 *
 * Ideal for module-internal preferences/state (e.g. filter toggles, last view mode) and
 * simple add-ons that do not require a dedicated relational Room database.
 */
interface ModuleKeyValueStore {
    suspend fun getString(key: String): String?
    suspend fun putString(key: String, value: String)

    suspend fun getBoolean(key: String, defaultValue: Boolean = false): Boolean
    suspend fun putBoolean(key: String, value: Boolean)

    suspend fun getInt(key: String, defaultValue: Int = 0): Int
    suspend fun putInt(key: String, value: Int)

    suspend fun getLong(key: String, defaultValue: Long = 0L): Long
    suspend fun putLong(key: String, value: Long)

    suspend fun remove(key: String)
    suspend fun clear()
}
