package com.loitu.yourrefri.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

internal const val SCREEN_TRANSITION_MS = 200
internal const val SCREEN_SLIDE_DIVISOR = 14

internal fun screenTransitionDurationMs(animatorsEnabled: Boolean): Int =
    if (animatorsEnabled) SCREEN_TRANSITION_MS else 0

internal fun screenSlideSign(isForward: Boolean): Int = if (isForward) 1 else -1

internal enum class KitchenTimeMood { MORNING, NOON, EVENING }

internal fun kitchenTimeMoodForHour(hour: Int): KitchenTimeMood = when (hour) {
    in 5..10 -> KitchenTimeMood.MORNING
    in 11..16 -> KitchenTimeMood.NOON
    else -> KitchenTimeMood.EVENING
}

internal fun bottomBarTranslucentAlpha(isDark: Boolean): Float = if (isDark) 0.92f else 0.94f

internal fun standardScreenContentTransform(
    isForward: Boolean,
    animatorsEnabled: Boolean,
): ContentTransform {
    val duration = screenTransitionDurationMs(animatorsEnabled)
    if (duration == 0) return EnterTransition.None togetherWith ExitTransition.None

    val sign = screenSlideSign(isForward)
    val fade = tween<Float>(duration, easing = FastOutSlowInEasing)
    val slide = tween<IntOffset>(duration, easing = FastOutSlowInEasing)
    val enter = fadeIn(fade) + slideInHorizontally(slide) { width ->
        sign * width / SCREEN_SLIDE_DIVISOR
    }
    val exit = fadeOut(fade) + slideOutHorizontally(slide) { width ->
        -sign * width / SCREEN_SLIDE_DIVISOR
    }
    return enter togetherWith exit
}
