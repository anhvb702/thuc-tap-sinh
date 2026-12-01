package com.loitu.yourrefri.ui

import com.loitu.yourrefri.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SystemBarsPresentationTest {

    @Test
    fun lightThemeUsesDarkIconsAndSemiTransparentFallbackScrimForApi24() {
        val spec = systemBarStyleSpec(darkTheme = false)
        assertTrue(spec.darkIcons)
        assertEquals(0, spec.scrimArgb)
        assertEquals(EDGE_TO_EDGE_LIGHT_DARK_SCRIM, spec.darkScrimArgb)
    }

    @Test
    fun darkThemeUsesLightSystemBarIconsAndTransparentScrim() {
        val spec = systemBarStyleSpec(darkTheme = true)
        assertFalse(spec.darkIcons)
        assertEquals(0, spec.scrimArgb)
        assertEquals(0, spec.darkScrimArgb)
    }

    @Test
    fun themeModeResolutionMatchesSystemAndManualOverrides() {
        assertTrue(systemBarStyleSpec(ThemeMode.LIGHT.isDark(systemDark = true)).darkIcons)
        assertFalse(systemBarStyleSpec(ThemeMode.DARK.isDark(systemDark = false)).darkIcons)
        assertTrue(systemBarStyleSpec(ThemeMode.SYSTEM.isDark(systemDark = false)).darkIcons)
        assertFalse(systemBarStyleSpec(ThemeMode.SYSTEM.isDark(systemDark = true)).darkIcons)
    }
}
