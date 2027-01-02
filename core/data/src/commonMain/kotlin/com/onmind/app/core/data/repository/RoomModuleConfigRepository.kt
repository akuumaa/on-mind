package com.onmind.app.core.data.repository

import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.api.config.ModuleConfigRepository
import com.onmind.app.core.data.local.CoreDatabase
import com.onmind.app.core.data.local.dao.ModuleConfigDao
import com.onmind.app.core.data.mapper.toDomain
import com.onmind.app.core.data.mapper.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed [ModuleConfigRepository] storing module configurations in `core.db` (#35, F08).
 */
internal class RoomModuleConfigRepository(
    private val dao: ModuleConfigDao
) : ModuleConfigRepository {

    override fun observeAll(): Flow<List<ModuleConfig>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAll(): List<ModuleConfig> =
        dao.getAll().map { it.toDomain() }

    override suspend fun getByModuleId(moduleId: String): ModuleConfig? =
        dao.getByModuleId(moduleId)?.toDomain()

    override suspend fun upsert(config: ModuleConfig) {
        dao.upsert(config.toEntity())
    }

    override suspend fun upsertAll(configs: List<ModuleConfig>) {
        if (configs.isEmpty()) return
        dao.upsertAll(configs.map { it.toEntity() })
    }

    override suspend fun deleteByModuleId(moduleId: String) {
        dao.deleteByModuleId(moduleId)
    }
}

/**
 * Creates the persistent [ModuleConfigRepository] backed by this database.
 *
 * Public entry point for the composition root; the Room entity, DAO and repository class
 * stay `internal` to `:core:data`, so modules depending on `:core:data` (e.g. for the module
 * database factory, #45) cannot access Core tables directly (NF10).
 */
fun CoreDatabase.createModuleConfigRepository(): ModuleConfigRepository =
    RoomModuleConfigRepository(moduleConfigDao())
