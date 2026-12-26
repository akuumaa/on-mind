package com.onmind.app.domain.repository

import com.onmind.app.domain.model.Example

interface ExampleRepository {

    suspend fun insert(value: String): Long

    suspend fun getAll(): List<Example>

    suspend fun getById(id: Long): Example?

    suspend fun deleteAll()
}