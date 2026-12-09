package com.loitu.yourrefri.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.window.Dialog
import com.loitu.yourrefri.ui.theme.AnimatedDialogSurface
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextDecoration
import com.loitu.yourrefri.feature.recipe.data.Measure
import com.loitu.yourrefri.feature.recipe.logic.ShoppingListItem
import com.loitu.yourrefri.feature.recipe.logic.formatMeasureVi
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import com.loitu.yourrefri.ui.theme.CHIP_COLOR_TRANSITION_MS
import com.loitu.yourrefri.ui.theme.Terracotta

internal fun shoppingQueueRemainingIds(missingIds: List<String>, uncheckedIds: Set<String>): List<String> =
    missingIds.filterNot { it in uncheckedIds }.distinct()

internal fun shouldShowShoppingQueuePill(hasPinnedQueue: Boolean, remainingCount: Int, isMainTab: Boolean): Boolean =
    hasPinnedQueue && remainingCount > 0 && isMainTab

enum class QueueSide { START, END }

internal fun toggleQueueSide(side: QueueSide): QueueSide =
    if (side == QueueSide.END) QueueSide.START else QueueSide.END

/** Chỉ những món thực sự còn cần mua (cùng điều kiện với WeeklyShoppingSection). */
internal fun shoppingQueueBuyItems(items: List<ShoppingListItem>): List<ShoppingListItem> =
    items.filter { !it.alreadyInPantry || it.missingQuantity > 0 }

/** Tối đa 2 định lượng, phần còn lại gọn thành "+n". Đơn vị khối lượng/thể tích viết liền: "300g". */
internal fun formatQueueMeasures(measures: List<Measure>): String {
    val shown = measures.take(2).joinToString(", ") { m ->
        val text = formatMeasureVi(m)
        if (m.unit.trim().lowercase() in compactUnits) text.replace(" ", "") else text
    }
    val extra = measures.size - 2
    return if (extra > 0) "$shown +$extra" else shown
}

private val compactUnits = setOf("g", "kg", "ml", "l")

internal fun toggleBoughtId(bought: Set<String>, id: String): Set<String> =
    if (id in bought) bought - id else bought + id

internal const val DISMISS_QUEUE_UNDO_MESSAGE = "Đã ẩn danh sách đi chợ"

/** Chọn hết; nếu đã chọn đủ thì bỏ chọn hết. */
internal fun toggleAllBoughtIds(allIds: List<String>, currentBought: Set<String>): Set<String> =
    if (allIds.isNotEmpty() && allIds.all { it in currentBought }) emptySet() else allIds.toSet()

internal fun selectAllQueueLabel(allSelected: Boolean): String = if (allSelected) "Bỏ chọn" else "Chọn hết"

internal fun shoppingQueueCtaLabel(selectedCount: Int, remainingCount: Int): String =
    if (selectedCount > 0) "Cất $selectedCount món đã chọn vào tủ" else "Cất tất cả $remainingCount món vào tủ"

/** Số lần cất theo từng món (giống nút cất ở màn Danh sách đi chợ). */
internal fun shoppingQueueStockIds(items: List<ShoppingListItem>, boughtIds: Set<String>): List<String> =
    items.filter { boughtIds.isEmpty() || it.ingredient.id in boughtIds }
        .flatMap { item -> List(item.missingQuantity.coerceAtLeast(1)) { item.ingredient.id } }

internal fun isShoppingDoneEnabled(selectedCount: Int): Boolean = selectedCount > 0

internal fun shoppingQueueDoneLabel(selectedCount: Int, totalCount: Int): String =
    if (selectedCount > 0) "Đã đi chợ xong ($selectedCount/$totalCount)" else "Đã đi chợ xong"

internal fun shoppingQueueSummaryRemainingNote(remainingCount: Int): String? =
    if (remainingCount > 0) "Còn $remainingCount món, mình giữ lại cho lần sau nhé." else null

internal fun shoppingQueueBoughtItems(items: List<ShoppingListItem>, boughtIds: Set<String>): List<ShoppingListItem> =
    items.filter { it.ingredient.id in boughtIds }

internal fun shoppingQueueRemainingAfterStock(items: List<ShoppingListItem>, boughtIds: Set<String>): Int =
    items.count { it.ingredient.id !in boughtIds }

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

