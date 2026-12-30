package com.onmind.app.core.data.repository

import com.onmind.app.core.data.local.dao.FakeExampleDao
import com.onmind.app.core.data.domain.model.Example
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomExampleRepositoryTest {

    private fun createRepository(): RoomExampleRepository {
        return RoomExampleRepository(FakeExampleDao())
    }

    @Test
    fun insertsAndRetrievesExample() = runBlocking {
        val repository = createRepository()

        val id = repository.insert("Example")

        assertEquals(
            Example(id, "Example"),
            repository.getById(id)
        )
    }

    @Test
    fun returnsAllExamples() = runBlocking {
        val repository = createRepository()

        repository.insert("First")
        repository.insert("Second")

        val result = repository.getAll()

        assertEquals(2, result.size)
    }

    @Test
    fun returnsNullForUnknownId() = runBlocking {
        val repository = createRepository()

        assertNull(repository.getById(999L))
    }

    @Test
    fun deletesAllExamples() = runBlocking {
        val repository = createRepository()

        repository.insert("First")
        repository.insert("Second")
        repository.deleteAll()

        assertTrue(repository.getAll().isEmpty())
    }

    @Test
    fun returnsEmptyListWhenNoExamplesExist() = runBlocking {
        val repository = createRepository()

        assertTrue(repository.getAll().isEmpty())
    }
}