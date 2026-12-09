package com.loitu.yourrefri.feature.pantry.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.loitu.yourrefri.feature.pantry.logic.PantryCell
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.ui.components.areSystemAnimatorsEnabled
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import com.loitu.yourrefri.ui.theme.CHIP_COLOR_TRANSITION_MS

@Composable
internal fun PantryGridHeader(
    searchOpen: Boolean,
    query: String,
    onToggleSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    val colors = AppTheme.colors
    val animatorsEnabled = areSystemAnimatorsEnabled()
    val focusRequester = remember { FocusRequester() }
    var focusRequested by rememberSaveable(searchOpen) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(PantryScreenCopy.eyebrow, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.accentText)
                Text(PantryScreenCopy.title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = colors.text)
                Text("Hạn dùng là ước tính", style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }
            IconButton(onClick = onToggleSearch) {
                Icon(
                    if (searchOpen) AppIcons.Close else AppIcons.Search,
                    if (searchOpen) PantrySearchCopy.closeDescription else PantrySearchCopy.openDescription,
                    tint = colors.text,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(AppIcons.MoreVert, contentDescription = "Tùy chọn tủ lạnh", tint = colors.text)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Dọn sạch tủ", color = colors.text) },
                        onClick = {
                            menuOpen = false
                            onClear()
                        },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(if (animatorsEnabled) tween(180) else snap()) + expandVertically(if (animatorsEnabled) tween(180) else snap()),
            exit = fadeOut(if (animatorsEnabled) tween(140) else snap()) + shrinkVertically(if (animatorsEnabled) tween(140) else snap()),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(PantrySearchCopy.placeholder) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).focusRequester(focusRequester),
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                        Icon(AppIcons.Close, PantrySearchCopy.clearDescription, tint = colors.muted)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.line,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                    focusedPlaceholderColor = colors.muted,
                    unfocusedPlaceholderColor = colors.muted,
                    cursorColor = colors.primary,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                ),
            )
            LaunchedEffect(focusRequester) {
                if (!focusRequested) {
                    focusRequester.requestFocus()
                    focusRequested = true
                }
            }
        }
    }
}

/** Dải chip lọc một chạm, cuộn ngang; chỉ chip đang chọn được tô đặc. */
@Composable
internal fun PantryTabFilterStrip(
    selected: PantryTabFilter,
    haveCount: Int,
    useSoonCount: Int,
    onSelect: (PantryTabFilter) -> Unit,
) {
    val colors = AppTheme.colors
    val animatorsEnabled = areSystemAnimatorsEnabled()
    val colorSpec = if (animatorsEnabled) tween<Color>(CHIP_COLOR_TRANSITION_MS) else snap<Color>()
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PantryTabFilter.entries.forEach { tab ->
            val isSelected = tab == selected
            val isUseSoon = tab == PantryTabFilter.USE_SOON
            val accent = if (isUseSoon) colors.cta else colors.primary
            val container by animateColorAsState(
                targetValue = if (isSelected) accent else colors.surface,
                animationSpec = colorSpec,
                label = "pantryTabContainer",
            )
            val textColor by animateColorAsState(
                targetValue = when {
                    isSelected && isUseSoon -> colors.onCta
                    isSelected -> colors.onPrimary
                    else -> colors.text
                },
                animationSpec = colorSpec,
                label = "pantryTabText",
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isSelected -> accent
                    isUseSoon && useSoonCount > 0 -> colors.cta.copy(alpha = 0.5f)
                    else -> colors.line
                },
                animationSpec = colorSpec,
                label = "pantryTabBorder",
            )
            val shape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(container)
                    .border(1.dp, borderColor, shape)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = pantryTabChipLabel(tab, haveCount, useSoonCount),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun PantryGridContent(
    cells: List<PantryCell>,
    haveCount: Int,
    useSoonCount: Int,
    selectedTab: PantryTabFilter,
    onSelectTab: (PantryTabFilter) -> Unit,
    selectedIds: Set<String>,
    onAction: (PantryGridAction) -> Unit,
    onUndo: (PantryCell) -> Unit,
    onEditQuantity: (PantryCell) -> Unit,
    onCookFromSoon: () -> Unit,
    onOpenAdd: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    voiceNote: String?,
    emptyContent: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val fullRow: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    val visible = remember(cells, selectedTab) { filterPantryCells(cells, selectedTab) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(pantryGridColumns(LocalDensity.current.fontScale)),
        modifier = modifier.fillMaxSize(),
        contentPadding = pantryGridContentPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "pantry-header", span = fullRow) { header() }
        item(key = "pantry-tabs", span = fullRow) {
            PantryTabFilterStrip(selectedTab, haveCount, useSoonCount, onSelectTab)
        }
        if (voiceNote != null) {
            item(key = "pantry-voice-note", span = fullRow) { Text(voiceNote, color = colors.warnText) }
        }
        when {
            visible.isNotEmpty() -> {
                foodCards(visible, selectedIds, onAction, onUndo, onEditQuantity)
                if (selectedTab == PantryTabFilter.USE_SOON) {
                    item(key = "cook-from-soon", span = fullRow) {
                        Button(
                            onClick = onCookFromSoon,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                        ) { Text(PantryScreenCopy.cookFromSoonAction, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            haveCount == 0 -> item(key = "pantry-empty-fridge", span = fullRow) { FridgeEmptyCard(onOpenAdd) }
            else -> item(key = "pantry-empty", span = fullRow) { emptyContent() }
        }
    }
}

/** Tủ trống hẳn: thẻ ấm và nút chính mở màn chọn nguyên liệu. */
@Composable
private fun FridgeEmptyCard(onOpenAdd: () -> Unit) {
    val colors = AppTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(AppIcons.Fridge, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(40.dp))
            Text(
                "Tủ lạnh đang trống",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
            )
            Button(
                onClick = onOpenAdd,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) { Text("Chọn nguyên liệu", fontWeight = FontWeight.Bold) }
        }
    }
}

private fun LazyGridScope.foodCards(
    cells: List<PantryCell>,
    selectedIds: Set<String>,
    onAction: (PantryGridAction) -> Unit,
    onUndo: (PantryCell) -> Unit,
    onEditQuantity: (PantryCell) -> Unit,
) {
    items(cells, key = { it.ingredientId }) { cell ->
        val id = cell.ingredientId
        WarmFoodCard(
            cell = cell,
            quantity = cell.quantity,
            selected = id in selectedIds,
            onTap = {
                if (tapMarksOut(cell.have)) onUndo(cell)
                onAction(PantryGridAction.Tap(id))
            },
            onEditShelf = { onAction(PantryGridAction.OpenShelfEditor(id)) },
            onEditUnit = { onAction(PantryGridAction.OpenUnitEditor(id)) },
            onEditQuantity = { onEditQuantity(cell) },
            onIncreaseQty = { onAction(PantryGridAction.IncreaseQuantity(id)) },
            onDecreaseQty = {
                if (decreaseMarksOut(cell.quantity)) onUndo(cell)
                onAction(PantryGridAction.DecreaseQuantity(id))
            },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
internal fun PantryGridEmptyContent(message: String, resetLabel: String?, onReset: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        Modifier.fillMaxWidth().heightIn(min = 240.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = colors.muted, textAlign = TextAlign.Center)
        if (resetLabel != null) {
            TextButton(onClick = onReset, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(resetLabel, color = colors.accentText)
            }
        }
    }
}
