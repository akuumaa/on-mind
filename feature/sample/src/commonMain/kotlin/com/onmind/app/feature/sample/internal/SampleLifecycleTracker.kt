package com.onmind.app.feature.sample.internal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Internal tracker recording lifecycle callbacks invoked by `ModuleRegistry`.
 */
internal class SampleLifecycleTracker {
    private val _events = MutableStateFlow<List<String>>(emptyList())
    val events: StateFlow<List<String>> = _events.asStateFlow()

    fun record(event: String) {
        _events.value = _events.value + event
    }
}
