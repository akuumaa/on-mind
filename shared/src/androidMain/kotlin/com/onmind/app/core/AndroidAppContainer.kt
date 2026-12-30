package com.onmind.app.core

import android.content.Context
import com.onmind.app.core.data.local.buildCoreDatabase
import com.onmind.app.core.data.local.coreDatabaseBuilder

/**
 * Creates the Android [AppContainer] with platform-backed persistence.
 *
 * Call this exactly once per process (from the `Application` class) so that only one
 * [com.onmind.app.core.data.local.CoreDatabase] instance exists, even across Activity
 * recreation (e.g. screen rotation).
 */
fun createAndroidAppContainer(context: Context): AppContainer =
    AppContainer(
        coreDatabase = buildCoreDatabase(coreDatabaseBuilder(context.applicationContext))
    )
