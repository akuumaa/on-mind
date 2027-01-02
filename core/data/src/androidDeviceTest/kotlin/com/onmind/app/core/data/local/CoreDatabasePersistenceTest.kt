package com.onmind.app.core.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.data.repository.createModuleConfigRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Verifies that module configurations stored in the real Room/SQLite `core.db` survive
 * closing and reopening the database (#35, F08, NF04).
 *
 * Each test uses its own database file to avoid touching application data.
 */
@RunWith(AndroidJUnit4::class)
class CoreDatabasePersistenceTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun openDatabase(name: String): CoreDatabase =
        buildCoreDatabase(coreDatabaseBuilder(context, name))

    @Test
    fun moduleConfigsPersistAfterReopeningDatabase() = runBlocking {
        val databaseName = "test_${UUID.randomUUID()}.db"
        val expected = listOf(
            ModuleConfig(moduleId = "calendar", isEnabled = true, isFavorite = true, favoriteOrder = 1),
            ModuleConfig(moduleId = "kiri", isEnabled = false),
            ModuleConfig(moduleId = "tasks", isEnabled = true, isFavorite = true, favoriteOrder = 0)
        )

        try {
            val database = openDatabase(databaseName)
            try {
                database.createModuleConfigRepository().upsertAll(expected)
            } finally {
                database.close()
            }

            val reopened = openDatabase(databaseName)
            try {
                assertEquals(expected, reopened.createModuleConfigRepository().getAll())
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun deletedModuleConfigStaysDeletedAfterReopeningDatabase() = runBlocking {
        val databaseName = "test_${UUID.randomUUID()}.db"

        try {
            val database = openDatabase(databaseName)
            try {
                val repository = database.createModuleConfigRepository()
                repository.upsert(ModuleConfig(moduleId = "kiri", isEnabled = true))
                repository.deleteByModuleId("kiri")
            } finally {
                database.close()
            }

            val reopened = openDatabase(databaseName)
            try {
                assertNull(reopened.createModuleConfigRepository().getByModuleId("kiri"))
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}
