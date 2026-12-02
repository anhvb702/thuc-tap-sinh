package com.loitu.yourrefri.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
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

/** Hộp "Bạn đã mua những gì": liệt kê món đã tick, một nút đưa vào tủ; chạm ngoài hoặc Back để quay lại chỉnh. */
@Composable
fun ShoppingPurchaseSummaryDialog(
    boughtItems: List<ShoppingListItem>,
    remainingCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Bạn đã mua những gì", color = colors.text) },
        text = {
            Column {
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(boughtItems, key = { it.ingredient.id }) { item ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(item.ingredient.nameVi, color = colors.text, modifier = Modifier.weight(1f))
                            val measure = formatQueueMeasures(item.totalMeasures)
                            if (measure.isNotEmpty()) Text(measure, color = colors.muted)
                        }
                    }
                }
                shoppingQueueSummaryRemainingNote(remainingCount)?.let {
                    Text(it, color = colors.muted, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Thêm thực phẩm vào tủ")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Quay lại") } },
    )
}

/** Hộp nổi "Cần mua": tick 1 chạm các món đã mua; "Đã đi chợ xong" mở hộp tóm tắt để đưa vào tủ. */
@Composable
fun ShoppingQueueFloatingBox(
    items: List<ShoppingListItem>,
    boughtIds: Set<String>,
    onToggleBought: (String) -> Unit,
    onDoneShopping: () -> Unit,
    onDismissQueue: () -> Unit,
    onCollapse: () -> Unit,
    side: QueueSide,
    onToggleSide: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFullShopping: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val buyItems = remember(items) { shoppingQueueBuyItems(items) }
    val selected = buyItems.count { it.ingredient.id in boughtIds }
    BoxWithConstraints(
        modifier,
        contentAlignment = if (side == QueueSide.END) Alignment.BottomEnd else Alignment.BottomStart,
    ) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCollapse,
                ),
        )
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            color = colors.surface,
            shadowElevation = 8.dp,
            // Nuốt chạm bên trong card để không lọt xuống scrim.
            modifier = Modifier
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 72.dp)
                .widthIn(max = 360.dp).heightIn(max = maxHeight * 0.55f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(Modifier.padding(12.dp)) {
                val sideLabel = if (side == QueueSide.END) "Sang trái" else "Sang phải"
                val sideDescription = if (side == QueueSide.END) "Chuyển sang trái" else "Chuyển sang phải"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        shoppingQueuePillLabel(buyItems.size),
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onToggleSide,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = sideDescription },
                    ) {
                        Text(sideLabel, color = colors.primary, maxLines = 1)
                    }
                    IconButton(onClick = onCollapse, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Close, contentDescription = "Thu gọn", tint = colors.text)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenFullShopping,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text("Mở toàn bộ", color = colors.primary, maxLines = 1)
                    }
                    TextButton(
                        onClick = onDismissQueue,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text("Không mua thêm nữa", color = colors.muted, maxLines = 1)
                    }
                }
                Text(
                    "Đã chọn $selected/${buyItems.size}",
                    color = colors.muted,
                    style = MaterialTheme.typography.labelMedium,
                )
                if (selected == 0) {
                    Text(
                        "Chạm tick món bạn đã mua nhé",
                        color = colors.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(buyItems, key = { it.ingredient.id }) { item ->
                        val id = item.ingredient.id
                        val isBought = id in boughtIds
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .clickable { onToggleBought(id) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(checked = isBought, onCheckedChange = null)
                            Text(
                                item.ingredient.nameVi,
                                color = colors.text,
                                textDecoration = if (isBought) TextDecoration.LineThrough else null,
                                modifier = Modifier.weight(1f).alpha(if (isBought) 0.6f else 1f),
                            )
                            val measure = formatQueueMeasures(item.totalMeasures)
                            if (measure.isNotEmpty()) Text(measure, color = colors.muted)
                        }
                    }
                }
                Button(
                    onClick = onDoneShopping,
                    enabled = isShoppingDoneEnabled(selected),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
                ) {
                    Text(shoppingQueueDoneLabel(selected, buyItems.size))
                }
            }
        }
    }
}

