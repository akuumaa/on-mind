package com.onmind.app.core.api.module

import androidx.compose.runtime.Composable
import com.onmind.app.core.api.CoreServices

/**
 * Standardized contract implemented by every core and add-on module in OnMind (TS-01, NF05, NF10).
 *
 * Encapsulation rule:
 * Each feature Gradle module (`:feature:*`) should expose only its single `OnMindModule`
 * implementation class as `public`; all Entities, DAOs, ViewModels, repositories, and
 * internal Composables must remain `internal`.
 */
interface OnMindModule {

    /** Static metadata describing this module. */
    val descriptor: ModuleDescriptor

    /**
     * Main full-screen UI entry point rendered when the user opens this module.
     *
     * @param core Controlled gateway to core services (events, scoped storage).
     */
    @Composable
    fun Content(core: CoreServices)

    /**
     * Optional compact widget rendered on the "Übersicht" (Home) dashboard.
     * Return `null` if this module does not contribute a dashboard card.
     */
    val dashboardWidget: (@Composable (core: CoreServices, onOpenModule: () -> Unit) -> Unit)?
        get() = null

    /**
     * Called once when the module is registered in the `ModuleRegistry`.
     * Keep this lightweight: store references if needed, but do not open databases or
     * start background listeners here (wait for [onEnable] or lazy first access).
     */
    suspend fun onRegister(core: CoreServices) {}

    /**
     * Called when the module transitions into the enabled state (including on app startup
     * if persisted as enabled). Start event subscriptions or background observers here.
     */
    suspend fun onEnable(core: CoreServices) {}

    /**
     * Called when the user disables this module.
     *
     * **Data Retention Contract (F09):**
     * Implementations MUST NOT delete persisted user data or database files when disabled.
     * Use this hook strictly to cancel coroutine jobs/event listeners and close open
     * database connections to release memory until the module is re-enabled.
     */
    suspend fun onDisable() {}

    /**
     * Optional hook called when a catalog-installed add-on module is uninstalled (US-04).
     * Clean up downloaded package assets or cached configuration here.
     */
    suspend fun onUninstall() {}

    /**
     * Reports approximate local storage usage in bytes for display in Module Management.
     * Defaults to delegating to [CoreServices.storage] for this module's ID.
     */
    suspend fun getStorageUsageBytes(core: CoreServices): Long =
        core.storage.storageSizeBytes(descriptor.id)
}
