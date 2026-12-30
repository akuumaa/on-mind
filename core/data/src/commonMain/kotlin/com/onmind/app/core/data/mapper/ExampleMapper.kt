package com.onmind.app.core.data.mapper

import com.onmind.app.core.data.local.entity.ExampleEntity
import com.onmind.app.core.data.domain.model.Example

internal fun ExampleEntity.toDomain(): Example {
    return Example(
        id = id,
        value = value
    )
}