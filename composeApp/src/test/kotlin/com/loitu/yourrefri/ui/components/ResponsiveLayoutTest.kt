package com.loitu.yourrefri.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ResponsiveLayoutTest {
    @Test
    fun adaptiveGridColumnsFollowsBreakpoints() {
        mapOf(320 to 2, 360 to 2, 599 to 2, 600 to 3, 839 to 3, 840 to 4, 1024 to 4).forEach { (width, expected) ->
            assertEquals(expected, adaptiveGridColumns(width), "width=$width")
        }
    }
}
