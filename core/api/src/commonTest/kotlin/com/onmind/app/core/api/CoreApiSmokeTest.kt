package com.onmind.app.core.api

import kotlin.test.Test
import kotlin.test.assertEquals

class CoreApiSmokeTest {

    @Test
    fun coreApiModuleIsWired() {
        assertEquals("core:api", CoreApiMarker.MODULE_NAME)
    }
}
