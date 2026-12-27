package com.onmind.app.feature.sample.internal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Internal icon factory for the sample verification module.
 * Kept `internal` so no other Gradle module can depend on sample internals.
 */
internal object SampleIconFactory {
    val icon: ImageVector by lazy {
        ImageVector.Builder(
            name = "SampleModuleIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(15f, 9f)
                lineTo(22f, 12f)
                lineTo(15f, 15f)
                lineTo(12f, 22f)
                lineTo(9f, 15f)
                lineTo(2f, 12f)
                lineTo(9f, 9f)
                close()
            }
        }.build()
    }
}
