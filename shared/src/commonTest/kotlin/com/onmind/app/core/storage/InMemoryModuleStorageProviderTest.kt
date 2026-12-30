package com.onmind.app.core.storage

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InMemoryModuleStorageProviderTest {

    @Test
    fun isolatesKeyValueStoresAndDatabasePathsPerModuleId() = runTest {
        val provider = InMemoryModuleStorageProvider(basePath = "mem")

        assertEquals("mem/onmind_module_tasks.db", provider.databasePathFor("tasks"))
        assertEquals("mem/onmind_module_kiri.db", provider.databasePathFor("kiri"))

        val sampleStore = provider.keyValueStore("sample")
        val kiriStore = provider.keyValueStore("kiri")

        sampleStore.putInt("counter", 10)
        kiriStore.putInt("counter", 99)

        // Same key across different modules never collides
        assertEquals(10, sampleStore.getInt("counter"))
        assertEquals(99, kiriStore.getInt("counter"))
        assertTrue(provider.storageSizeBytes("sample") > 0L)
        assertEquals(0L, provider.storageSizeBytes("unused"))

        // Verify all primitive operations
        sampleStore.putString("label", "hello")
        sampleStore.putBoolean("flag", true)
        sampleStore.putLong("ts", 123456789L)
        assertEquals("hello", sampleStore.getString("label"))
        assertEquals(true, sampleStore.getBoolean("flag"))
        assertEquals(123456789L, sampleStore.getLong("ts"))

        sampleStore.remove("label")
        assertNull(sampleStore.getString("label"))

        sampleStore.clear()
        assertEquals(0, sampleStore.getInt("counter"))
        // Clearing sampleStore must not affect kiriStore
        assertEquals(99, kiriStore.getInt("counter"))
    }
}
