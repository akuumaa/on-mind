package com.onmind.app

import android.app.Application
import com.onmind.app.core.AppContainer
import com.onmind.app.core.createAndroidAppContainer

/**
 * Android process entry point holding the single [AppContainer] (composition root).
 *
 * Living in the Application instead of the Activity keeps the Core database and module
 * registry alive across configuration changes and replaces the former global
 * `DatabaseProvider` singleton.
 */
class OnMindApplication : Application() {

    val appContainer: AppContainer by lazy { createAndroidAppContainer(this) }
}
