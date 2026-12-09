package com.loitu.yourrefri.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import kotlin.test.Test
import kotlin.test.assertEquals

class AppMotionTest {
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
