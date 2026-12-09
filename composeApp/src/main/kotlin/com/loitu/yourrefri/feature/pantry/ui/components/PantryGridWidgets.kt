package com.loitu.yourrefri.feature.pantry.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.core.content.ContextCompat
import com.loitu.yourrefri.ui.components.ChunkyButton
import com.loitu.yourrefri.ui.components.FoodThumb
import com.loitu.yourrefri.ui.components.areSystemAnimatorsEnabled
import com.loitu.yourrefri.ui.theme.cardPressSpringScale
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loitu.yourrefri.feature.pantry.logic.PantryCell
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.pantry.logic.SHELF_DAY_OPTIONS
import com.loitu.yourrefri.feature.pantry.logic.formatQuantityWithUnit
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme

internal enum class PantryAddFeature(val title: String, val subtitle: String, val icon: ImageVector) {
    INGREDIENT(ADD_SHEET_INGREDIENT_TITLE, ADD_SHEET_INGREDIENT_SUBTITLE, AppIcons.Leaf),
    VOICE(ADD_SHEET_VOICE_TITLE, ADD_SHEET_VOICE_SUBTITLE, AppIcons.Mic),
    LEFTOVER(ADD_SHEET_LEFTOVER_TITLE, ADD_SHEET_LEFTOVER_SUBTITLE, AppIcons.Bowl),
    OTHER(ADD_SHEET_OTHER_TITLE, ADD_SHEET_OTHER_SUBTITLE, AppIcons.Pencil),
}

/** Khoảng cách (dp) từ mép trên FAB đến mép trên mỗi nút trong speed-dial. */
private val RADIAL_WING_LIFT_DP = intArrayOf(68, 130, 192, 254)

/**
 * Nút `+` mở speed-dial theo cột dọc ngay phía trên FAB, với 3 hoặc 4 lựa chọn tùy micro.
 * Chạm nhãn hoặc biểu tượng để chọn; chạm `+` hoặc nền mờ để đóng.
 */
@Composable
internal fun PantryAddFab(
    open: Boolean,
    voiceAvailable: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onFeature: (PantryAddFeature) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val animatorsEnabled = areSystemAnimatorsEnabled()
    val shiftPx = with(LocalDensity.current) { 24.dp.toPx() }
    val fanProgress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        fanProgress.animateTo(
            targetValue = if (open) 1f else 0f,
            animationSpec = if (animatorsEnabled) spring(dampingRatio = 0.68f, stiffness = 380f) else snap(),
        )
    }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = if (animatorsEnabled) tween(durationMillis = 220) else snap(),
        label = "pantry fab scrim",
    )
    val plusRotation by animateFloatAsState(
        targetValue = if (open) 45f else 0f,
        animationSpec = if (animatorsEnabled) spring(dampingRatio = 0.65f, stiffness = 420f) else snap(),
        label = "pantry fab rotation",
    )
    val wings = PantryAddFeature.entries.filter { voiceAvailable || it != PantryAddFeature.VOICE }
    val scrimInteraction = remember { MutableInteractionSource() }

    Box(modifier) {
        if (open || scrimAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlpha }
                    .background(colors.text.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        enabled = open,
                        onClick = { onOpenChange(false) },
                    ),
            ) {}
        }
        if (open || fanProgress.value > 0f) {
            wings.forEachIndexed { index, feature ->
                RadialWing(
                    feature = feature,
                    open = open,
                    liftDp = RADIAL_WING_LIFT_DP[index],
                    index = index,
                    count = wings.size,
                    progress = { fanProgress.value },
                    shiftPx = shiftPx,
                    onClick = {
                        onOpenChange(false)
                        onFeature(feature)
                    },
                    // The 8.dp difference in height aligns the top edges before applying lift.
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 24.dp),
                )
            }
        }
        FloatingActionButton(
            onClick = { onOpenChange(!open) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .size(56.dp),
            shape = RoundedCornerShape(16.dp),
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
        ) {
            Icon(
                AppIcons.Add,
                contentDescription = "Thêm vào tủ lạnh",
                modifier = Modifier.graphicsLayer { rotationZ = plusRotation },
            )
        }
    }
}

