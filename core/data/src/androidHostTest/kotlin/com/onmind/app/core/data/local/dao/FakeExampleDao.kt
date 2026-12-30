package com.onmind.app.core.data.local.dao

import com.onmind.app.core.data.local.entity.ExampleEntity

internal class FakeExampleDao : ExampleDao {

    private val entries = mutableListOf<ExampleEntity>()
    private var nextId = 1L

    override suspend fun insert(entity: ExampleEntity): Long {
        val id = nextId++
        entries.add(entity.copy(id = id))
        return id
    }

    override suspend fun getAll(): List<ExampleEntity> {
        return entries.toList()
    }

    override suspend fun getById(id: Long): ExampleEntity? {
        return entries.find { it.id == id }
    }

    override suspend fun deleteAll() {
        entries.clear()
    }
}