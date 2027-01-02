package com.onmind.app.core.data.repository

import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.data.local.dao.FakeModuleConfigDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomModuleConfigRepositoryTest {

    private fun createRepository() = RoomModuleConfigRepository(FakeModuleConfigDao())

    @Test
    fun upsertInsertsAndRetrievesConfigByModuleId() = runBlocking {
        val repository = createRepository()
        val config = ModuleConfig(moduleId = "tasks", isEnabled = true, isFavorite = true, favoriteOrder = 0)

        repository.upsert(config)

        assertEquals(config, repository.getByModuleId("tasks"))
    }

    @Test
    fun upsertReplacesExistingConfigWithSameModuleId() = runBlocking {
        val repository = createRepository()
        repository.upsert(ModuleConfig(moduleId = "kiri", isEnabled = true))

        repository.upsert(ModuleConfig(moduleId = "kiri", isEnabled = false))

        assertEquals(listOf(ModuleConfig(moduleId = "kiri", isEnabled = false)), repository.getAll())
    }

    @Test
    fun upsertAllStoresEveryConfig() = runBlocking {
        val repository = createRepository()
        val configs = listOf(
            ModuleConfig(moduleId = "notes", isEnabled = true, isFavorite = true, favoriteOrder = 1),
            ModuleConfig(moduleId = "habits", isEnabled = true, isFavorite = true, favoriteOrder = 0)
        )

        repository.upsertAll(configs)

        assertEquals(configs.sortedBy { it.moduleId }, repository.getAll())
    }

    @Test
    fun observeAllEmitsCurrentConfigs() = runBlocking {
        val repository = createRepository()
        val config = ModuleConfig(moduleId = "calendar", isEnabled = true)

        repository.upsert(config)

        assertEquals(listOf(config), repository.observeAll().first())
    }

    @Test
    fun deleteByModuleIdRemovesOnlyThatConfig() = runBlocking {
        val repository = createRepository()
        repository.upsertAll(
            listOf(
                ModuleConfig(moduleId = "kiri", isEnabled = true),
                ModuleConfig(moduleId = "tasks", isEnabled = true)
            )
        )

        repository.deleteByModuleId("kiri")

        assertNull(repository.getByModuleId("kiri"))
        assertEquals(listOf("tasks"), repository.getAll().map { it.moduleId })
    }

    @Test
    fun returnsNullAndEmptyListWhenNothingStored() = runBlocking {
        val repository = createRepository()

        assertNull(repository.getByModuleId("unknown"))
        assertTrue(repository.getAll().isEmpty())
    }
}
