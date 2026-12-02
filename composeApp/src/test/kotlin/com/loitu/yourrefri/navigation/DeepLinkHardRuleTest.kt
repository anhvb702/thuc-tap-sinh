package com.loitu.yourrefri.navigation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** MainScaffold chỉ đọc navState; mọi phép gán tab/màn toàn màn hình phải đi qua AppNavReducer. */
class DeepLinkHardRuleTest {
    private val assignment = Regex("""\b(currentTab|fullScreenRoute)\s*=(?!=)""")

    @Test fun mainScaffoldNeverAssignsTabOrFullScreenDirectly() {
        val hits = assignment.findAll(scaffoldSource()).map { it.value }.toList()
        assertEquals(emptyList<String>(), hits)
    }

    @Test fun mainScaffoldReadsStateThroughNavState() {
        val source = scaffoldSource()
        assertTrue(source.contains("navState.tab"))
        assertTrue(source.contains("AppNavReducer."))
    }

    @Test fun regexCatchesAssignmentsButNotComparisons() {
        assertTrue(assignment.containsMatchIn("currentTab = NavTab.HOME"))
        assertTrue(assignment.containsMatchIn("fullScreenRoute=null"))
        assertFalse(assignment.containsMatchIn("if (fullScreenRoute == null)"))
        assertFalse(assignment.containsMatchIn("navState.fullScreenRoute != null"))
    }

    private fun scaffoldSource(): String {
        val relative = "src/main/kotlin/com/loitu/yourrefri/ui/MainScaffold.kt"
        return listOf(File(relative), File("composeApp", relative)).first { it.isFile }.readText()
    }
}
