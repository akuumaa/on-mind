package com.onmind.app.core.config

import com.onmind.app.core.api.config.ModuleConfig
import com.onmind.app.core.api.config.ModuleConfigRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lightweight in-memory [ModuleConfigRepository] fallback.
 *
 * Allows [com.onmind.app.core.registry.DefaultModuleRegistry] to run and be unit-tested
 * immediately before TS-02 plugs in the Room-backed implementation from `:core:data`.
 */
class InMemoryModuleConfigRepository(
    initialConfigs: List<ModuleConfig> = emptyList()
) : ModuleConfigRepository {

    private val mutex = Mutex()
    private val configs = linkedMapOf<String, ModuleConfig>().apply {
        initialConfigs.forEach { put(it.moduleId, it) }
    }
    private val state = MutableStateFlow(configs.values.toList())

    override fun observeAll(): Flow<List<ModuleConfig>> = state.asStateFlow()

    override suspend fun getAll(): List<ModuleConfig> = mutex.withLock {
        configs.values.toList()
    }

    override suspend fun getByModuleId(moduleId: String): ModuleConfig? = mutex.withLock {
        configs[moduleId]
    }

    override suspend fun upsert(config: ModuleConfig) {
        mutex.withLock {
            configs[config.moduleId] = config
            state.value = configs.values.toList()
        }
    }

    override suspend fun upsertAll(configs: List<ModuleConfig>) {
        if (configs.isEmpty()) return
        mutex.withLock {
            configs.forEach { this.configs[it.moduleId] = it }
            state.value = this.configs.values.toList()
        }
    }

    override suspend fun deleteByModuleId(moduleId: String) {
        mutex.withLock {
            if (configs.remove(moduleId) != null) {
                state.value = configs.values.toList()
            }
        }
    }
}
