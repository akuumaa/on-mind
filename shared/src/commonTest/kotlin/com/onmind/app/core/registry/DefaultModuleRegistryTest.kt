package com.onmind.app.core.registry

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.onmind.app.core.DefaultCoreServices
import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.api.config.ModuleConfigRepository
import com.onmind.app.core.api.module.ModuleCategory
import com.onmind.app.core.api.module.ModuleDescriptor
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.core.config.InMemoryModuleConfigRepository
import com.onmind.app.core.event.DefaultCoreEventBus
import com.onmind.app.core.storage.InMemoryModuleStorageProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DefaultModuleRegistryTest {

    private val testIcon = ImageVector.Builder(
        name = "TestIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).build()

    private fun createRegistry(
        repo: ModuleConfigRepository = InMemoryModuleConfigRepository()
    ): DefaultModuleRegistry {
        val services = DefaultCoreServices(
            eventBus = DefaultCoreEventBus(),
            storage = InMemoryModuleStorageProvider()
        )
        return DefaultModuleRegistry(coreServices = services, configRepository = repo)
    }

    private fun fakeModule(
        id: String,
        category: ModuleCategory = ModuleCategory.ADD_ON,
        canBeDisabled: Boolean = (category == ModuleCategory.ADD_ON),
        defaultEnabled: Boolean = (category == ModuleCategory.CORE),
        requiredModuleIds: Set<String> = emptySet()
    ): FakeModule = FakeModule(
        descriptor = ModuleDescriptor(
            id = id,
            name = id.replaceFirstChar { it.uppercase() },
            shortDescription = "$id description",
            icon = testIcon,
            accentColorHex = 0xFF2196F3,
            category = category,
            canBeDisabled = canBeDisabled,
            defaultEnabled = defaultEnabled,
            requiredModuleIds = requiredModuleIds
        )
    )

    @Test
    fun registerTriggersLifecycleAndRejectsDuplicateIds() = runTest {
        val registry = createRegistry()
        val tasks = fakeModule("tasks", category = ModuleCategory.CORE)
        val kiri = fakeModule("kiri", category = ModuleCategory.ADD_ON)

        registry.register(tasks)
        registry.register(kiri)

        assertEquals(listOf("register", "enable"), tasks.lifecycleEvents)
        assertEquals(listOf("register"), kiri.lifecycleEvents)
        assertSame(tasks, registry.getModule("tasks"))
        assertEquals(listOf("tasks"), registry.enabledModules.value.map { it.descriptor.id })
        assertEquals(listOf("tasks"), registry.moreModules.value.map { it.descriptor.id })
        assertEquals(emptyList(), registry.favoriteModules.value)

        assertFailsWith<IllegalArgumentException> {
            registry.register(fakeModule("tasks", category = ModuleCategory.CORE))
        }
    }

    @Test
    fun restoresPersistedConfigAndFavoriteOrderingAcrossRestarts() = runTest {
        val repo = InMemoryModuleConfigRepository(
            initialConfigs = listOf(
                ModuleConfig("tasks", isEnabled = true, isFavorite = true, favoriteOrder = 1),
                ModuleConfig("notes", isEnabled = true, isFavorite = true, favoriteOrder = 0),
                ModuleConfig("kiri", isEnabled = true, isFavorite = false, favoriteOrder = null)
            )
        )
        val registry = createRegistry(repo)

        registry.register(fakeModule("tasks", category = ModuleCategory.CORE))
        registry.register(fakeModule("notes", category = ModuleCategory.CORE))
        registry.register(fakeModule("kiri", category = ModuleCategory.ADD_ON))

        assertEquals(listOf("notes", "tasks"), registry.favoriteModules.value.map { it.descriptor.id })
        assertEquals(listOf("kiri"), registry.moreModules.value.map { it.descriptor.id })
    }

    @Test
    fun setEnabledRespectsCanBeDisabledUnpinsFavoriteAndPersists() = runTest {
        val repo = InMemoryModuleConfigRepository()
        val registry = createRegistry(repo)
        val tasks = fakeModule("tasks", category = ModuleCategory.CORE)
        val kiri = fakeModule("kiri", category = ModuleCategory.ADD_ON)
        val pomodoro = fakeModule("pomodoro", category = ModuleCategory.ADD_ON)

        registry.register(tasks)
        registry.register(kiri)
        registry.register(pomodoro)

        // Core module with canBeDisabled = false cannot be disabled
        assertFalse(registry.setEnabled("tasks", false))
        assertTrue(registry.enabledModules.value.any { it.descriptor.id == "tasks" })

        // Enable Kiri & Pomodoro and pin both
        assertTrue(registry.setEnabled("kiri", true))
        assertTrue(registry.setEnabled("pomodoro", true))
        assertTrue(registry.setFavorite("kiri", true))
        assertTrue(registry.setFavorite("pomodoro", true))
        assertEquals(listOf("kiri", "pomodoro"), registry.favoriteModules.value.map { it.descriptor.id })

        // Disabling Kiri unpins it, compacts Pomodoro to slot 0, and triggers onDisable
        assertTrue(registry.setEnabled("kiri", false))
        assertEquals(listOf("register", "enable", "disable"), kiri.lifecycleEvents)
        assertEquals(listOf("pomodoro"), registry.favoriteModules.value.map { it.descriptor.id })
        assertEquals(0, repo.getByModuleId("pomodoro")?.favoriteOrder)
        assertEquals(false, repo.getByModuleId("kiri")?.isEnabled)
        assertEquals(false, repo.getByModuleId("kiri")?.isFavorite)
    }

    @Test
    fun enforcesFavoriteSlotLimitAndReordering() = runTest {
        val repo = InMemoryModuleConfigRepository()
        val registry = createRegistry(repo)
        val ids = listOf("tasks", "notes", "calendar", "habits")
        ids.forEach { registry.register(fakeModule(it, category = ModuleCategory.CORE)) }

        val disabledAddon = fakeModule("kiri", category = ModuleCategory.ADD_ON)
        registry.register(disabledAddon)

        // Cannot favorite a disabled module
        assertFalse(registry.setFavorite("kiri", true))

        // Pin up to MAX_FAVORITE_SLOTS (3)
        assertTrue(registry.setFavorite("tasks", true))
        assertTrue(registry.setFavorite("notes", true))
        assertTrue(registry.setFavorite("calendar", true))
        assertFalse(registry.setFavorite("habits", true))

        assertEquals(listOf("tasks", "notes", "calendar"), registry.favoriteModules.value.map { it.descriptor.id })
        assertEquals(listOf("habits"), registry.moreModules.value.map { it.descriptor.id })

        // Reorder favorites (with an unknown/non-favorite ID ignored safely)
        registry.reorderFavorites(listOf("calendar", "unknown", "tasks", "notes"))
        assertEquals(listOf("calendar", "tasks", "notes"), registry.favoriteModules.value.map { it.descriptor.id })
        assertEquals(0, repo.getByModuleId("calendar")?.favoriteOrder)
        assertEquals(1, repo.getByModuleId("tasks")?.favoriteOrder)
        assertEquals(2, repo.getByModuleId("notes")?.favoriteOrder)

        // Unpin middle favorite -> compacts remaining slots cleanly
        assertTrue(registry.setFavorite("tasks", false))
        assertEquals(listOf("calendar", "notes"), registry.favoriteModules.value.map { it.descriptor.id })
        assertEquals(listOf("tasks", "habits"), registry.moreModules.value.map { it.descriptor.id })
        assertEquals(0, repo.getByModuleId("calendar")?.favoriteOrder)
        assertEquals(1, repo.getByModuleId("notes")?.favoriteOrder)
    }

    @Test
    fun respectsRequiredModuleIdsWhenToggling() = runTest {
        val registry = createRegistry()
        val base = fakeModule("tracker", category = ModuleCategory.ADD_ON)
        val dependent = fakeModule(
            id = "companion",
            category = ModuleCategory.ADD_ON,
            requiredModuleIds = setOf("tracker")
        )

        registry.register(base)
        registry.register(dependent)

        // Cannot enable dependent while dependency is disabled
        assertFalse(registry.setEnabled("companion", true))

        assertTrue(registry.setEnabled("tracker", true))
        assertTrue(registry.setEnabled("companion", true))

        // Cannot disable dependency while dependent is still enabled
        assertFalse(registry.setEnabled("tracker", false))

        assertTrue(registry.setEnabled("companion", false))
        assertTrue(registry.setEnabled("tracker", false))
    }

    @Test
    fun unregisterRemovesAddOnTriggersLifecycleAndDeletesConfig() = runTest {
        val repo = InMemoryModuleConfigRepository()
        val registry = createRegistry(repo)
        val core = fakeModule("tasks", category = ModuleCategory.CORE)
        val addon = fakeModule("pomodoro", category = ModuleCategory.ADD_ON)

        registry.register(core)
        registry.register(addon)
        assertTrue(registry.setEnabled("pomodoro", true))
        assertTrue(registry.setFavorite("pomodoro", true))

        assertFailsWith<IllegalArgumentException> {
            registry.unregister("tasks")
        }

        registry.unregister("pomodoro")
        assertNull(registry.getModule("pomodoro"))
        assertNull(repo.getByModuleId("pomodoro"))
        assertEquals(listOf("register", "enable", "disable", "uninstall"), addon.lifecycleEvents)
        assertEquals(emptyList(), registry.favoriteModules.value)
    }

    @Test
    fun moreModulesStrictlyEqualsEnabledMinusFavoritesAcrossAllTransitions() = runTest {
        val registry = createRegistry()
        listOf("tasks", "notes", "calendar", "habits").forEach {
            registry.register(fakeModule(it, category = ModuleCategory.CORE))
        }
        registry.register(fakeModule("kiri", category = ModuleCategory.ADD_ON))

        fun assertMoreInvariant() {
            val enabledIds = registry.enabledModules.value.map { it.descriptor.id }
            val favoriteIds = registry.favoriteModules.value.map { it.descriptor.id }.toSet()
            val expectedMore = enabledIds.filterNot { it in favoriteIds }
            assertEquals(expectedMore, registry.moreModules.value.map { it.descriptor.id })
        }

        // 0 favorites
        assertMoreInvariant()

        // 1, 2, 3 favorites
        assertTrue(registry.setFavorite("tasks", true))
        assertMoreInvariant()
        assertTrue(registry.setFavorite("notes", true))
        assertMoreInvariant()
        assertTrue(registry.setEnabled("kiri", true))
        assertTrue(registry.setFavorite("kiri", true))
        assertMoreInvariant()

        // Reorder and disable a favorited add-on
        registry.reorderFavorites(listOf("kiri", "tasks", "notes"))
        assertMoreInvariant()
        assertTrue(registry.setEnabled("kiri", false))
        assertMoreInvariant()

        // Re-enable -> returns to moreModules, not automatically re-favorited
        assertTrue(registry.setEnabled("kiri", true))
        assertMoreInvariant()
        assertTrue("kiri" in registry.moreModules.value.map { it.descriptor.id })
    }

    @Test
    fun handlesUnknownModuleIdsAndIdempotentTogglesWithoutDuplicateCallbacks() = runTest {
        val registry = createRegistry()
        val kiri = fakeModule("kiri", category = ModuleCategory.ADD_ON)
        registry.register(kiri)

        assertFalse(registry.setEnabled("nonexistent", true))
        assertFalse(registry.setFavorite("nonexistent", true))
        assertNull(registry.getModule("nonexistent"))

        // Idempotent disable when already disabled -> no onDisable()
        assertTrue(registry.setEnabled("kiri", false))
        assertEquals(listOf("register"), kiri.lifecycleEvents)

        // Enable twice -> onEnable() invoked only once
        assertTrue(registry.setEnabled("kiri", true))
        assertTrue(registry.setEnabled("kiri", true))
        assertEquals(listOf("register", "enable"), kiri.lifecycleEvents)
    }

    @Test
    fun sanitizesPersistedDisabledConfigForNonDisableableCoreModule() = runTest {
        val repo = InMemoryModuleConfigRepository(
            initialConfigs = listOf(
                ModuleConfig(moduleId = "tasks", isEnabled = false)
            )
        )
        val registry = createRegistry(repo)
        val tasks = fakeModule("tasks", category = ModuleCategory.CORE)

        registry.register(tasks)

        assertEquals(listOf("tasks"), registry.enabledModules.value.map { it.descriptor.id })
        assertEquals(true, repo.getByModuleId("tasks")?.isEnabled)
        assertEquals(listOf("register", "enable"), tasks.lifecycleEvents)
    }

    // --- Persistence failure handling (#35) ---------------------------------------------------

    @Test
    fun failedWriteWhenEnablingKeepsModuleDisabledAndSkipsLifecycle() = runTest {
        val repo = FailingModuleConfigRepository()
        val registry = createRegistry(repo)
        val kiri = fakeModule("kiri")
        registry.register(kiri)

        repo.failWrites = true
        assertFailsWith<IllegalStateException> { registry.setEnabled("kiri", true) }

        assertTrue(registry.enabledModules.value.isEmpty())
        assertEquals(false, registry.allModules.value.single().config.isEnabled)
        assertEquals(listOf("register"), kiri.lifecycleEvents)

        // Registry stays usable once the storage works again.
        repo.failWrites = false
        assertTrue(registry.setEnabled("kiri", true))
        assertEquals(listOf("kiri"), registry.enabledModules.value.map { it.descriptor.id })
        assertEquals(true, repo.getByModuleId("kiri")?.isEnabled)
    }

    @Test
    fun failedWriteWhenDisablingFavoriteKeepsModuleEnabledAndPinned() = runTest {
        val repo = FailingModuleConfigRepository()
        val registry = createRegistry(repo)
        val kiri = fakeModule("kiri", defaultEnabled = true)
        registry.register(kiri)
        assertTrue(registry.setFavorite("kiri", true))

        repo.failWrites = true
        assertFailsWith<IllegalStateException> { registry.setEnabled("kiri", false) }

        assertEquals(listOf("kiri"), registry.favoriteModules.value.map { it.descriptor.id })
        val config = registry.allModules.value.single().config
        assertEquals(ModuleConfig(moduleId = "kiri", isEnabled = true, isFavorite = true, favoriteOrder = 0), config)
        assertEquals(listOf("register", "enable"), kiri.lifecycleEvents)
    }

    @Test
    fun failedWriteWhenPinningKeepsModuleUnpinned() = runTest {
        val repo = FailingModuleConfigRepository()
        val registry = createRegistry(repo)
        registry.register(fakeModule("tasks", category = ModuleCategory.CORE))

        repo.failWrites = true
        assertFailsWith<IllegalStateException> { registry.setFavorite("tasks", true) }

        assertTrue(registry.favoriteModules.value.isEmpty())
        assertEquals(listOf("tasks"), registry.moreModules.value.map { it.descriptor.id })
        assertEquals(false, registry.allModules.value.single().config.isFavorite)
    }

    @Test
    fun failedWriteWhenReorderingKeepsPreviousOrder() = runTest {
        val repo = FailingModuleConfigRepository()
        val registry = createRegistry(repo)
        registry.register(fakeModule("tasks", category = ModuleCategory.CORE))
        registry.register(fakeModule("notes", category = ModuleCategory.CORE))
        assertTrue(registry.setFavorite("tasks", true))
        assertTrue(registry.setFavorite("notes", true))

        repo.failWrites = true
        assertFailsWith<IllegalStateException> { registry.reorderFavorites(listOf("notes", "tasks")) }

        assertEquals(listOf("tasks", "notes"), registry.favoriteModules.value.map { it.descriptor.id })
        assertEquals(
            listOf(0, 1),
            listOf("tasks", "notes").map { id ->
                registry.allModules.value.single { it.module.descriptor.id == id }.config.favoriteOrder
            }
        )
    }

    @Test
    fun failedWriteWhenUnregisteringKeepsModuleRegistered() = runTest {
        val repo = FailingModuleConfigRepository()
        val registry = createRegistry(repo)
        val kiri = fakeModule("kiri", defaultEnabled = true)
        registry.register(kiri)

        repo.failWrites = true
        assertFailsWith<IllegalStateException> { registry.unregister("kiri") }

        assertSame(kiri, registry.getModule("kiri"))
        assertEquals(listOf("kiri"), registry.enabledModules.value.map { it.descriptor.id })
        assertEquals(listOf("register", "enable"), kiri.lifecycleEvents)
    }

    /** In-memory repository whose write operations can be switched to fail. */
    private class FailingModuleConfigRepository(
        private val delegate: InMemoryModuleConfigRepository = InMemoryModuleConfigRepository()
    ) : ModuleConfigRepository by delegate {
        var failWrites: Boolean = false

        private fun checkWritable() = check(!failWrites) { "Simulated storage failure" }

        override suspend fun upsert(config: ModuleConfig) {
            checkWritable()
            delegate.upsert(config)
        }

        override suspend fun upsertAll(configs: List<ModuleConfig>) {
            checkWritable()
            delegate.upsertAll(configs)
        }

        override suspend fun deleteByModuleId(moduleId: String) {
            checkWritable()
            delegate.deleteByModuleId(moduleId)
        }
    }

    private class FakeModule(
        override val descriptor: ModuleDescriptor
    ) : OnMindModule {
        val lifecycleEvents = mutableListOf<String>()

        @Composable
        override fun Content(core: CoreServices) = Unit

        override suspend fun onRegister(core: CoreServices) {
            lifecycleEvents.add("register")
        }

        override suspend fun onEnable(core: CoreServices) {
            lifecycleEvents.add("enable")
        }

        override suspend fun onDisable() {
            lifecycleEvents.add("disable")
        }

        override suspend fun onUninstall() {
            lifecycleEvents.add("uninstall")
        }
    }
}
