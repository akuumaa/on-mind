package com.onmind.app.feature.sample.internal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onmind.app.core.api.CoreServices
import kotlinx.coroutines.launch

@Composable
internal fun SampleScreen(
    core: CoreServices,
    stateStore: SampleStateStore,
    lifecycleTracker: SampleLifecycleTracker
) {
    val scope = rememberCoroutineScope()
    var counter by remember { mutableIntStateOf(0) }
    val lifecycleEvents by lifecycleTracker.events.collectAsState()

    LaunchedEffect(core) {
        counter = stateStore.readCounter(core)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Sample Verification Module",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Persisted counter: $counter",
            style = MaterialTheme.typography.bodyLarge
        )
        Button(
            onClick = {
                scope.launch {
                    counter = stateStore.incrementAndPublish(core)
                }
            }
        ) {
            Text("Increment & Publish Event")
        }
        Text(
            text = "Lifecycle calls: ${lifecycleEvents.joinToString(" -> ").ifEmpty { "none" }}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
internal fun SampleDashboardWidget(
    core: CoreServices,
    stateStore: SampleStateStore,
    onOpenModule: () -> Unit
) {
    var counter by remember { mutableIntStateOf(0) }

    LaunchedEffect(core) {
        counter = stateStore.readCounter(core)
    }

    Card(
        onClick = onOpenModule,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Sample Module",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Counter: $counter (tap to open)",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
