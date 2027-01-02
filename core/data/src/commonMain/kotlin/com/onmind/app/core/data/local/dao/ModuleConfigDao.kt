package com.onmind.app.core.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.onmind.app.core.data.local.entity.ModuleConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface ModuleConfigDao {

    @Query("SELECT * FROM module_configs ORDER BY module_id")
    fun observeAll(): Flow<List<ModuleConfigEntity>>

    @Query("SELECT * FROM module_configs ORDER BY module_id")
    suspend fun getAll(): List<ModuleConfigEntity>

    @Query("SELECT * FROM module_configs WHERE module_id = :moduleId")
    suspend fun getByModuleId(moduleId: String): ModuleConfigEntity?

    @Upsert
    suspend fun upsert(entity: ModuleConfigEntity)

    /** Upserts all rows in a single transaction. */
    @Upsert
    suspend fun upsertAll(entities: List<ModuleConfigEntity>)

    @Query("DELETE FROM module_configs WHERE module_id = :moduleId")
    suspend fun deleteByModuleId(moduleId: String)
}