/** Số trên huy hiệu nút "Cần mua": rỗng khi 0, "9+" khi quá 9. */
internal fun shoppingQueueBadgeText(count: Int): String = when {
    count <= 0 -> ""
    count > 9 -> "9+"
    else -> count.toString()
}

/** Nút tròn nhỏ góc trên-phải mở hộp "Cần mua"; huy hiệu hiện số món còn lại. */
@Composable
fun ShoppingQueueFloatingCircleButton(
    remainingCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = shoppingQueuePillLabel(remainingCount)
    Box(modifier.size(52.dp).semantics { contentDescription = label }) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = AppTheme.colors.primary,
            shadowElevation = 4.dp,
            modifier = Modifier.align(Alignment.BottomStart).size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Cart,
                    contentDescription = null,
                    tint = AppTheme.colors.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        val badge = shoppingQueueBadgeText(remainingCount)
        if (badge.isNotEmpty()) {
            Box(
                Modifier.align(Alignment.TopEnd).defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                    .background(Terracotta, CircleShape).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(badge, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

internal const val FLY_TO_FRIDGE_DURATION_MS = 750

/** Giữ rõ nét 80% đường bay, mờ dần ở đoạn đáp. */
internal fun flyToFridgeAlpha(t: Float): Float =
    (1f - (t - 0.8f) / 0.2f).coerceIn(0f, 1f)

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
        progress.animateTo(1f, animationSpec = tween(FLY_TO_FRIDGE_DURATION_MS, easing = FastOutSlowInEasing))
        onFinished()
    }
    val count = burstCount.coerceIn(1, 5)
    val p = progress.value
    val primary = AppTheme.colors.primary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val startRadius = 18.dp.toPx()
        val endRadius = 8.dp.toPx()
        val ringWidth = 2.dp.toPx()
        repeat(count) { i ->
            val tOffset = if (count > 1) i.toFloat() / (count - 1) * 0.25f else 0f
            val particleT = ((p - tOffset) / (1f - tOffset)).coerceIn(0f, 1f)
            val (px, py) = quadraticBezierPoint(
                particleT,
                0.5f * w, 0.55f * h,
                0.25f * w, 0.30f * h,
                0.375f * w, 0.96f * h,
            )
            val radius = lerp(startRadius, endRadius, particleT)
            val alpha = flyToFridgeAlpha(particleT)
            val center = Offset(px, py)
            drawCircle(
                color = if (i % 2 == 0) Terracotta.copy(alpha = alpha) else primary.copy(alpha = alpha),
                radius = radius,
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = ringWidth),
            )
        }
    }
}


/** Hộp "Đã mua K món": liệt kê món đã tick, một nút đưa vào tủ; chạm ngoài hoặc Back để quay lại chỉnh. */
@Composable
fun ShoppingPurchaseSummaryDialog(
    boughtItems: List<ShoppingListItem>,
    remainingCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    val animatorsEnabled = areSystemAnimatorsEnabled()
    Dialog(onDismissRequest = onDismiss) {
        AnimatedDialogSurface(animatorsEnabled) {
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, shadowElevation = 10.dp) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(36.dp).background(colors.primarySoft, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        "Đã mua ${boughtItems.size} món",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                }
                Surface(shape = RoundedCornerShape(16.dp), color = colors.background) {
                    LazyColumn(Modifier.heightIn(max = 280.dp).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        items(boughtItems, key = { it.ingredient.id }) { item ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FoodThumb(ingredientId = item.ingredient.id, size = 28.dp)
                                Text(
                                    item.ingredient.nameVi,
                                    color = colors.text,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                QueueMeasureChip(formatQueueMeasures(item.totalMeasures))
                            }
                        }
                    }
                }
                shoppingQueueSummaryRemainingNote(remainingCount)?.let {
                    Text(it, color = colors.muted, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) { Text("Thêm thực phẩm vào tủ") }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Quay lại", color = colors.muted)
                }
            }
        }
        }
    }
}

