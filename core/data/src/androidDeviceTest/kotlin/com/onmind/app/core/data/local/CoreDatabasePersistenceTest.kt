package com.onmind.app.core.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onmind.app.core.data.repository.RoomExampleRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CoreDatabasePersistenceTest {

    @Test
    fun dataPersistsAfterReopeningDatabase() = runBlocking {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val databaseName = "test_${UUID.randomUUID()}.db"
        val expectedValue = "Persistence test"

        try {
            val database = buildCoreDatabase(
                coreDatabaseBuilder(context, databaseName)
            )

            val id = try {
                val repository = RoomExampleRepository(
                    database.exampleDao()
                )

                val insertedId = repository.insert(expectedValue)
                val entity = repository.getById(insertedId)

                assertEquals(expectedValue, entity?.value)

                insertedId
            } finally {
                database.close()
            }

            val reopenedDatabase = buildCoreDatabase(
                coreDatabaseBuilder(context, databaseName)
            )

            try {
                val repository = RoomExampleRepository(
                    reopenedDatabase.exampleDao()
                )

                val entity = repository.getById(id)

                assertEquals(expectedValue, entity?.value)
            } finally {
                reopenedDatabase.close()
            }

        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}