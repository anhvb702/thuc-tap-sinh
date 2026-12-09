package com.loitu.yourrefri.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppMotionTest {
    @Test
    fun heroAccentChangesWithMoodAndKeepsTextReadable() {
        for (isDark in listOf(false, true)) {
            val colors = appColorsFor(isDark)
            val morning = heroCardAccentTint(KitchenTimeMood.MORNING, isDark)
            val noon = heroCardAccentTint(KitchenTimeMood.NOON, isDark)
            val evening = heroCardAccentTint(KitchenTimeMood.EVENING, isDark)
            assertEquals(3, setOf(morning, noon, evening).size)
            assertTrue(morning.red > morning.green && morning.green > morning.blue)
            assertTrue(noon.green > noon.red && noon.green > noon.blue)
            assertTrue(evening.green < morning.green && evening.red > evening.green)
            for (tint in listOf(morning, noon, evening)) {
                assertTrue(tint.alpha in (if (isDark) 0.07f..0.09f else 0.13f..0.15f))
                val background = tint.compositeOver(colors.surface).luminance()
                for (text in listOf(colors.text, colors.muted)) {
                    val foreground = text.luminance()
                    val ratio = (maxOf(foreground, background) + 0.05f) /
                        (minOf(foreground, background) + 0.05f)
                    assertTrue(ratio >= 4.5f, "Contrast ratio $ratio in dark mode: $isDark")
                }
            }
        }
    }

    @Test
    fun odometerDirectionHandlesIncreasingDecreasingAndEqualNumbers() {
        assertEquals(1, odometerSlideSign(Int.MAX_VALUE, Int.MIN_VALUE))
        assertEquals(-1, odometerSlideSign(Int.MIN_VALUE, Int.MAX_VALUE))
        assertEquals(0, odometerSlideSign(4, 4))
    }

    @Test
    fun cardScaleShrinksOnlyWhenPressedWithAnimatorsEnabled() {
        assertEquals(0.96f, cardPressSpringScale(pressed = true, animatorsEnabled = true))
        assertEquals(1f, cardPressSpringScale(pressed = false, animatorsEnabled = true))
        assertEquals(1f, cardPressSpringScale(pressed = true, animatorsEnabled = false))
        assertEquals(1f, cardPressSpringScale(pressed = false, animatorsEnabled = false))
    }

    @Test
    fun disabledAnimatorsUseNoOdometerTransitions() {
        for (target in 2..4) {
            val transform = odometerNumberTransform(target, initial = 3, animatorsEnabled = false)
            assertEquals(EnterTransition.None, transform.targetContentEnter)
            assertEquals(ExitTransition.None, transform.initialContentExit)
        }
    }

    @Test
    fun screenTransitionDurationFollowsAnimatorSetting() {
        assertEquals(200, screenTransitionDurationMs(animatorsEnabled = true))
        assertEquals(0, screenTransitionDurationMs(animatorsEnabled = false))
    }

    @Test
    fun screenSlideReversesOnBack() {
        assertEquals(1, screenSlideSign(isForward = true))
        assertEquals(-1, screenSlideSign(isForward = false))
    }

    @Test
    fun timeMoodChangesAtTheKitchenHourBoundaries() {
        listOf(
            0 to KitchenTimeMood.EVENING,
            4 to KitchenTimeMood.EVENING,
            5 to KitchenTimeMood.MORNING,
            10 to KitchenTimeMood.MORNING,
            11 to KitchenTimeMood.NOON,
            16 to KitchenTimeMood.NOON,
            17 to KitchenTimeMood.EVENING,
            23 to KitchenTimeMood.EVENING,
        ).forEach { (hour, expected) ->
            assertEquals(expected, kitchenTimeMoodForHour(hour), "Hour $hour")
        }
    }

    @Test
    fun bottomBarAlphaFollowsTheme() {
        assertEquals(0.94f, bottomBarTranslucentAlpha(isDark = false))
        assertEquals(0.92f, bottomBarTranslucentAlpha(isDark = true))
    }

    @Test
    fun disabledAnimatorsUseNoScreenTransitions() {
        listOf(true, false).forEach { isForward ->
            val transform = standardScreenContentTransform(isForward, animatorsEnabled = false)
            assertEquals(EnterTransition.None, transform.targetContentEnter)
            assertEquals(ExitTransition.None, transform.initialContentExit)
        }
    }
}
