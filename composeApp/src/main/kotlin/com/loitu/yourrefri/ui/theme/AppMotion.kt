package com.loitu.yourrefri.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset

internal const val SCREEN_TRANSITION_MS = 200
internal const val SCREEN_SLIDE_DIVISOR = 14

internal val HANDS_FREE_DEEP_SAGE = Color(0xFF162319)
internal val handsFreeCookColors = DarkAppColors.run {
    AppColors(
        isDark = true,
        background = HANDS_FREE_DEEP_SAGE,
        surface = Color(0xFF1F3023),
        surfaceSoft = surfaceSoft,
        primarySoft = primarySoft,
        primary = primary,
        onPrimary = onPrimary,
        brand = brand,
        text = WarmIvory,
        muted = SoftGreen,
        accentText = SoftGreen,
        line = SageGreen,
        warn = warn,
        warnSoft = warnSoft,
        warnText = warnText,
        beigeSoft = beigeSoft,
        beigeText = beigeText,
        snackbar = snackbar,
        onSnackbar = onSnackbar,
        snackbarAction = snackbarAction,
        cta = cta,
        onCta = onCta,
        ctaSoft = ctaSoft,
        ctaText = ctaText,
        primaryEdge = primaryEdge,
        ctaEdge = ctaEdge,
        badgeRed = badgeRed,
        navContainer = navContainer,
        navUnselected = navUnselected,
        notifyHeroStart = notifyHeroStart,
        notifyHeroEnd = notifyHeroEnd,
        notifyHeroOn = notifyHeroOn,
        notifyHeroBadgeBg = notifyHeroBadgeBg,
    )
}

internal fun rewardFabProgressSpec(animatorsEnabled: Boolean): FiniteAnimationSpec<Float> =
    if (animatorsEnabled) spring(stiffness = Spring.StiffnessMediumLow) else snap()

internal fun rewardFabShakeKeyframes(animatorsEnabled: Boolean): FiniteAnimationSpec<Float> {
    if (!animatorsEnabled) return snap()
    return keyframes {
        durationMillis = 420
        0f at 0
        -9f at 70
        9f at 140
        -6f at 220
        6f at 300
        0f at 420
    }
}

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

internal fun heroCardAccentTint(mood: KitchenTimeMood, isDark: Boolean): Color {
    val tint = when (mood) {
        KitchenTimeMood.MORNING -> WarmBeige
        KitchenTimeMood.NOON -> SoftGreen
        KitchenTimeMood.EVENING -> lerp(WarmBeige, Terracotta, 0.35f)
    }
    return tint.copy(alpha = if (isDark) 0.08f else 0.14f)
}

internal fun odometerSlideSign(target: Int, initial: Int): Int = target.compareTo(initial)

internal fun cardPressSpringScale(pressed: Boolean, animatorsEnabled: Boolean): Float =
    if (pressed && animatorsEnabled) 0.96f else 1f

internal fun odometerNumberTransform(target: Int, initial: Int, animatorsEnabled: Boolean): ContentTransform {
    val sign = odometerSlideSign(target, initial)
    if (!animatorsEnabled || sign == 0) return EnterTransition.None togetherWith ExitTransition.None

    val fade = tween<Float>(160, easing = FastOutSlowInEasing)
    val slide = tween<IntOffset>(160, easing = FastOutSlowInEasing)
    val enter = slideInVertically(slide) { sign * it } + fadeIn(fade)
    val exit = slideOutVertically(slide) { -sign * it } + fadeOut(fade)
    return enter togetherWith exit
}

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
