package com.loitu.yourrefri.feature.pantry.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.content.ContextCompat
import com.loitu.yourrefri.feature.pantry.logic.PantryCell
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.pantry.logic.cellsOf
import com.loitu.yourrefri.ui.theme.AppTheme
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class StorageTab { ALL, FRIDGE, FREEZER, SOON }

@Composable
@OptIn(ExperimentalTime::class)
fun PantryGridScreen(
    state: PantryGridState,
    onAction: (PantryGridAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
    voiceInputEnabled: Boolean = true,
    onCookFromSoon: () -> Unit = {},
    onOpenFullAddFood: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filters by remember { mutableStateOf(PantryGridFilters()) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var addMenuOpen by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var addChoice by remember { mutableStateOf(AddChoice.ADD_INGREDIENT) }
    var newFoodName by remember { mutableStateOf("") }
    var newFoodDays by remember { mutableStateOf<Int?>(null) }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var addFoodError by remember { mutableStateOf(false) }
    var addFoodAlreadyPresent by remember { mutableStateOf(false) }
    var voiceHeard by remember { mutableStateOf<String?>(null) }
    var showClear by remember { mutableStateOf(false) }
    var showCombo by remember { mutableStateOf(false) }
    var showLeftover by remember { mutableStateOf(false) }
    var quantityEditorId by remember { mutableStateOf<String?>(null) }
    var showMicExplain by remember { mutableStateOf(false) }
    var voicePhase by remember { mutableStateOf(VoicePhase.IDLE) }
    var voicePartial by remember { mutableStateOf("") }
    var voiceLevel by remember { mutableFloatStateOf(0f) }
    var voiceNote by remember { mutableStateOf<String?>(null) }
    var voiceConfirmQuantities by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val voiceAvailable = voiceInputEnabled && remember { isVoiceInputAvailable(context) }
    val voiceGate = remember(context) {
        val clock = Clock.System
        VoicePreFlightGate(
            SharedPrefsVoiceQuotaStore(context),
            nowMs = { clock.now().toEpochMilliseconds() },
            todayKey = { clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString() },
        )
    }
    val sessionHolder = remember { arrayOfNulls<VoiceSession>(1) }

    fun endVoiceSession() {
        sessionHolder[0]?.destroy()
        sessionHolder[0] = null
        voiceLevel = 0f
    }
    fun dismissAdd() { showAdd = false; newFoodName = ""; newFoodDays = null; selectedGroup = null; selectedIds = emptySet(); voiceHeard = null; addFoodError = false; addFoodAlreadyPresent = false; addChoice = AddChoice.ADD_INGREDIENT }
    fun openAdd(prefill: String = "", preselected: Set<String> = emptySet(), heard: String? = null, choice: AddChoice = AddChoice.ADD_INGREDIENT) { addChoice = choice; newFoodName = prefill; selectedIds = preselected; voiceHeard = heard; newFoodDays = null; selectedGroup = null; addFoodError = false; addFoodAlreadyPresent = false; showAdd = true }
    fun note(message: String) { snackbarHostState?.let { host -> scope.launch { host.currentSnackbarData?.dismiss(); host.showSnackbar(message, duration = SnackbarDuration.Short) } } ?: run { voiceNote = message } }
    fun offerUndo(cell: PantryCell, restoreQuantity: Boolean = false) {
        val host = snackbarHostState ?: return
        scope.launch {
            host.currentSnackbarData?.dismiss()
            if (host.showSnackbar(markedOutMessage(cell.nameVi), actionLabel = UNDO_LABEL, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                onAction(PantryGridAction.Tap(cell.ingredientId))
                if (restoreQuantity && cell.quantity > 1) {
                    onAction(PantryGridAction.SetQuantity(cell.ingredientId, cell.quantity))
                }
            }
        }
    }
    fun clearAll() { val actions = clearAllPantryActions(state); actions.forEach(onAction); snackbarHostState?.let { host -> scope.launch { host.currentSnackbarData?.dismiss(); val job = launch { if (host.showSnackbar("Đã dọn hết ${actions.size} món khỏi tủ", actionLabel = "Hoàn tác", duration = SnackbarDuration.Indefinite) == SnackbarResult.ActionPerformed) actions.forEach(onAction) }; delay(5_000); if (job.isActive) host.currentSnackbarData?.dismiss() } } }
    fun startListening() {
        endVoiceSession()
        voicePartial = ""
        voicePhase = VoicePhase.LISTENING
        val session = startVoiceSession(
            context = context,
            onPartial = { voicePartial = it },
            onResult = { text ->
                val fromCloud = voicePhase == VoicePhase.CLOUD_PROCESSING
                endVoiceSession()
                val parsed = parseVoiceItems(text, state.ingredients)
                if (fromCloud) voiceGate.recordParseOutcome(parsed.size)
                val addable = parsed.filter { state.pantry[it]?.have != true }
                when {
                    parsed.isEmpty() -> voicePhase = VoicePhase.NOT_HEARD
                    addable.isEmpty() -> {
                        voicePhase = VoicePhase.IDLE
                        note(VOICE_ALREADY_HAVE)
                    }
                    else -> {
                        voicePhase = VoicePhase.IDLE
                        voiceConfirmQuantities = addable.associateWith { 1 }
                    }
                }
            },
            onFailure = { failure ->
                endVoiceSession()
                voicePhase = when (failure) {
                    VoiceFailure.NOTHING_HEARD -> VoicePhase.NOT_HEARD
                    VoiceFailure.LANGUAGE_PACK_MISSING -> VoicePhase.LANGUAGE_PACK_MISSING
                    VoiceFailure.TOO_SHORT -> VoicePhase.TOO_SHORT
                    VoiceFailure.COOLDOWN -> VoicePhase.COOLDOWN
                    VoiceFailure.QUOTA_REACHED -> VoicePhase.QUOTA_REACHED
                    VoiceFailure.UNAVAILABLE -> VoicePhase.ERROR
                }
            },
            onRms = { voiceLevel = it },
            gate = voiceGate,
            onCloudRecording = { recording ->
                voicePartial = ""
                voiceLevel = 0f
                voicePhase = if (recording) VoicePhase.CLOUD_LISTENING else VoicePhase.CLOUD_PROCESSING
            },
        )
        if (session == null) voicePhase = VoicePhase.ERROR else sessionHolder[0] = session
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) startListening() else note(VOICE_MIC_DENIED) }
    DisposableEffect(Unit) { onDispose { endVoiceSession() } }
    BackHandler(enabled = addMenuOpen) { addMenuOpen = false }
    LaunchedEffect(voicePhase) { if (voicePhase == VoicePhase.LISTENING) { delay(10_000); if (voicePhase == VoicePhase.LISTENING) { endVoiceSession(); voicePhase = VoicePhase.NOT_HEARD } } }

    val allCells = remember(state.ingredients, state.pantry, state.today, state.quantities, state.unitOverrides) {
        cellsOf(state)
    }
    val storageTab = filters.storageTab
    val presentOnly = filters.presentOnly
    val selectedCategories = filters.selectedCategories
    val visibleCells = remember(allCells, storageTab, presentOnly) {
        pantryGridPresentation(allCells, storageTab, presentOnly).visibleCells
    }
    val categoryCells = remember(visibleCells, selectedCategories) {
        filterByCategories(visibleCells, selectedCategories)
    }
    val cells = if (searchOpen) {
        remember(categoryCells, searchQuery) { filterCellsBySearch(categoryCells, searchQuery) }
    } else categoryCells
    val emptyMessage = when (pantryGridEmptyState(state.ingredients.size, cells.size, filters)) {
        PantryGridEmptyState.CATALOG_EMPTY -> "Danh mục thực phẩm chưa có món nào."
        PantryGridEmptyState.NO_PRESENT_ITEMS -> "Chưa có món nào được ghi nhận trong tủ."
        PantryGridEmptyState.NO_PRESENT_IN_LOCATION -> "Chưa có món nào đang có trong ngăn này."
        PantryGridEmptyState.NO_ITEMS_IN_LOCATION -> "Danh mục này chưa có món nào."
        PantryGridEmptyState.NO_SOON_ITEMS -> PantryScreenCopy.soonEmpty
        PantryGridEmptyState.NONE -> "Chưa có món phù hợp với lựa chọn này."
    }
    val noCategories = filters.selectedCategories.isEmpty()
    Box(modifier.fillMaxSize().background(colors.background)) {
        PantryGridContent(
            state = state,
            cells = cells,
            selectedIds = selectedIds,
            filters = filters,
            onFilters = { filters = it },
            onAction = onAction,
            onUndo = { offerUndo(it) },
            onEditQuantity = { quantityEditorId = it.ingredientId },
            onCookFromSoon = onCookFromSoon,
            modifier = if (addMenuOpen) Modifier.clearAndSetSemantics {} else Modifier,
            header = {
                PantryGridHeader(
                    searchOpen = searchOpen,
                    query = searchQuery,
                    onToggleSearch = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    onQueryChange = { searchQuery = it },
                    onClear = {
                        if (clearAllPantryActions(state).isEmpty()) note("Tủ nhà mình đang trống rồi.")
                        else showClear = true
                    },
                )
            },
            voiceNote = voiceNote,
            emptyContent = {
                PantryGridEmptyContent(
                    message = when {
                        noCategories -> "Chọn nhóm thực phẩm để xem món trong tủ."
                        searchOpen && searchQuery.isNotBlank() -> PantrySearchCopy.notFound
                        else -> emptyMessage
                    },
                    resetLabel = when {
                        noCategories -> "Chọn lại cả 3 nhóm"
                        filters != PantryGridFilters() -> "Xem tất cả món"
                        else -> null
                    },
                    onReset = {
                        filters = if (noCategories) filters.copy(selectedCategories = ALL_PANTRY_CATEGORIES)
                        else filters.showAllItems()
                    },
                )
            },
        )
        PantryAddSpeedDial(
            open = addMenuOpen,
            voiceAvailable = voiceAvailable,
            onOpenChange = { addMenuOpen = it },
            onFeature = { feature ->
                when (feature) {
                    PantryAddFeature.INGREDIENT -> onOpenFullAddFood?.invoke() ?: openAdd(choice = AddChoice.ADD_INGREDIENT)
                    PantryAddFeature.OTHER -> openAdd(choice = AddChoice.ADD_OTHER)
                    PantryAddFeature.LEFTOVER -> showLeftover = true
                    PantryAddFeature.COMBO -> showCombo = true
                    PantryAddFeature.VOICE -> {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            startListening()
                        } else {
                            showMicExplain = true
                        }
                    }
                }
            },
            modifier = Modifier.matchParentSize().padding(bottom = com.loitu.yourrefri.ui.LocalFloatingBarInset.current),
        )
    }
    allCells.firstOrNull { it.ingredientId == quantityEditorId && it.have }?.let { cell ->
        QuantityInputDialog(
            cell = cell,
            onDismiss = { quantityEditorId = null },
            onSave = { quantity ->
                if (quantity == 0) offerUndo(cell, restoreQuantity = true)
                onAction(PantryGridAction.SetQuantity(cell.ingredientId, quantity))
                quantityEditorId = null
            },
        )
    }
    PantryGridDialogs(
        state = state,
        onAction = onAction,
        showClear = showClear,
        onDismissClear = { showClear = false },
        onClearAll = ::clearAll,
        showLeftover = showLeftover,
        onDismissLeftover = { showLeftover = false },
        onSaveLeftover = { name, days ->
            if (name.isNotBlank()) {
                onAction(PantryGridAction.AddCustomFood(name, clampLeftoverDays(days), "khac", "leftover", true))
                note("Đã cất $name vào Đồ ăn thừa")
            }
            showLeftover = false
        },
        showMicExplain = showMicExplain,
        onDismissMicExplain = { showMicExplain = false },
        onRequestMic = { micPermission.launch(Manifest.permission.RECORD_AUDIO) },
        // The voice sheet below reads RMS in its own recomposition scope.
        voicePhase = VoicePhase.IDLE,
        voicePartial = "",
        onVoiceStop = {},
        onVoiceCancel = {},
        onVoiceRetry = {},
        onVoiceManual = {},
        showAdd = showAdd,
        addChoice = addChoice,
        newFoodName = newFoodName,
        newFoodDays = newFoodDays,
        selectedGroup = selectedGroup,
        selectedIds = selectedIds,
        addFoodError = addFoodError,
        addFoodAlreadyPresent = addFoodAlreadyPresent,
        voiceHeard = voiceHeard,
        onName = {
            newFoodName = it
            addFoodError = false
            addFoodAlreadyPresent = false
        },
        onDays = { newFoodDays = it },
        onGroup = { selectedGroup = it },
        onToggleId = { selectedIds = toggleQuickAddSelection(selectedIds, it) },
        onConfirmAdd = {
            val existing = state.ingredients.map { it.nameVi }.toSet()
            val actions = if (addChoice == AddChoice.ADD_OTHER) {
                listOfNotNull(
                    if (canAddOther(newFoodName, existing)) {
                        PantryGridAction.AddCustomFood(newFoodName.trim(), newFoodDays ?: 3, "khac", "fresh", false)
                    } else null,
                )
            } else {
                ingredientOnlyConfirmActions(state, selectedIds, newFoodName, newFoodDays)
            }
            if (actions.isNotEmpty()) {
                actions.forEach(onAction)
                dismissAdd()
            } else {
                addFoodError = true
                addFoodAlreadyPresent = selectedIds.any { state.pantry[it]?.have == true }
            }
        },
        onDismissAdd = ::dismissAdd,
        onCombo = { combo, selectedIds ->
            val actions = comboActionsForSelected(combo, selectedIds, state)
            actions.forEach(onAction)
            if (actions.isNotEmpty()) note("Đã thêm ${actions.size} món vào tủ")
            showCombo = false
        },
        showCombo = showCombo,
        onDismissCombo = { showCombo = false },
    )
    if (voicePhase != VoicePhase.IDLE) {
        PantryVoiceSheet(
            phase = voicePhase,
            partial = voicePartial,
            voiceLevel = { voiceLevel },
            onStop = {
                voiceLevel = 0f
                sessionHolder[0]?.stop()
            },
            onCancel = {
                endVoiceSession()
                voicePhase = VoicePhase.IDLE
            },
            onRetry = ::startListening,
            onManual = {
                endVoiceSession()
                voicePhase = VoicePhase.IDLE
                openAdd()
            },
        )
    }
    if (voiceConfirmQuantities.isNotEmpty()) {
        VoiceConfirmAddDialog(
            ingredients = state.ingredients,
            quantities = voiceConfirmQuantities,
            onChangeQuantity = { id, quantity -> voiceConfirmQuantities = setQuickAddQuantity(voiceConfirmQuantities, id, quantity) },
            onConfirm = {
                val count = voiceConfirmQuantities.size
                quickAddActionsWithQuantities(voiceConfirmQuantities, null).forEach(onAction)
                note("Đã thêm $count món vào tủ")
                voiceConfirmQuantities = emptyMap()
            },
            onDismiss = { voiceConfirmQuantities = emptyMap() },
        )
    }
}

@Composable
private fun PantryVoiceSheet(
    phase: VoicePhase,
    partial: String,
    voiceLevel: () -> Float,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onManual: () -> Unit,
) {
    val level = if (phase == VoicePhase.LISTENING || phase == VoicePhase.CLOUD_LISTENING) voiceLevel() else 0f
    VoiceSheet(phase, partial, onStop, onCancel, onRetry, onManual, voiceLevel = level)
}
