package com.loitu.yourrefri.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppMotionTest {
    @Test
    fun handsFreeDeepSagePaletteKeepsCookingTextReadable() {
        val colors = handsFreeCookColors
        assertEquals(Color(0xFF162319), colors.background)
        assertEquals(Color(0xFF1F3023), colors.surface)
        assertEquals(Color(0xFFF7F5EF), colors.text)
        contrastAtLeast(colors.text, colors.background, 10f)
        contrastAtLeast(colors.text, colors.surface, 10f)
        contrastAtLeast(colors.text, colors.surfaceSoft, 7f)
        contrastAtLeast(colors.text, colors.primarySoft, 7f)
        contrastAtLeast(colors.muted, colors.surface, 7f)
        contrastAtLeast(colors.accentText, colors.primarySoft, 7f)
        contrastAtLeast(colors.accentText, colors.surface, 7f)
        contrastAtLeast(colors.onCta, colors.cta, 7f)
        contrastAtLeast(colors.ctaText, colors.ctaSoft, 7f)
        contrastAtLeast(colors.warnText, colors.warnSoft, 7f)
    }

    @Test
    fun rewardFabShakesOnceAndReturnsToRestAfter420Ms() {
        val animation = TargetBasedAnimation(rewardFabShakeKeyframes(true), Float.VectorConverter, 0f, 0f)
        assertEquals(420_000_000L, animation.durationNanos)
        listOf(0 to 0f, 70 to -9f, 140 to 9f, 220 to -6f, 300 to 6f, 420 to 0f).forEach { (ms, angle) ->
            assertEquals(angle, animation.getValueFromNanos(ms * 1_000_000L), "Rotation at ${ms}ms")
        }
        assertEquals(0f, animation.getValueFromNanos(500_000_000L))
    }

    @Test
    fun disabledAnimatorsSnapRewardProgressAndSkipTheShake() {
        val shake = TargetBasedAnimation(rewardFabShakeKeyframes(false), Float.VectorConverter, 0f, 0f)
        val progress = TargetBasedAnimation(rewardFabProgressSpec(false), Float.VectorConverter, 0.8f, 1f)
        assertEquals(0L, shake.durationNanos)
        assertEquals(0f, shake.getValueFromNanos(70_000_000L))
        assertEquals(0L, progress.durationNanos)
        assertEquals(1f, progress.getValueFromNanos(0L))
        val spring = TargetBasedAnimation(rewardFabProgressSpec(true), Float.VectorConverter, 0.8f, 1f)
        assertTrue(spring.durationNanos > 0L)
    }

    @Test
    fun dialogEnterScaleStartsAtInitialScaleAndSnapsWhenAnimatorsOff() {
        assertEquals(210, DIALOG_ENTER_MS)
        assertEquals(0.94f, DIALOG_INITIAL_SCALE)
        assertEquals(DIALOG_INITIAL_SCALE, dialogEnterScaleTarget(entered = false, animatorsEnabled = true))
        assertEquals(1f, dialogEnterScaleTarget(entered = true, animatorsEnabled = true))
        assertEquals(1f, dialogEnterScaleTarget(entered = false, animatorsEnabled = false))
        assertEquals(1f, dialogEnterScaleTarget(entered = true, animatorsEnabled = false))
    }

    @Test
    fun buttonPressScaleShrinksOnlyWhilePressedWithAnimatorsOn() {
        assertEquals(0.96f, BUTTON_PRESS_SCALE)
        assertEquals(BUTTON_PRESS_SCALE, buttonPressScaleTarget(pressed = true, animatorsEnabled = true))
        assertEquals(1f, buttonPressScaleTarget(pressed = false, animatorsEnabled = true))
        assertEquals(1f, buttonPressScaleTarget(pressed = true, animatorsEnabled = false))
    }

    private fun contrastAtLeast(text: Color, background: Color, minimum: Float) {
        val lighter = maxOf(text.luminance(), background.luminance())
        val darker = minOf(text.luminance(), background.luminance())
        val ratio = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue(ratio >= minimum, "Contrast for $text on $background is $ratio, expected $minimum")
    }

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
    fun cookTimerPulsesOnlyWhenLowOrDoneWithAnimatorsOn() {
        assertEquals(1.035f, TIMER_PULSE_MAX_SCALE)
        assertTrue(shouldPulseCookTimer(isLowOrDone = true, animatorsEnabled = true))
        assertFalse(shouldPulseCookTimer(isLowOrDone = false, animatorsEnabled = true))
        assertFalse(shouldPulseCookTimer(isLowOrDone = true, animatorsEnabled = false))
    }

    @Test
    fun chipColorTransitionStaysShort() {
        assertEquals(180, CHIP_COLOR_TRANSITION_MS)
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