/**
 * Một lựa chọn trong speed-dial có nhãn pill cạnh nút tròn 48dp.
 * Nút tròn nằm cùng trục với FAB và trượt lên theo lò xo với độ trễ giữa các lựa chọn.
 */
@Composable
private fun RadialWing(
    feature: PantryAddFeature,
    open: Boolean,
    liftDp: Int,
    index: Int,
    count: Int,
    progress: () -> Float,
    shiftPx: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val label = feature.fanLabel()
    Row(
        modifier = modifier
            .offset(x = (-4).dp, y = (-liftDp).dp)
            .graphicsLayer {
                val wing = radialWingProgress(progress(), index, count)
                alpha = wing
                scaleX = 0.6f + 0.4f * wing
                scaleY = scaleX
                translationY = (1f - wing) * shiftPx
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onClick,
            enabled = open,
            shape = RoundedCornerShape(50),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.line),
            shadowElevation = 3.dp,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Surface(
            onClick = onClick,
            enabled = open,
            modifier = Modifier.size(48.dp).semantics { contentDescription = label },
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(1.5.dp, colors.primary),
            shadowElevation = 4.dp,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(feature.fanIcon(), contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Tiến độ bung của một nút: nút sau trễ [step] so với nút trước, kẹp trong 0..1. */
private fun radialWingProgress(progress: Float, index: Int, count: Int): Float {
    val step = 0.06f
    val span = 1f - (count - 1) * step
    return ((progress - index * step) / span).coerceIn(0f, 1f)
}

private fun PantryAddFeature.fanLabel(): String = when (this) {
    PantryAddFeature.INGREDIENT -> "Chọn đồ"
    PantryAddFeature.VOICE -> "Trợ lý"
    PantryAddFeature.LEFTOVER -> "Đồ thừa"
    PantryAddFeature.OTHER -> "Tự tạo"
}

private fun PantryAddFeature.fanIcon(): ImageVector = when (this) {
    PantryAddFeature.INGREDIENT -> AppIcons.Leaf
    PantryAddFeature.VOICE -> AppIcons.Mic
    PantryAddFeature.LEFTOVER -> AppIcons.Pot
    PantryAddFeature.OTHER -> AppIcons.Pencil
}

/** Thanh hành động nổi ở đáy: hai nút dạng viên thuốc cao >= 52dp. */
@Composable
internal fun PantryActionBar(
    voiceAvailable: Boolean,
    onManual: () -> Unit,
    onVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionPill(
            label = PantryActionCopy.manual,
            icon = AppIcons.Keyboard,
            container = colors.surfaceSoft,
            content = colors.text,
            borderColor = colors.line,
            description = PantryScreenCopy.addFoodDescription,
            onClick = onManual,
            modifier = Modifier.weight(1f),
        )
        if (voiceAvailable) {
            ActionPill(
                label = PantryActionCopy.voice,
                icon = AppIcons.Mic,
                container = colors.cta,
                content = colors.onCta,
                borderColor = colors.cta,
                description = PantryActionCopy.voiceDescription,
                onClick = onVoice,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    content: Color,
    borderColor: Color,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(50),
        color = container,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = content,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** Bảng nhỏ "Đang nghe...": chữ nghe được hiện dần, có Dừng / Hủy. Không tự thêm món nào. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoiceSheet(
    phase: VoicePhase,
    partial: String,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onManual: () -> Unit,
    voiceLevel: Float = 0f,
) {
    val colors = AppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onCancel,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.background,
        contentColor = colors.text,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(AppIcons.Mic, contentDescription = null, tint = colors.ctaText, modifier = Modifier.size(28.dp))
                Text(
                    text = when (phase) {
                        VoicePhase.LISTENING -> VOICE_LISTENING_TITLE
                        VoicePhase.CLOUD_LISTENING -> "Đang nghe qua đám mây..."
                        VoicePhase.CLOUD_PROCESSING -> "Đang nhận dạng giọng nói..."
                        VoicePhase.NOT_HEARD -> VOICE_NOT_HEARD
                        VoicePhase.LANGUAGE_PACK_MISSING -> VOICE_LANGUAGE_PACK_MISSING
                        VoicePhase.TOO_SHORT -> VOICE_TOO_SHORT
                        VoicePhase.COOLDOWN -> VOICE_COOLDOWN
                        VoicePhase.QUOTA_REACHED -> VOICE_QUOTA_REACHED
                        VoicePhase.IDLE, VoicePhase.ERROR -> VOICE_UNAVAILABLE_NOW
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.text,
                )
            }
            val listening = phase == VoicePhase.LISTENING || phase == VoicePhase.CLOUD_LISTENING
            if (listening) {
                val animatorsEnabled = areSystemAnimatorsEnabled()
                Row(
                    modifier = Modifier.fillMaxWidth().height(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    voiceWaveBarHeights(voiceLevel, animatorsEnabled).forEach { fraction ->
                        val height by animateDpAsState(
                            targetValue = 24.dp * fraction,
                            animationSpec = if (animatorsEnabled) tween(durationMillis = 100) else snap(),
                            label = "voiceWaveBar",
                        )
                        Box(Modifier.width(4.dp).height(height).background(colors.cta, RoundedCornerShape(999.dp)))
                    }
                }
                Text(
                    text = partial.ifBlank { VOICE_LISTENING_HINT },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (partial.isBlank()) colors.muted else colors.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
                Button(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cta, contentColor = colors.onCta),
                ) { Text("Dừng", fontWeight = FontWeight.Bold) }
            }
            if (listening || phase == VoicePhase.CLOUD_PROCESSING) {
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Hủy", color = colors.muted)
                }
            } else {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cta, contentColor = colors.onCta),
                ) { Text("Nói lại", fontWeight = FontWeight.Bold) }
                TextButton(onClick = onManual, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Chọn thủ công", color = colors.accentText)
                }
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Đóng", color = colors.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Hàng thực phẩm: khung ảnh, tên, hạn ước tính và bộ đếm − / + tròn 48dp.
 * Chạm vào tên để đổi trạng thái có / hết; nút ⋯ mở Bottom Sheet sửa hạn / đổi đơn vị để thẻ gọn đều 2 cột.
 */
@Composable
internal fun WarmFoodCard(
    cell: PantryCell,
    quantity: Int,
    selected: Boolean = false,
    onTap: () -> Unit,
    onEditShelf: () -> Unit,
    onEditUnit: () -> Unit,
    onEditQuantity: () -> Unit,
    onIncreaseQty: () -> Unit,
    onDecreaseQty: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val cardCopy = pantryCardCopy(cell.have, quantity)
    val menuCopy = pantryItemMenuCopy(cell.nameVi, cell.unit)
    val urgent = pantryRowUrgent(cell.have, cell.daysLeft)
    val animatorsEnabled = areSystemAnimatorsEnabled()
    val cardInteraction = remember { MutableInteractionSource() }
    val pressed by cardInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = cardPressSpringScale(pressed, animatorsEnabled),
        animationSpec = if (animatorsEnabled) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        } else {
            snap()
        },
        label = "pantry card press",
    )
    var showActionsSheet by remember(cell.ingredientId) { mutableStateOf(false) }
    val containerColor by animateColorAsState(
        targetValue = if (cell.have) colors.surface else colors.surfaceSoft,
        animationSpec = if (animatorsEnabled) tween(200) else snap(),
        label = "pantry card bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else if (cell.have) colors.line else colors.primarySoft,
        animationSpec = if (animatorsEnabled) tween(200) else snap(),
        label = "pantry card border",
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (cell.have) 1f else 0.72f,
        animationSpec = if (animatorsEnabled) tween(180) else snap(),
        label = "pantry thumb alpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth().animateContentSize(
            animationSpec = if (animatorsEnabled) {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            } else {
                snap()
            },
        ).graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.5.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = LocalIndication.current,
                        onClick = onTap,
                    )
                    .semantics {
                        contentDescription = if (cell.have) {
                            "Đánh dấu hết ${cell.nameVi}"
                        } else {
                            "Đánh dấu có ${cell.nameVi}"
                        }
                    },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    FoodThumb(
                        ingredientId = cell.ingredientId,
                        size = 40.dp,
                        shape = RoundedCornerShape(12.dp),
                        urgent = urgent,
                        modifier = Modifier.alpha(thumbAlpha),
                    )
                    if (cell.have) {
                        IconButton(
                            onClick = { showActionsSheet = true },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.MoreVert,
                                contentDescription = menuCopy.moreButtonDescription,
                                tint = colors.muted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Text(
                    text = cell.nameVi,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (cardCopy.showEstimatedStatus) {
                    cell.daysLeft?.let { days ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (urgent) {
                                UrgentPulseDot(animatorsEnabled = animatorsEnabled)
                            }
                            Text(
                                text = pantryRowStatus(days),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = if (urgent) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (urgent) colors.ctaText else colors.accentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Chạm để thêm",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.accentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AnimatedVisibility(
                visible = cell.have,
                enter = if (animatorsEnabled) {
                    fadeIn(tween(160)) + expandVertically(tween(180))
                } else {
                    EnterTransition.None
                },
                exit = if (animatorsEnabled) {
                    fadeOut(tween(140)) + shrinkVertically(tween(160))
                } else {
                    ExitTransition.None
                },
            ) {
                QuantityStepper(
                    name = cell.nameVi,
                    quantity = quantity,
                    ingredientId = cell.ingredientId,
                    group = cell.group.orEmpty(),
                    onDecrease = onDecreaseQty,
                    onIncrease = onIncreaseQty,
                    onEdit = onEditQuantity,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showActionsSheet && cell.have) {
        PantryItemActionsSheet(
            copy = menuCopy,
            statusLine = cell.daysLeft?.let(::pantryRowStatus),
            onDismiss = { showActionsSheet = false },
            onEditShelf = {
                showActionsSheet = false
                onEditShelf()
            },
            onEditUnit = {
                showActionsSheet = false
                onEditUnit()
            },
            onMarkOut = {
                showActionsSheet = false
                onTap()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantryItemActionsSheet(
    copy: PantryItemMenuCopy,
    statusLine: String?,
    onDismiss: () -> Unit,
    onEditShelf: () -> Unit,
    onEditUnit: () -> Unit,
    onMarkOut: () -> Unit,
) {
    val colors = AppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.background,
        contentColor = colors.text,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = copy.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
            )
            if (statusLine != null) {
                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.accentText,
                )
            }
            Spacer(Modifier.height(4.dp))
            PantrySheetActionRow(
                icon = AppIcons.Clock,
                label = copy.editShelfLabel,
                tint = colors.accentText,
                onClick = onEditShelf,
            )
            PantrySheetActionRow(
                icon = AppIcons.Pencil,
                label = copy.editUnitLabel,
                tint = colors.text,
                onClick = onEditUnit,
            )
            PantrySheetActionRow(
                icon = AppIcons.Close,
                label = copy.markOutLabel,
                tint = colors.ctaText,
                onClick = onMarkOut,
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(copy.closeLabel, color = colors.text, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PantrySheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                modifier = Modifier.weight(1f),
            )
            Icon(AppIcons.Chevron, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun UrgentPulseDot(animatorsEnabled: Boolean) {
    val colors = AppTheme.colors
    val dotAlpha = if (animatorsEnabled) {
        val transition = rememberInfiniteTransition(label = "pantry urgent dot")
        val animated by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pantry urgent alpha",
        )
        animated
    } else {
        1f
    }
    Box(
        modifier = Modifier
            .size(7.dp)
            .graphicsLayer { alpha = dotAlpha }
            .background(colors.ctaText, CircleShape),
    )
}

@Composable
internal fun QuantityStepper(
    name: String,
    quantity: Int,
    ingredientId: String,
    group: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val animatorsEnabled = areSystemAnimatorsEnabled()
    val decInteraction = remember { MutableInteractionSource() }
    val decPressed by decInteraction.collectIsPressedAsState()
    val decScale by animateFloatAsState(
        targetValue = if (decPressed) 0.88f else 1f,
        animationSpec = if (animatorsEnabled) spring(stiffness = Spring.StiffnessMedium) else snap(),
        label = "pantry dec scale",
    )
    val incInteraction = remember { MutableInteractionSource() }
    val incPressed by incInteraction.collectIsPressedAsState()
    val incScale by animateFloatAsState(
        targetValue = if (incPressed) 0.88f else 1f,
        animationSpec = if (animatorsEnabled) spring(stiffness = Spring.StiffnessMedium) else snap(),
        label = "pantry inc scale",
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = decScale
                    scaleY = decScale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = decInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onDecrease,
                )
                .semantics {
                    contentDescription = if (quantity > 1) "Giảm số lượng $name" else "Đánh dấu hết $name"
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Minus, contentDescription = null, tint = colors.text, modifier = Modifier.size(32.dp)
                .background(colors.primarySoft, CircleShape).padding(8.dp))
        }
        val quantityShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                .clip(quantityShape)
                .border(1.dp, colors.line, quantityShape)
                .clickable(role = Role.Button, onClick = onEdit)
                .semantics { contentDescription = "Chỉnh số lượng $name" },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = quantity,
                transitionSpec = {
                    if (!animatorsEnabled) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else if (targetState >= initialState) {
                        (slideInVertically(tween(170)) { it / 2 } + fadeIn(tween(170))) togetherWith
                            (slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(140)))
                    } else {
                        (slideInVertically(tween(170)) { -it / 2 } + fadeIn(tween(170))) togetherWith
                            (slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(140)))
                    }
                },
                label = "pantry qty counter",
            ) { animatedQty ->
                Text(
                    text = formatQuantityWithUnit(animatedQty, ingredientId, group),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = incScale
                    scaleY = incScale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = incInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onIncrease,
                )
                .semantics { contentDescription = "Tăng số lượng $name" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Plus, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(32.dp)
                .background(colors.primarySoft, CircleShape).padding(8.dp))
        }
    }
}

@Composable
internal fun ShelfDayOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = colors.primary,
                    unselectedColor = colors.muted,
                ),
            )
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/** Ô chạm trong lưới chọn món: icon nét trong vòng tròn 36dp và tên món (không cắt). */
@Composable
internal fun QuickAddTile(
    name: String,
    iconId: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier
            .heightIn(min = 88.dp)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .semantics { contentDescription = quickAddTileDescription(name, selected) },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primarySoft else colors.surfaceSoft,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.line),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = colors.accentText,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                // Ảnh món hoặc icon riêng (FoodThumb); chưa có thì icon nhóm.
                FoodThumb(ingredientId = iconId, size = 36.dp, shape = CircleShape)
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.text,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** Phần "Hạn dùng ước tính": mặc định theo gợi ý, hoặc số ngày áp dụng cho các món đã chọn. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun AddFoodEstimateSection(
    state: PantryGridState,
    query: String,
    selectedIds: Set<String>,
    days: Int?,
    onDays: (Int?) -> Unit,
) {
    val colors = AppTheme.colors
    val selectedIngredient = selectedIds.singleOrNull()?.let { id -> state.ingredients.firstOrNull { it.id == id } }
    val matched = selectedIngredient
        ?: if (selectedIds.isEmpty()) quickAddMatch(state.ingredients, query) else null
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = colors.surface,
        labelColor = colors.text,
        selectedContainerColor = colors.primary,
        selectedLabelColor = colors.onPrimary,
        disabledContainerColor = colors.surface,
        disabledLabelColor = colors.muted,
    )
    Text(
        AddFoodSheetCopy.estimateHeader,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = colors.text,
    )
    Text(
        text = when {
            selectedIds.size > 1 -> days?.let { "Áp dụng khoảng $it ngày cho các món đã chọn." }
                ?: "Mỗi món dùng hạn gợi ý riêng."
            matched == null -> "Chọn món để xem hạn dùng gợi ý."
            days != null -> "Hạn đã chọn: khoảng $days ngày"
            else -> "Hạn dùng theo gợi ý đang được chọn."
        },
        style = MaterialTheme.typography.bodySmall,
        color = colors.accentText,
        modifier = Modifier.padding(top = 2.dp),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (selectedIds.size <= 1) {
            quickAddEstimateOption(matched, days)?.let { option ->
                FilterChip(
                    modifier = Modifier.heightIn(min = 48.dp),
                    selected = option.selected,
                    onClick = { onDays(option.daysOnSelect) },
                    label = { Text(option.label) },
                    shape = RoundedCornerShape(16.dp),
                    colors = chipColors,
                )
            }
        } else if (days != null) {
            FilterChip(
                modifier = Modifier.heightIn(min = 48.dp),
                selected = false,
                onClick = { onDays(null) },
                label = { Text("Theo gợi ý riêng từng món") },
                shape = RoundedCornerShape(16.dp),
                colors = chipColors,
            )
        }
        quickAddCustomDays(matched).forEach { d ->
            FilterChip(
                modifier = Modifier.heightIn(min = 48.dp),
                selected = days == d,
                onClick = { onDays(d) },
                label = { Text(if (selectedIds.size > 1) "$d ngày · cho tất cả" else "$d ngày") },
                shape = RoundedCornerShape(16.dp),
                colors = chipColors,
            )
        }
    }
}

internal enum class VoicePhase {
    IDLE, LISTENING, CLOUD_LISTENING, CLOUD_PROCESSING, NOT_HEARD, LANGUAGE_PACK_MISSING,
    TOO_SHORT, COOLDOWN, QUOTA_REACHED, ERROR,
}

/** Chữ của ô tìm trên màn Tủ lạnh. */
internal object PantrySearchCopy {
    const val openDescription = "Tìm món trong tủ"
    const val closeDescription = "Đóng ô tìm"
    const val clearDescription = "Xóa chữ đã gõ"
    const val placeholder = "Tìm món, ví dụ: cà chua"
    const val notFound = "Chưa thấy món này, mình thêm vào tủ nhé?"
    const val addAction = "Thêm vào tủ"
    const val notFoundSectionTitle = "Không thấy món bạn cần?"
}

internal object PantryActionCopy {
    const val manual = "Thêm thủ công"
    const val voice = "Thêm bằng giọng nói"
    const val voiceDescription = "Thêm thực phẩm bằng giọng nói"
}

internal const val VOICE_MIC_TITLE = "Bật micro nhé?"
internal const val VOICE_MIC_EXPLAIN = "Mình cần micro để nghe tên món. Dịch vụ giọng nói của máy có thể dùng mạng. Khi máy chưa nghe được, ứng dụng có thể gửi đoạn ghi âm lên đám mây để nhận dạng."
internal const val VOICE_MIC_DENIED = "Chưa bật micro, mình vẫn thêm thủ công được nhé"
internal const val VOICE_LISTENING_TITLE = "Đang nghe..."
internal const val VOICE_LISTENING_HINT = "Bạn nói tên món, ví dụ: cà chua, trứng gà và hành lá"
internal const val VOICE_UNAVAILABLE_NOW = "Máy chưa nghe được lúc này, mình vẫn thêm thủ công được nhé"
internal const val VOICE_LANGUAGE_PACK_MISSING = "Máy chưa có gói tiếng Việt — chạm gõ nhanh bên dưới nhé"
internal const val VOICE_TOO_SHORT = "Chạm giữ lâu hơn một chút rồi nói tên món nhé"
internal const val VOICE_COOLDOWN = "Tạm nghỉ một chút nhé — bạn có thể chọn nhanh bên dưới"
internal const val VOICE_QUOTA_REACHED = "Hôm nay đã dùng hết lượt nghe đám mây — bạn chọn tay bên dưới nhé"
internal const val VOICE_ALREADY_HAVE = "Những món này đã có trong tủ rồi nhé"

internal fun voiceHeardLine(heard: String): String = "Mình nghe được: $heard"

