package com.onmind.app.core.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.onmind.app.core.api.event.CoreEvent
import com.onmind.app.core.api.event.CoreEventBus
import com.onmind.app.core.api.module.ModuleCategory
import com.onmind.app.core.api.module.ModuleDescriptor
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.core.api.storage.ModuleKeyValueStore
import com.onmind.app.core.api.storage.ModuleStorageProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoreContractsTest {

    private val testIcon = ImageVector.Builder(
        name = "SampleIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).build()

    @Test
    fun moduleStorageProviderBuildsScopedDatabaseNameAndDelegatesSize() = runTest {
        val fakeStorage = object : ModuleStorageProvider {
            override fun databasePathFor(moduleId: String): String = "/local/${databaseNameFor(moduleId)}"
            override fun keyValueStore(moduleId: String): ModuleKeyValueStore = error("Unused in test")
            override suspend fun storageSizeBytes(moduleId: String): Long = 4096L
        }
        val fakeCore = object : CoreServices {
            override val eventBus: CoreEventBus = object : CoreEventBus {
                private val _events = MutableSharedFlow<CoreEvent>()
                override val events: SharedFlow<CoreEvent> = _events.asSharedFlow()
                override suspend fun publish(event: CoreEvent) {
                    _events.emit(event)
                }
            }
            override val storage: ModuleStorageProvider = fakeStorage
        }

        val module = object : OnMindModule {
            override val descriptor = ModuleDescriptor(
                id = "sample",
                name = "Sample",
                shortDescription = "Test module",
                icon = testIcon,
                accentColorHex = 0xFF673AB7,
                category = ModuleCategory.ADD_ON
            )

            @Composable
            override fun Content(core: CoreServices) = Unit
        }

        assertEquals("onmind_module_sample.db", fakeStorage.databaseNameFor("sample"))
        assertEquals("/local/onmind_module_sample.db", fakeStorage.databasePathFor("sample"))
        assertNull(module.dashboardWidget)
        assertEquals(4096L, module.getStorageUsageBytes(fakeCore))

        // Default lifecycle hooks are safe no-ops
        module.onRegister(fakeCore)
        module.onEnable(fakeCore)
        module.onDisable()
        module.onUninstall()
    }

    @Test
    fun coreEventsSupportExhaustiveHandling() {
        val events: List<CoreEvent> = listOf(
            CoreEvent.TaskCompleted(taskId = 1L, completed = true),
            CoreEvent.HabitLogged(habitId = 2L, completedToday = 2, totalToday = 3),
            CoreEvent.NoteCreated(noteId = 3L),
            CoreEvent.EventCreated(eventId = 4L)
        )

        val sources = events.map { event ->
            when (event) {
                is CoreEvent.TaskCompleted -> event.sourceModuleId
                is CoreEvent.HabitLogged -> event.sourceModuleId
                is CoreEvent.NoteCreated -> event.sourceModuleId
                is CoreEvent.EventCreated -> event.sourceModuleId
            }
        }

        assertEquals(listOf("tasks", "habits", "notes", "calendar"), sources)
    }
}
