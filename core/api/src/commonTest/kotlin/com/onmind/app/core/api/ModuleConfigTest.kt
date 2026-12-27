package com.onmind.app.core.api

import com.onmind.app.core.api.config.ModuleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ModuleConfigTest {

    @Test
    fun acceptsValidEnabledFavoriteConfig() {
        val config = ModuleConfig(
            moduleId = "tasks",
            isEnabled = true,
            isFavorite = true,
            favoriteOrder = 0
        )

        assertEquals("tasks", config.moduleId)
        assertEquals(0, config.favoriteOrder)
    }

    @Test
    fun acceptsDisabledNonFavoriteConfig() {
        val config = ModuleConfig(
            moduleId = "kiri",
            isEnabled = false,
            isFavorite = false,
            favoriteOrder = null
        )

        assertEquals(false, config.isEnabled)
        assertEquals(null, config.favoriteOrder)
    }

    @Test
    fun rejectsDisabledFavoriteConfig() {
        assertFailsWith<IllegalArgumentException> {
            ModuleConfig(
                moduleId = "kiri",
                isEnabled = false,
                isFavorite = true,
                favoriteOrder = 0
            )
        }
    }

    @Test
    fun rejectsFavoriteWithoutOrderOrNegativeOrder() {
        assertFailsWith<IllegalArgumentException> {
            ModuleConfig(
                moduleId = "tasks",
                isEnabled = true,
                isFavorite = true,
                favoriteOrder = null
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ModuleConfig(
                moduleId = "tasks",
                isEnabled = true,
                isFavorite = true,
                favoriteOrder = -1
            )
        }
    }

    @Test
    fun rejectsNonFavoriteWithOrder() {
        assertFailsWith<IllegalArgumentException> {
            ModuleConfig(
                moduleId = "notes",
                isEnabled = true,
                isFavorite = false,
                favoriteOrder = 1
            )
        }
    }
}
