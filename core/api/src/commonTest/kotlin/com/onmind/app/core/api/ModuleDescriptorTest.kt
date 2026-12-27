package com.onmind.app.core.api

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.onmind.app.core.api.module.ModuleCategory
import com.onmind.app.core.api.module.ModuleDescriptor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModuleDescriptorTest {

    private val testIcon = ImageVector.Builder(
        name = "TestIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).build()

    @Test
    fun coreCategoryDefaultsToAlwaysEnabled() {
        val descriptor = ModuleDescriptor(
            id = "tasks",
            name = "Aufgaben",
            shortDescription = "To-dos und Teilschritte",
            icon = testIcon,
            accentColorHex = 0xFF2196F3,
            category = ModuleCategory.CORE
        )

        assertFalse(descriptor.canBeDisabled)
        assertTrue(descriptor.defaultEnabled)
        assertEquals(emptySet(), descriptor.requiredModuleIds)
    }

    @Test
    fun addOnCategoryDefaultsToDisableableAndDisabled() {
        val descriptor = ModuleDescriptor(
            id = "kiri",
            name = "Kiri",
            shortDescription = "Begleiter zum Pflegen",
            icon = testIcon,
            accentColorHex = 0xFF4CAF50,
            category = ModuleCategory.ADD_ON,
            requiredModuleIds = setOf("habits")
        )

        assertTrue(descriptor.canBeDisabled)
        assertFalse(descriptor.defaultEnabled)
        assertEquals(setOf("habits"), descriptor.requiredModuleIds)
    }

    @Test
    fun rejectsInvalidModuleIds() {
        val invalidIds = listOf("", "   ", "Tasks", "my module", "../escape", "-leading-dash")
        invalidIds.forEach { badId ->
            assertFailsWith<IllegalArgumentException>("Expected failure for id='$badId'") {
                ModuleDescriptor(
                    id = badId,
                    name = "Valid Name",
                    shortDescription = "Desc",
                    icon = testIcon,
                    accentColorHex = 0xFF000000,
                    category = ModuleCategory.ADD_ON
                )
            }
        }
    }

    @Test
    fun rejectsSelfDependency() {
        assertFailsWith<IllegalArgumentException> {
            ModuleDescriptor(
                id = "kiri",
                name = "Kiri",
                shortDescription = "Companion",
                icon = testIcon,
                accentColorHex = 0xFF4CAF50,
                category = ModuleCategory.ADD_ON,
                requiredModuleIds = setOf("kiri")
            )
        }
    }

    @Test
    fun rejectsNonDisableableModuleThatIsDisabledByDefault() {
        assertFailsWith<IllegalArgumentException> {
            ModuleDescriptor(
                id = "tasks",
                name = "Aufgaben",
                shortDescription = "Tasks",
                icon = testIcon,
                accentColorHex = 0xFF2196F3,
                category = ModuleCategory.CORE,
                canBeDisabled = false,
                defaultEnabled = false
            )
        }
    }
}