@Composable
private fun QueueMeasureChip(text: String) {
    if (text.isEmpty()) return
    val colors = AppTheme.colors
    Box(Modifier.background(colors.primarySoft, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(text, color = colors.accentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
    }
}

/** Hộp nổi "Cần mua" căn giữa: tick 1 chạm các món đã mua; "Đã đi chợ xong" mở hộp tóm tắt để đưa vào tủ. */
@Composable
fun ShoppingQueueFloatingBox(
    items: List<ShoppingListItem>,
    boughtIds: Set<String>,
    onToggleBought: (String) -> Unit,
    onDoneShopping: () -> Unit,
    onDismissQueue: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFullShopping: () -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val buyItems = remember(items) { shoppingQueueBuyItems(items) }
    val animatorsEnabled = areSystemAnimatorsEnabled()
    val haptics = LocalHapticFeedback.current
    val selected = buyItems.count { it.ingredient.id in boughtIds }
    val allSelected = buyItems.isNotEmpty() && selected == buyItems.size
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.30f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCollapse,
                ),
        )
        AnimatedDialogSurface(animatorsEnabled) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            shadowElevation = 10.dp,
            // Nuốt chạm bên trong card để không lọt xuống scrim.
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 360.dp).heightIn(max = maxHeight * 0.62f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().background(colors.primarySoft).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(32.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Cart, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        "Cần mua",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Box(Modifier.background(colors.surface, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(
                            "$selected/${buyItems.size}",
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    IconButton(onClick = onCollapse, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Close, contentDescription = "Thu gọn", tint = colors.text)
                    }
                }
                val progress = if (buyItems.isEmpty()) 0f else selected.toFloat() / buyItems.size
                val animatedProgress by animateFloatAsState(
                    targetValue = progress,
                    animationSpec = if (animatorsEnabled) tween(240) else snap(),
                    label = "shopping queue progress",
                )
                Box(Modifier.fillMaxWidth().height(4.dp).background(colors.line)) {
                    Box(Modifier.fillMaxWidth(animatedProgress).height(4.dp).background(colors.primary, RoundedCornerShape(2.dp)))
                }
                // Hàng phụ dưới thanh tiến độ: ở cỡ chữ 135% header vẫn thoáng, không đè nhau.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = onToggleSelectAll,
                        enabled = buyItems.isNotEmpty(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(selectAllQueueLabel(allSelected), color = colors.primary, maxLines = 1) }
                    TextButton(
                        onClick = onOpenFullShopping,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Mở danh sách đi chợ" },
                    ) { Text("Mở", color = colors.primary, maxLines = 1) }
                }
                LazyColumn(
                    Modifier.weight(1f, fill = false).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(buyItems, key = { it.ingredient.id }) { item ->
                        val id = item.ingredient.id
                        val isBought = id in boughtIds
                        val checkScale by animateFloatAsState(
                            targetValue = if (isBought && animatorsEnabled) 1.12f else 1f,
                            animationSpec = if (animatorsEnabled) {
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                            } else {
                                snap()
                            },
                            label = "shopping queue check",
                        )
                        val rowBackground by animateColorAsState(
                            targetValue = if (isBought) colors.primarySoft.copy(alpha = 0.45f) else colors.primarySoft.copy(alpha = 0f),
                            animationSpec = if (animatorsEnabled) tween(CHIP_COLOR_TRANSITION_MS) else snap(),
                            label = "shopping queue row",
                        )
                        val textAlpha by animateFloatAsState(
                            targetValue = if (isBought) 0.6f else 1f,
                            animationSpec = if (animatorsEnabled) tween(CHIP_COLOR_TRANSITION_MS) else snap(),
                            label = "shopping queue text alpha",
                        )
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(rowBackground)
                                .clickable {
                                    if (!isBought) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleBought(id)
                                }
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(checked = isBought, onCheckedChange = null, modifier = Modifier.scale(checkScale))
                            FoodThumb(ingredientId = id, size = 32.dp)
                            Text(
                                item.ingredient.nameVi,
                                color = colors.text,
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (isBought) TextDecoration.LineThrough else null,
                                modifier = Modifier.weight(1f).alpha(textAlpha),
                            )
                            QueueMeasureChip(formatQueueMeasures(item.totalMeasures))
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 4.dp)) {
                    Button(
                        onClick = onDoneShopping,
                        enabled = isShoppingDoneEnabled(selected),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    ) { Text(shoppingQueueDoneLabel(selected, buyItems.size)) }
                    TextButton(onClick = onDismissQueue, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Xóa danh sách", color = colors.muted)
                    }
                }
            }
        }
        }
    }
}
