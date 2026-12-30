package com.onmind.app.core.data.mapper

import com.onmind.app.core.data.local.entity.ExampleEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class ExampleMapperTest {

    @Test
    fun mapsEntityToDomainModel() {
        val entity = ExampleEntity(
            id = 1L,
            value = "Test value"
        )

        val result = entity.toDomain()

        assertEquals(entity.id, result.id)
        assertEquals(entity.value, result.value)
    }
}