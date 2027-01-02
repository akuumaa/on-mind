package com.onmind.app.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.module.ModuleCategory
import com.onmind.app.core.api.module.ModuleDescriptor
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.core.data.local.CoreDatabase
import com.onmind.app.core.data.local.buildCoreDatabase
import com.onmind.app.core.data.local.coreDatabaseBuilder
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * End-to-end restart test for #35: module configurations changed through the registry are
 * stored in the real `core.db` and restored by a fresh [AppContainer] after a simulated
 * app restart (new database connection, new module instances).
 */
@RunWith(AndroidJUnit4::class)
class ModuleConfigRestartTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "test_${UUID.randomUUID()}.db"

    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun enabledStateFavoritesAndOrderAreRestoredAfterRestart() = runBlocking {
        // First session: user enables an add-on, pins three modules and reorders them.
        withSession { container ->
            val registry = container.moduleRegistry
            registry.setEnabled("kiri", true)
            registry.setFavorite("tasks", true)
            registry.setFavorite("notes", true)
            registry.setFavorite("kiri", true)
            registry.reorderFavorites(listOf("kiri", "tasks", "notes"))
        }

        // Second session: everything comes back from core.db.
        withSession { container ->
            val registry = container.moduleRegistry
            assertEquals(
                setOf("tasks", "notes", "kiri"),
                registry.enabledModules.value.map { it.descriptor.id }.toSet()
            )
            assertEquals(
                listOf("kiri", "tasks", "notes"),
                registry.favoriteModules.value.map { it.descriptor.id }
            )
            assertEquals(emptyList<String>(), registry.moreModules.value.map { it.descriptor.id })
        }
    }

    @Test
    fun disabledAddOnStaysDisabledAndUnpinnedAfterRestart() = runBlocking {
        withSession { container ->
            val registry = container.moduleRegistry
            registry.setEnabled("kiri", true)
            registry.setFavorite("kiri", true)
            registry.setFavorite("tasks", true)
            registry.setEnabled("kiri", false)
        }

        withSession { container ->
            val registry = container.moduleRegistry
            assertEquals(
                setOf("tasks", "notes"),
                registry.enabledModules.value.map { it.descriptor.id }.toSet()
            )
            // Remaining favorite was compacted to slot 0 and stays there.
            assertEquals(listOf("tasks"), registry.favoriteModules.value.map { it.descriptor.id })
            assertEquals(
                0,
                registry.allModules.value.single { it.module.descriptor.id == "tasks" }.config.favoriteOrder
            )
        }
    }

    /** Simulates one app session: open core.db, build a fresh container, run [block], close. */
    private suspend fun withSession(block: suspend (AppContainer) -> Unit) {
        val database: CoreDatabase = buildCoreDatabase(coreDatabaseBuilder(context, databaseName))
        try {
            val container = AppContainer(
                coreDatabase = database,
                initialModulesFactory = { testModules() }
            )
            container.initialize()
            block(container)
        } finally {
            database.close()
        }
    }

    private fun testModules(): List<OnMindModule> = listOf(
        TestModule("tasks", ModuleCategory.CORE),
        TestModule("notes", ModuleCategory.CORE),
        TestModule("kiri", ModuleCategory.ADD_ON)
    )

    private class TestModule(id: String, category: ModuleCategory) : OnMindModule {
        override val descriptor = ModuleDescriptor(
            id = id,
            name = id,
            shortDescription = "$id test module",
            icon = ImageVector.Builder(
                name = id,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).build(),
            accentColorHex = 0xFF2196F3,
            category = category
        )

        @Composable
        override fun Content(core: CoreServices) = Unit
    }
}
