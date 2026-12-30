package com.onmind.app.core.api.config

import kotlinx.coroutines.flow.Flow

/**
 * Persistence contract for Core-owned [ModuleConfig] records (TS-02, F08).
 *
 * Concrete Room implementation lives in `:core:data`; unit tests and early wiring
 * may supply an in-memory implementation.
 */
interface ModuleConfigRepository {
    fun observeAll(): Flow<List<ModuleConfig>>
    suspend fun getAll(): List<ModuleConfig>
    suspend fun getByModuleId(moduleId: String): ModuleConfig?
    suspend fun upsert(config: ModuleConfig)
    suspend fun upsertAll(configs: List<ModuleConfig>)
    suspend fun deleteByModuleId(moduleId: String)
}
