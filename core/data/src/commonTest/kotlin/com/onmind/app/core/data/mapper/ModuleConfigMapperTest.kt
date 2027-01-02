package com.onmind.app.core.data.mapper

import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.data.local.entity.ModuleConfigEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class ModuleConfigMapperTest {

    @Test
    fun favoriteConfigRoundTripsThroughEntity() {
        val config = ModuleConfig(moduleId = "tasks", isEnabled = true, isFavorite = true, favoriteOrder = 2)

        assertEquals(config, config.toEntity().toDomain())
    }

    @Test
    fun disabledConfigRoundTripsThroughEntity() {
        val config = ModuleConfig(moduleId = "kiri", isEnabled = false)

        assertEquals(config, config.toEntity().toDomain())
    }

    @Test
    fun mapsEntityColumnsToDomainModel() {
        val entity = ModuleConfigEntity(moduleId = "notes", isEnabled = true, isFavorite = true, favoriteOrder = 0)

        assertEquals(
            ModuleConfig(moduleId = "notes", isEnabled = true, isFavorite = true, favoriteOrder = 0),
            entity.toDomain()
        )
    }

    @Test
    fun favoriteWithoutOrderIsDroppedInsteadOfCrashing() {
        val corrupted = ModuleConfigEntity(moduleId = "notes", isEnabled = true, isFavorite = true, favoriteOrder = null)

        assertEquals(ModuleConfig(moduleId = "notes", isEnabled = true), corrupted.toDomain())
    }

    @Test
    fun favoriteOnDisabledModuleIsDroppedInsteadOfCrashing() {
        val corrupted = ModuleConfigEntity(moduleId = "notes", isEnabled = false, isFavorite = true, favoriteOrder = 1)

        assertEquals(ModuleConfig(moduleId = "notes", isEnabled = false), corrupted.toDomain())
    }

    @Test
    fun orderWithoutFavoriteFlagIsDroppedInsteadOfCrashing() {
        val corrupted = ModuleConfigEntity(moduleId = "notes", isEnabled = true, isFavorite = false, favoriteOrder = 3)

        assertEquals(ModuleConfig(moduleId = "notes", isEnabled = true), corrupted.toDomain())
    }
}
