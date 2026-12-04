package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.data.FirebaseReceiptVisionGateway
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SCAN_BUTTON
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SCAN_EMPTY
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SCAN_LOADING
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SOURCE_CAMERA
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SOURCE_GALLERY
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SOURCE_TITLE
import com.loitu.yourrefri.feature.pantry.data.bitmapToCompactJpeg
import com.loitu.yourrefri.feature.pantry.data.parseScannedReceiptItems
import com.loitu.yourrefri.feature.pantry.data.receiptFoundLabel
import com.loitu.yourrefri.feature.pantry.data.uriToCompactJpeg
import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.loitu.yourrefri.feature.pantry.data.PANTRY_UNITS
import com.loitu.yourrefri.feature.pantry.logic.MAX_PANTRY_QUANTITY
import com.loitu.yourrefri.feature.pantry.logic.PantryCell
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.pantry.logic.SHELF_DAY_OPTIONS
import com.loitu.yourrefri.ui.components.FoodThumb
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.logic.QUICK_ADD_STAPLE_IDS
import com.loitu.yourrefri.feature.pantry.logic.formatQuantityWithUnit
import com.loitu.yourrefri.feature.pantry.logic.naturalUnitFor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.loitu.yourrefri.ui.components.areSystemAnimatorsEnabled

