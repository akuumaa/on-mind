package com.onmind.app.core.data.local.dao

import com.onmind.app.core.data.local.entity.ModuleConfigEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [ModuleConfigDao] mirroring the Room queries (rows sorted by module ID). */
internal class FakeModuleConfigDao : ModuleConfigDao {

    private val rows = MutableStateFlow<Map<String, ModuleConfigEntity>>(emptyMap())

    override fun observeAll(): Flow<List<ModuleConfigEntity>> =
        rows.map { map -> map.values.sortedBy { it.moduleId } }

    override suspend fun getAll(): List<ModuleConfigEntity> =
        rows.value.values.sortedBy { it.moduleId }

    override suspend fun getByModuleId(moduleId: String): ModuleConfigEntity? = rows.value[moduleId]

    override suspend fun upsert(entity: ModuleConfigEntity) {
        rows.value = rows.value + (entity.moduleId to entity)
    }

    override suspend fun upsertAll(entities: List<ModuleConfigEntity>) {
        rows.value = rows.value + entities.associateBy { it.moduleId }
    }

    override suspend fun deleteByModuleId(moduleId: String) {
        rows.value = rows.value - moduleId
    }
}
