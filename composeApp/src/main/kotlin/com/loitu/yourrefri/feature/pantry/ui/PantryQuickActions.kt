package com.loitu.yourrefri.feature.pantry.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.ui.components.FoodThumb
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme

data class GroceryCombo(val id: String, val titleVi: String, val subtitleVi: String, val ingredientIds: List<String>)

internal val GROCERY_COMBOS = listOf(
    GroceryCombo("weekly", "Đi chợ tuần cơ bản", "Mâm cơm gọn cho ngày thường", listOf("thit-heo", "trung-ga", "rau-muong", "ca-chua", "hanh-la")),
    GroceryCombo("spice", "Bổ sung gia vị bếp nhà", "Những món hay dùng", listOf("nuoc-mam", "dau-an", "toi")),
    GroceryCombo("weekend", "Cuối tuần đổi vị", "Thêm chút mới cho bữa nhà", listOf("suon-heo", "muc", "dua-leo")),
)

internal val LEFTOVER_PRESETS = listOf("Thịt kho trứng (hộp dư)", "Canh rau (tô dư)", "Cơm nguội (hộp mát)")

internal fun comboActionsFor(combo: GroceryCombo, state: PantryGridState): List<PantryGridAction> = combo.ingredientIds.mapNotNull { id ->
    if (state.ingredients.none { it.id == id }) null
    else if (state.pantry[id]?.have == true) PantryGridAction.IncreaseQuantity(id)
    else PantryGridAction.AddIngredient(id, null)
}

internal fun clearAllPantryActions(state: PantryGridState): List<PantryGridAction.Tap> =
    state.ingredients.mapNotNull { ingredient ->
        ingredient.id.takeIf { state.pantry[it]?.have == true }?.let(PantryGridAction::Tap)
    }

internal data class ComboIngredientItem(val id: String, val nameVi: String, val alreadyHave: Boolean)

internal fun comboItemsFor(combo: GroceryCombo, state: PantryGridState): List<ComboIngredientItem> =
    combo.ingredientIds.mapNotNull { id ->
        state.ingredients.firstOrNull { it.id == id }?.let { ingredient ->
            ComboIngredientItem(id, ingredient.nameVi, state.pantry[id]?.have == true)
        }
    }

internal fun comboActionsForSelected(
    combo: GroceryCombo,
    selectedIds: Set<String>,
    state: PantryGridState,
): List<PantryGridAction> =
    comboActionsFor(combo.copy(ingredientIds = combo.ingredientIds.filter { it in selectedIds }), state)

internal fun comboChipLabel(item: ComboIngredientItem): String =
    if (item.alreadyHave) "${item.nameVi} +1" else item.nameVi

internal fun comboConfirmLabel(selectedCount: Int): String =
    if (selectedCount > 0) "Thêm $selectedCount món vào tủ" else "Chọn ít nhất 1 món"

internal fun comboReviewCtaLabel(selectedCount: Int): String =
    if (selectedCount > 0) "Cất $selectedCount món vào tủ" else "Cất vào tủ"

internal fun toggleComboIngredient(selected: Set<String>, id: String): Set<String> =
    if (id in selected) selected - id else selected + id

internal fun formatLeftoverEntryName(name: String, quantity: String): String {
    val n = name.trim()
    val q = quantity.trim().replace(",", " ·")
    return if (q.isEmpty()) n else "$n ($q)"
}

internal fun clampLeftoverDays(days: Int): Int = days.coerceIn(1, 5)

internal val LEFTOVER_DAY_CHOICES = listOf(1, 2, 3)
internal const val LEFTOVER_DEFAULT_DAYS = 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GroceryComboSheet(
    combos: List<GroceryCombo>,
    state: PantryGridState,
    onConfirm: (GroceryCombo, Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    if (combos.isEmpty()) return
    val colors = AppTheme.colors
    // Bước 1: chọn gói. Bước 2: xem trước, bỏ bớt món nhà đã có rồi mới cất.
    var activeCombo by remember(combos) { mutableStateOf<GroceryCombo?>(null) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    val combo = activeCombo
    val items = combo?.let { comboItemsFor(it, state) }.orEmpty()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.background,
        contentColor = colors.text,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (combo != null) {
                    IconButton(onClick = { activeCombo = null }, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Back, contentDescription = "Quay lại", tint = colors.text)
                    }
                }
                Text(combo?.titleVi ?: "Thêm nhanh gói đi chợ", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(AppIcons.Close, contentDescription = "Đóng", tint = colors.text)
                }
            }
            if (combo == null) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    combos.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .clickable(role = Role.Button) {
                                    activeCombo = option
                                    selectedIds = comboItemsFor(option, state).map { it.id }.toSet()
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(option.titleVi, Modifier.weight(1f), color = colors.text)
                            Text("${comboItemsFor(option, state).size}", color = colors.muted)
                        }
                    }
                }
            } else {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items.forEach { item ->
                        val checked = item.id in selectedIds
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(value = checked, role = Role.Checkbox) {
                                    selectedIds = toggleComboIngredient(selectedIds, item.id)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = colors.primary, checkmarkColor = colors.onPrimary),
                            )
                            FoodThumb(item.id, size = 28.dp, shape = CircleShape)
                            Text(comboChipLabel(item), Modifier.padding(start = 12.dp), color = colors.text)
                        }
                    }
                }
                Button(
                    onClick = { onConfirm(combo, selectedIds) },
                    enabled = selectedIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Text(comboReviewCtaLabel(selectedIds.size))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickLeftoverDialog(onSave: (String, Int) -> Unit, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(LEFTOVER_DEFAULT_DAYS) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Cất món thừa", color = colors.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Tên món") }, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LEFTOVER_PRESETS.forEach { preset ->
                        FilterChip(selected = name == preset, onClick = { name = preset }, label = { Text(preset) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                OutlinedTextField(value = quantity, onValueChange = { quantity = it }, singleLine = true, label = { Text("Định lượng") }, placeholder = { Text("1 hộp · 300g…") }, modifier = Modifier.fillMaxWidth())
                Text("Hạn ước tính", color = colors.muted)
                FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LEFTOVER_DAY_CHOICES.forEach { d ->
                        FilterChip(selected = days == d, onClick = { days = clampLeftoverDays(d) }, label = { Text("$d ngày") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(formatLeftoverEntryName(name, quantity), clampLeftoverDays(days)) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Cất vào Đồ ăn thừa") }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Để sau", color = colors.muted) } },
    )
}