@Composable
internal fun QuantityInputDialog(cell: PantryCell, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val colors = AppTheme.colors
    val focusRequester = remember { FocusRequester() }
    var input by remember(cell.ingredientId) {
        val initial = cell.quantity.toString()
        mutableStateOf(TextFieldValue(initial, selection = TextRange(0, initial.length)))
    }
    val quantity = parseDirectQuantityInput(input.text)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(cell.nameVi, color = colors.text) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Số lượng (${cell.unit})") },
                supportingText = { Text("Từ 0 đến $MAX_PANTRY_QUANTITY") },
                isError = input.text.isNotBlank() && quantity == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.line,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                ),
            )
            LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
        },
        confirmButton = {
            Button(
                onClick = { quantity?.let(onSave) },
                enabled = quantity != null,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Hủy", color = colors.muted)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantryGridDialogs(
    state: PantryGridState,
    onAction: (PantryGridAction) -> Unit,
    showClear: Boolean,
    onDismissClear: () -> Unit,
    onClearAll: () -> Unit,
    showLeftover: Boolean,
    onDismissLeftover: () -> Unit,
    onSaveLeftover: (String, Int) -> Unit,
    showMicExplain: Boolean,
    onDismissMicExplain: () -> Unit,
    onRequestMic: () -> Unit,
    voicePhase: VoicePhase,
    voicePartial: String,
    onVoiceStop: () -> Unit,
    onVoiceCancel: () -> Unit,
    onVoiceRetry: () -> Unit,
    onVoiceManual: () -> Unit,
    showAdd: Boolean,
    addChoice: AddChoice,
    newFoodName: String,
    newFoodDays: Int?,
    selectedGroup: String?,
    selectedIds: Set<String>,
    addFoodError: Boolean,
    addFoodAlreadyPresent: Boolean,
    voiceHeard: String?,
    onName: (String) -> Unit,
    onDays: (Int?) -> Unit,
    onGroup: (String?) -> Unit,
    onToggleId: (String) -> Unit,
    onConfirmAdd: () -> Unit,
    onDismissAdd: () -> Unit,
    onCombo: (GroceryCombo, Set<String>) -> Unit,
    showCombo: Boolean,
    onDismissCombo: () -> Unit,
    voiceLevel: Float = 0f,
) {
    val colors = AppTheme.colors
    if (showCombo) GroceryComboSheet(GROCERY_COMBOS, state, onCombo, onDismissCombo)
    if (showClear) AlertDialog(onDismissRequest = onDismissClear, containerColor = colors.surface, title = { Text("Dọn hết tủ lạnh?", color = colors.text) }, text = { Text("Đánh dấu hết toàn bộ món đang có trong tủ? Bạn vẫn có thể Hoàn tác ngay sau đó.", color = colors.muted) }, confirmButton = { Button(onClick = { onDismissClear(); onClearAll() }, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)) { Text("Dọn hết tủ") } }, dismissButton = { TextButton(onClick = onDismissClear, modifier = Modifier.heightIn(min = 48.dp)) { Text("Hủy", color = colors.muted) } })
    if (showLeftover) QuickLeftoverDialog(onSave = onSaveLeftover, onDismiss = onDismissLeftover)
    state.unitEditor?.let { editor ->
        AlertDialog(onDismissRequest = { onAction(PantryGridAction.CancelUnitEditor) }, containerColor = colors.surface, title = { Text("Đơn vị", color = colors.text) }, text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) { PANTRY_UNITS.forEach { unit -> ShelfDayOption(unit, unit == editor.selectedUnit) { onAction(PantryGridAction.PickUnit(unit)) } } } }, confirmButton = { TextButton(onClick = { onAction(PantryGridAction.SaveUnitEditor) }) { Text("Lưu", color = colors.accentText) } }, dismissButton = { TextButton(onClick = { onAction(PantryGridAction.CancelUnitEditor) }) { Text("Hủy", color = colors.muted) } })
    }
    state.editor?.let { editor ->
        AlertDialog(onDismissRequest = { onAction(PantryGridAction.CancelShelfEditor) }, containerColor = colors.surface, title = { Text("Hạn ước tính", color = colors.text) }, text = { Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) { ShelfDayOption("Theo gợi ý mặc định", editor.selectedDays == null) { onAction(PantryGridAction.PickShelfDays(null)) }; SHELF_DAY_OPTIONS.forEach { d -> ShelfDayOption("$d ngày", editor.selectedDays == d) { onAction(PantryGridAction.PickShelfDays(d)) } } } }, confirmButton = { TextButton(onClick = { onAction(PantryGridAction.SaveShelfEditor) }) { Text("Lưu", color = colors.accentText) } }, dismissButton = { TextButton(onClick = { onAction(PantryGridAction.CancelShelfEditor) }) { Text("Hủy", color = colors.muted) } })
    }
    if (showMicExplain) AlertDialog(onDismissRequest = onDismissMicExplain, containerColor = colors.surface, title = { Text(VOICE_MIC_TITLE, color = colors.text) }, text = { Text(VOICE_MIC_EXPLAIN, color = colors.muted) }, confirmButton = { TextButton(onClick = { onDismissMicExplain(); onRequestMic() }) { Text("Tiếp tục", color = colors.accentText) } }, dismissButton = { TextButton(onClick = onDismissMicExplain) { Text("Để sau", color = colors.muted) } })
    if (voicePhase != VoicePhase.IDLE) {
        VoiceSheet(voicePhase, voicePartial, onVoiceStop, onVoiceCancel, onVoiceRetry, onVoiceManual, voiceLevel = voiceLevel)
    }
    if (showAdd) PantryAddFoodSheet(state, addChoice, newFoodName, newFoodDays, selectedGroup, selectedIds, addFoodError, addFoodAlreadyPresent, voiceHeard, onName, onDays, onGroup, onToggleId, onConfirmAdd, onDismissAdd)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PantryAddFoodSheet(state: PantryGridState, choice: AddChoice, name: String, days: Int?, group: String?, selectedIds: Set<String>, error: Boolean, alreadyPresent: Boolean, heard: String?, onName: (String) -> Unit, onDays: (Int?) -> Unit, onGroup: (String?) -> Unit, onToggleId: (String) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    val isOther = choice == AddChoice.ADD_OTHER
    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), containerColor = colors.background) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (isOther) addChoiceLabel(choice) else AddFoodSheetCopy.title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.text)
            Text(AddFoodSheetCopy.subtitle, color = colors.muted)
            PantryAddFoodBody(state, choice, name, days, group, selectedIds, error, alreadyPresent, heard, onName, onDays, onGroup, onToggleId, onConfirm)
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(AddFoodSheetCopy.closeLabel, color = colors.muted) }
        }
    }
}

