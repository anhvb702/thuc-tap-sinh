package com.loitu.yourrefri.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import com.loitu.yourrefri.ui.theme.Terracotta

internal fun shoppingQueueRemainingIds(missingIds: List<String>, uncheckedIds: Set<String>): List<String> =
    missingIds.filterNot { it in uncheckedIds }.distinct()

internal fun shouldShowShoppingQueuePill(hasPinnedQueue: Boolean, remainingCount: Int, isMainTab: Boolean): Boolean =
    hasPinnedQueue && remainingCount > 0 && isMainTab

internal fun shoppingQueuePillLabel(remainingCount: Int): String = "Cần mua · $remainingCount"

internal fun stockedToFridgeSnackbarMessage(count: Int): String = "Đã cất $count món vào tủ lạnh"

internal fun quadraticBezierPoint(
    t: Float,
    p0x: Float, p0y: Float,
    cx: Float, cy: Float,
    p1x: Float, p1y: Float,
): Pair<Float, Float> {
    val u = t.coerceIn(0f, 1f)
    val inv = 1f - u
    return (inv * inv * p0x + 2f * inv * u * cx + u * u * p1x) to
            (inv * inv * p0y + 2f * inv * u * cy + u * u * p1y)
}

@Composable
fun ShoppingQueueFloatingPill(
    remainingCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = AppTheme.colors.primary,
        shadowElevation = 4.dp,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Cart,
                contentDescription = null,
                tint = AppTheme.colors.onPrimary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = shoppingQueuePillLabel(remainingCount),
                color = AppTheme.colors.onPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun FlyToFridgeOverlay(
    burstCount: Int,
    animatorsEnabled: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (burstCount <= 0) return
    if (!animatorsEnabled) {
        LaunchedEffect(burstCount) { onFinished() }
        return
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(burstCount) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
        onFinished()
    }
    val count = burstCount.coerceIn(1, 5)
    val p = progress.value
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val startRadius = 10.dp.toPx()
        val endRadius = 4.dp.toPx()
        repeat(count) { i ->
            val tOffset = if (count > 1) i.toFloat() / (count - 1) * 0.25f else 0f
            val particleT = (p - tOffset).coerceIn(0f, 1f)
            val (px, py) = quadraticBezierPoint(
                particleT,
                0.5f * w, 0.55f * h,
                0.25f * w, 0.30f * h,
                0.375f * w, 0.96f * h,
            )
            val radius = lerp(startRadius, endRadius, particleT)
            val alpha = (1f - particleT).coerceIn(0f, 1f)
            drawCircle(
                color = Terracotta.copy(alpha = alpha),
                radius = radius,
                center = Offset(px, py),
            )
        }
    }
}
