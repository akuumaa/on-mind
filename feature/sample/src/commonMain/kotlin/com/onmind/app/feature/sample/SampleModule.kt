package com.onmind.app.feature.sample

import androidx.compose.runtime.Composable
import com.onmind.app.core.api.CoreServices
import com.onmind.app.core.api.module.ModuleCategory
import com.onmind.app.core.api.module.ModuleDescriptor
import com.onmind.app.core.api.module.OnMindModule
import com.onmind.app.feature.sample.internal.SampleDashboardWidget
import com.onmind.app.feature.sample.internal.SampleIconFactory
import com.onmind.app.feature.sample.internal.SampleLifecycleTracker
import com.onmind.app.feature.sample.internal.SampleScreen
import com.onmind.app.feature.sample.internal.SampleStateStore

/**
 * Minimal verification add-on module proving TS-01 encapsulation (NF05, NF10, F09).
 *
 * This class is the **only** public symbol exposed by `:feature:sample`; all UI,
 * state, icon, and lifecycle helper classes remain `internal`.
 */
class SampleModule : OnMindModule {

    private val stateStore = SampleStateStore()
    private val lifecycleTracker = SampleLifecycleTracker()

    /** Read-only snapshot of recorded lifecycle callbacks for verification tests. */
    val lifecycleHistory: List<String>
        get() = lifecycleTracker.events.value

    override val descriptor: ModuleDescriptor = ModuleDescriptor(
        id = MODULE_ID,
        name = "Sample",
        shortDescription = "Minimal architecture verification module",
        detailsDescription = "Verifies module registration, scoped storage, CoreEventBus publishing, and lifecycle hooks.",
        version = "1.0.0",
        icon = SampleIconFactory.icon,
        accentColorHex = 0xFF673AB7,
        category = ModuleCategory.ADD_ON
    )

    @Composable
    override fun Content(core: CoreServices) {
        SampleScreen(
            core = core,
            stateStore = stateStore,
            lifecycleTracker = lifecycleTracker
        )
    }

    override val dashboardWidget: (@Composable (core: CoreServices, onOpenModule: () -> Unit) -> Unit) =
        { core, onOpenModule ->
            SampleDashboardWidget(
                core = core,
                stateStore = stateStore,
                onOpenModule = onOpenModule
            )
        }

    override suspend fun onRegister(core: CoreServices) {
        lifecycleTracker.record(EVENT_REGISTER)
    }

    override suspend fun onEnable(core: CoreServices) {
        lifecycleTracker.record(EVENT_ENABLE)
    }

    override suspend fun onDisable() {
        // Data retention rule (F09): never delete stored counter data on disable.
        lifecycleTracker.record(EVENT_DISABLE)
    }

    override suspend fun onUninstall() {
        lifecycleTracker.record(EVENT_UNINSTALL)
    }

    companion object {
        const val MODULE_ID: String = "sample"
        const val EVENT_REGISTER: String = "onRegister"
        const val EVENT_ENABLE: String = "onEnable"
        const val EVENT_DISABLE: String = "onDisable"
        const val EVENT_UNINSTALL: String = "onUninstall"
    }
}