/** Màn "Chọn đồ có sẵn" toàn màn hình (route PantryAdd): lưới 2 cột, chạm chọn, chỉnh số lượng ngay trên thẻ. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PantryAddFullScreen(state: PantryGridState, onAction: (PantryGridAction) -> Unit, onClose: () -> Unit) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    BackHandler(onBack = onClose)
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    var selectedQuantities by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val suggestions = ingredientOnlySuggestions(quickAddSuggestions(state, name, Int.MAX_VALUE, group))
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanner = remember(context) { FirebaseReceiptVisionGateway(context.applicationContext) }
    var showScanSource by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanStatus by remember { mutableStateOf<String?>(null) }

    // Ảnh đã nén (hoặc null nếu lỗi/hủy) -> Gemini -> món khớp danh mục, cộng dồn vào lựa chọn (tối đa 20/món).
    fun scanImage(prepare: suspend () -> ByteArray?) {
        scope.launch {
            scanning = true
            scanStatus = null
            try {
                val jpeg = prepare() ?: return@launch
                val raw = scanner.scanJpeg(jpeg)
                val found = parseScannedReceiptItems(raw.orEmpty(), state.ingredients)
                if (found.isEmpty()) {
                    scanStatus = RECEIPT_SCAN_EMPTY
                } else {
                    selectedQuantities = found.entries.fold(selectedQuantities) { acc, (id, qty) ->
                        setQuickAddQuantity(acc, id, (acc[id] ?: 0) + qty)
                    }
                    scanStatus = receiptFoundLabel(found.size)
                }
            } finally {
                scanning = false
            }
        }
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) scanImage { withContext(Dispatchers.IO) { bitmapToCompactJpeg(bitmap) } }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scanImage { uriToCompactJpeg(context, uri) }
    }

    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) { Icon(AppIcons.Back, contentDescription = "Quay lại", tint = colors.text) }
            Text("Chọn đồ có sẵn", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = { showScanSource = true },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.line),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accentText),
            ) { Text(RECEIPT_SCAN_BUTTON, style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            quickAddGroupOptions().forEach { option ->
                FilterChip(
                    selected = group == option.groupId,
                    onClick = { group = option.groupId },
                    label = { Text(option.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary),
                )
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text(AddFoodSheetCopy.searchPlaceholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.primary, unfocusedBorderColor = colors.line, focusedTextColor = colors.text, unfocusedTextColor = colors.text),
        )
        if (scanning) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), color = colors.primary, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(RECEIPT_SCAN_LOADING, color = colors.muted)
            }
        } else {
            scanStatus?.let { status ->
                Text(status, color = colors.text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
        }
        val staples = if (name.isBlank() && group == null) {
            val present = state.ingredients.associateBy { it.id }
            QUICK_ADD_STAPLE_IDS.mapNotNull { present[it] }
        } else {
            emptyList()
        }
        if (staples.isNotEmpty()) {
            Text(
                "Hay mua nhanh",
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                staples.forEach { item ->
                    val qty = selectedQuantities[item.id] ?: 0
                    FilterChip(
                        selected = qty > 0,
                        onClick = { selectedQuantities = setQuickAddQuantity(selectedQuantities, item.id, qty + 1) },
                        label = {
                            Text(if (qty > 0) "✓ ${item.nameVi} (${formatQuantityWithUnit(qty, item.id, item.group)})" else item.nameVi)
                        },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary),
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(suggestions, key = { it.id }) { item ->
                val qty = selectedQuantities[item.id] ?: 0
                QuickAddRow(
                    name = item.nameVi,
                    ingredientId = item.id,
                    group = item.group,
                    quantity = qty,
                    onQuantityChange = { selectedQuantities = setQuickAddQuantity(selectedQuantities, item.id, it) },
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    quickAddActionsWithQuantities(selectedQuantities, null).forEach(onAction)
                    onClose()
                },
                enabled = selectedQuantities.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) { Text(quickAddTotalSummaryLabel(selectedQuantities), fontWeight = FontWeight.Bold) }
        }
    }
    if (showScanSource) {
        Dialog(onDismissRequest = { showScanSource = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, shadowElevation = 10.dp) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        RECEIPT_SOURCE_TITLE,
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.text,
                    )
                    Button(
                        onClick = {
                            showScanSource = false
                            takePicture.launch(null)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    ) { Text(RECEIPT_SOURCE_CAMERA, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            showScanSource = false
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, colors.line),
                    ) { Text(RECEIPT_SOURCE_GALLERY, color = colors.text) }
                }
            }
        }
    }
}

/** Dòng 1 cột: chạm bất kỳ đâu để +1; chưa chọn thì hiện nút "+ 1 đơn vị", đã chọn thì hiện bộ chỉnh `−  [2 bó]  +`. */
@Composable
private fun QuickAddRow(
    name: String,
    ingredientId: String,
    group: String,
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
) {
    val colors = AppTheme.colors
    val selected = quantity > 0
    val animEnabled = areSystemAnimatorsEnabled()
    val rowFill by animateColorAsState(
        if (selected) colors.primarySoft else colors.surfaceSoft,
        animationSpec = if (animEnabled) tween(200) else snap(),
        label = "quickAddRowFill",
    )
    val rowBorder by animateColorAsState(
        if (selected) colors.primary else colors.line,
        animationSpec = if (animEnabled) tween(200) else snap(),
        label = "quickAddRowBorder",
    )
    Surface(
        onClick = { onQuantityChange(quantity + 1) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        shape = RoundedCornerShape(16.dp),
        color = rowFill,
        border = BorderStroke(if (selected) 2.dp else 1.dp, rowBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FoodThumb(ingredientId = ingredientId, size = 40.dp, shape = RoundedCornerShape(10.dp))
            Text(
                name,
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (animEnabled) fadeIn() togetherWith fadeOut() else EnterTransition.None togetherWith ExitTransition.None
                },
                label = "quickAddQuantityToggle",
            ) { isSelected ->
                if (isSelected) {
                    QuickAddQuantityStepper(
                        quantity = quantity,
                        label = formatQuantityWithUnit(quantity, ingredientId, group),
                        onChange = onQuantityChange,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.line),
                    ) {
                        Text(
                            "+ 1 ${naturalUnitFor(ingredientId, group)}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                            color = colors.accentText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** Bộ chỉnh số lượng `−  [label]  +`; giảm về 0 thì món bị bỏ chọn (xử lý ở nơi gọi). */
@Composable
internal fun QuickAddQuantityStepper(quantity: Int, label: String, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        IconButton(onClick = { onChange(quantity - 1) }, modifier = Modifier.size(40.dp)) {
            Icon(AppIcons.Minus, contentDescription = "Giảm", tint = colors.text)
        }
        Text(
            label,
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 64.dp),
        )
        IconButton(
            onClick = { onChange(quantity + 1) },
            enabled = quantity < MAX_QUICK_ADD_QUANTITY,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(AppIcons.Plus, contentDescription = "Tăng", tint = colors.accentText)
        }
    }
}

/** Hộp xác nhận sau khi nghe giọng nói: chỉnh số lượng từng món rồi thêm vào tủ, không mở lại màn chọn. */
@Composable
internal fun VoiceConfirmAddDialog(
    ingredients: List<Ingredient>,
    quantities: Map<String, Int>,
    onChangeQuantity: (String, Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    val byId = remember(ingredients) { ingredients.associateBy { it.id } }
    val haptic = LocalHapticFeedback.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            shadowElevation = 10.dp,
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Đã nghe ${quantities.size} món",
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Close, contentDescription = "Đóng", tint = colors.text)
                    }
                }
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quantities.forEach { (id, qty) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                byId[id]?.nameVi ?: id,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            QuickAddQuantityStepper(
                                quantity = qty,
                                label = byId[id]?.let { formatQuantityWithUnit(qty, id, it.group) } ?: "$qty",
                                onChange = { onChangeQuantity(id, it) },
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirm()
                    },
                    enabled = quantities.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) { Text("Thêm vào tủ", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantryAddFoodBody(state: PantryGridState, choice: AddChoice, name: String, days: Int?, group: String?, selectedIds: Set<String>, error: Boolean, alreadyPresent: Boolean, heard: String?, onName: (String) -> Unit, onDays: (Int?) -> Unit, onGroup: (String?) -> Unit, onToggleId: (String) -> Unit, onConfirm: () -> Unit) {
    val colors = AppTheme.colors
    val isOther = choice == AddChoice.ADD_OTHER
    val suggestions = ingredientOnlySuggestions(quickAddSuggestions(state, name, Int.MAX_VALUE, group)).takeUnless { isOther }.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        run {
            heard?.let { Text(voiceHeardLine(it), color = colors.ctaText, modifier = Modifier.fillMaxWidth().padding(8.dp)) }
            if (!isOther) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { quickAddGroupOptions().forEach { option -> FilterChip(selected = group == option.groupId, onClick = { onGroup(option.groupId) }, label = { Text(option.label) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary)) } }
            OutlinedTextField(name, onName, placeholder = { Text(AddFoodSheetCopy.searchPlaceholder) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.primary, unfocusedBorderColor = colors.line, focusedTextColor = colors.text, unfocusedTextColor = colors.text))
            if (error) Text(if (alreadyPresent) AddFoodSheetCopy.alreadyPresent else PantrySearchCopy.notFound, color = colors.warnText)
            suggestions.chunked(quickAddGridColumns(LocalDensity.current.fontScale)).forEach { row -> FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { item -> QuickAddTile(item.nameVi, item.id, item.id in selectedIds, { onToggleId(item.id) }, Modifier.weight(1f)) } } }
            AddFoodEstimateSection(state, name, selectedIds, days, onDays)
            Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)) { Text(if (isOther) "Thêm vào tủ" else addSelectionLabel(selectedIds.size), fontWeight = FontWeight.Bold) }
        }
    }
}

