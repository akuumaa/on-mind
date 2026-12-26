package com.onmind.app.data.repository

import com.onmind.app.data.local.dao.ExampleDao
import com.onmind.app.data.local.entity.ExampleEntity
import com.onmind.app.data.mapper.toDomain
import com.onmind.app.domain.model.Example
import com.onmind.app.domain.repository.ExampleRepository

class RoomExampleRepository(
    private val dao: ExampleDao
) : ExampleRepository{

    override suspend fun insert(value: String): Long {
        return dao.insert(ExampleEntity(value = value))
    }

    override suspend fun getAll(): List<Example> {
        return dao.getAll().map { it.toDomain() }
    }

    override suspend fun getById(id: Long): Example? {
        return dao.getById(id)?.toDomain()
    }

    override suspend fun deleteAll() {
        dao.deleteAll()
    }
}