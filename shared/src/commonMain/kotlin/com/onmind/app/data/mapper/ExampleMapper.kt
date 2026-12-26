package com.onmind.app.data.mapper

import com.onmind.app.data.local.entity.ExampleEntity
import com.onmind.app.domain.model.Example

internal fun ExampleEntity.toDomain(): Example {
    return Example(
        id = id,
        value = value
    )
}