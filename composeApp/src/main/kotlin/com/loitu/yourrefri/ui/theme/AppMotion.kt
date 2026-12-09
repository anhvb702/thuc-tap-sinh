package com.loitu.yourrefri.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

internal const val SCREEN_TRANSITION_MS = 200
internal const val SCREEN_SLIDE_DIVISOR = 14
internal const val DIALOG_ENTER_MS = 210
internal const val DIALOG_INITIAL_SCALE = 0.94f
internal const val BUTTON_PRESS_SCALE = 0.96f
internal const val TIMER_PULSE_MAX_SCALE = 1.035f
internal const val QUEUE_PILL_PULSE_MAX_SCALE = 1.03f
internal const val CHIP_COLOR_TRANSITION_MS = 180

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

/** Đích scale khi mở cửa sổ: bắt đầu 0.94 rồi về 1; tắt hiệu ứng thì luôn 1. */
internal fun dialogEnterScaleTarget(entered: Boolean, animatorsEnabled: Boolean): Float =
    if (entered || !animatorsEnabled) 1f else DIALOG_INITIAL_SCALE

/** Đích scale khi nhấn nút: 0.96 lúc đang nhấn, về 1 khi thả; tắt hiệu ứng thì luôn 1. */
internal fun buttonPressScaleTarget(pressed: Boolean, animatorsEnabled: Boolean): Float =
    if (pressed && animatorsEnabled) BUTTON_PRESS_SCALE else 1f

/** Đồng hồ nấu nhịp thở khi sắp hết hoặc đã hết giờ, và chỉ khi bật hiệu ứng. */
internal fun shouldPulseCookTimer(isLowOrDone: Boolean, animatorsEnabled: Boolean): Boolean =
    isLowOrDone && animatorsEnabled

/** Nhịp thở 1 → [maxScale] lặp đảo chiều; khi [active] = false đứng ở 1f và không chạy animation. */
@Composable
internal fun rememberBreathingScale(active: Boolean, maxScale: Float, durationMs: Int): State<Float> {
    if (!active) return rememberUpdatedState(1f)
    val transition = rememberInfiniteTransition(label = "breathing")
    return transition.animateFloat(
        initialValue = 1f,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(tween<Float>(durationMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathingScale",
    )
}

/** Bọc nội dung cửa sổ: scale 0.94→1 (spring), alpha 0→1 và trượt 14dp→0 trong [DIALOG_ENTER_MS]. */
@Composable
internal fun AnimatedDialogSurface(
    animatorsEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = dialogEnterScaleTarget(entered, animatorsEnabled),
        animationSpec = if (animatorsEnabled) spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "dialogEnterScale",
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered || !animatorsEnabled) 1f else 0f,
        animationSpec = if (animatorsEnabled) tween(DIALOG_ENTER_MS) else snap(),
        label = "dialogEnterAlpha",
    )
    val offsetY by animateDpAsState(
        targetValue = if (entered || !animatorsEnabled) 0.dp else 14.dp,
        animationSpec = if (animatorsEnabled) tween(DIALOG_ENTER_MS) else snap(),
        label = "dialogEnterOffset",
    )
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = enterAlpha
            translationY = offsetY.toPx()
        },
    ) { content() }
}

/** Co nhẹ nút khi nhấn (spring), dùng chung cho các nút hành động chính. */
internal fun Modifier.tactileButtonPress(interactionSource: MutableInteractionSource, animatorsEnabled: Boolean): Modifier =
    composed {
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = buttonPressScaleTarget(pressed, animatorsEnabled),
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "tactileButtonPress",
        )
        graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

/** Haptic nhẹ (TextHandleMove) rồi chạy [onClick]. */
@Composable
internal fun tapHapticClick(onClick: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
}
