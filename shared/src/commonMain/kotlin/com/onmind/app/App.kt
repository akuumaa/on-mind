package com.onmind.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.onmind.app.core.AppContainer
import com.onmind.app.ui.ThemePreviewScreen
import com.onmind.app.ui.theme.OnMindTheme

@Composable
@Preview
fun App(
    appContainer: AppContainer = remember { AppContainer() }
) {
    var darkTheme by remember { mutableStateOf(false) }

    LaunchedEffect(appContainer) {
        appContainer.initialize()
    }

    OnMindTheme(darkTheme = darkTheme) {
        ThemePreviewScreen(
            darkTheme = darkTheme,
            onThemeToggle = { darkTheme = !darkTheme }
        )
    }
}
