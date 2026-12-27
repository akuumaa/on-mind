package com.onmind.app.core.storage

import com.onmind.app.core.api.storage.ModuleKeyValueStore
import com.onmind.app.core.api.storage.ModuleStorageProvider
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lightweight in-memory [ModuleStorageProvider] fallback for early wiring and tests
 * before TS-02 provides the platform-backed implementation in `:core:data`.
 */
class InMemoryModuleStorageProvider(
    private val basePath: String = "memory"
) : ModuleStorageProvider {

    private val stores = mutableMapOf<String, InMemoryModuleKeyValueStore>()

    override fun databasePathFor(moduleId: String): String =
        "$basePath/${databaseNameFor(moduleId)}"

    override fun keyValueStore(moduleId: String): ModuleKeyValueStore =
        stores.getOrPut(moduleId) { InMemoryModuleKeyValueStore() }

    override suspend fun storageSizeBytes(moduleId: String): Long =
        stores[moduleId]?.approximateSizeBytes() ?: 0L
}

internal class InMemoryModuleKeyValueStore : ModuleKeyValueStore {

    private val mutex = Mutex()
    private val entries = mutableMapOf<String, String>()

    override suspend fun getString(key: String): String? = mutex.withLock { entries[key] }

    override suspend fun putString(key: String, value: String) {
        mutex.withLock { entries[key] = value }
    }

    override suspend fun getBoolean(key: String, defaultValue: Boolean): Boolean = mutex.withLock {
        entries[key]?.toBooleanStrictOrNull() ?: defaultValue
    }

    override suspend fun putBoolean(key: String, value: Boolean) {
        mutex.withLock { entries[key] = value.toString() }
    }

    override suspend fun getInt(key: String, defaultValue: Int): Int = mutex.withLock {
        entries[key]?.toIntOrNull() ?: defaultValue
    }

    override suspend fun putInt(key: String, value: Int) {
        mutex.withLock { entries[key] = value.toString() }
    }

    override suspend fun getLong(key: String, defaultValue: Long): Long = mutex.withLock {
        entries[key]?.toLongOrNull() ?: defaultValue
    }

    override suspend fun putLong(key: String, value: Long) {
        mutex.withLock { entries[key] = value.toString() }
    }

    override suspend fun remove(key: String) {
        mutex.withLock { entries.remove(key) }
    }

    override suspend fun clear() {
        mutex.withLock { entries.clear() }
    }

    suspend fun approximateSizeBytes(): Long = mutex.withLock {
        entries.entries.sumOf { (k, v) -> (k.length + v.length).toLong() * 2L }
    }
}
