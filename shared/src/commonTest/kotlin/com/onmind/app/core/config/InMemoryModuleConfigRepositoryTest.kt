package com.onmind.app.core.config

import com.onmind.app.core.api.config.ModuleConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InMemoryModuleConfigRepositoryTest {

    @Test
    fun supportsCrudAndReactiveObservation() = runTest {
        val repo = InMemoryModuleConfigRepository()
        assertEquals(emptyList(), repo.getAll())

        val tasks = ModuleConfig(moduleId = "tasks", isEnabled = true, isFavorite = true, favoriteOrder = 0)
        val notes = ModuleConfig(moduleId = "notes", isEnabled = true)
        repo.upsert(tasks)
        repo.upsert(notes)

        assertEquals(tasks, repo.getByModuleId("tasks"))
        assertEquals(listOf(tasks, notes), repo.observeAll().first())

        val updatedNotes = notes.copy(isFavorite = true, favoriteOrder = 1)
        repo.upsertAll(listOf(updatedNotes))
        assertEquals(updatedNotes, repo.getByModuleId("notes"))

        repo.deleteByModuleId("notes")
        assertNull(repo.getByModuleId("notes"))
        assertEquals(listOf(tasks), repo.getAll())
    }
}
