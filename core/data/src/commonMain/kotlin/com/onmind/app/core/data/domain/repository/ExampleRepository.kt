package com.onmind.app.core.data.domain.repository

import com.onmind.app.core.data.domain.model.Example

interface ExampleRepository {

    suspend fun insert(value: String): Long

    suspend fun getAll(): List<Example>

    suspend fun getById(id: Long): Example?

    suspend fun deleteAll()
}