package com.loitu.yourrefri.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import com.loitu.yourrefri.ui.components.ShoppingPurchaseSummaryDialog
import com.loitu.yourrefri.ui.components.shoppingQueueBoughtItems
import com.loitu.yourrefri.ui.components.shoppingQueueRemainingAfterStock
import com.loitu.yourrefri.ui.components.shoppingQueueStockIds
import com.loitu.yourrefri.ui.components.toggleBoughtId
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.loitu.yourrefri.core.network.createAuthenticatedHttpJsonClient
import com.loitu.yourrefri.feature.home.data.DiningWorkerClient
import com.loitu.yourrefri.feature.home.data.fallbackCityHint
import com.loitu.yourrefri.feature.home.data.fetchFreshCoarseLocation
import com.loitu.yourrefri.feature.home.data.resolveDiningLocation
import com.loitu.yourrefri.feature.home.domain.model.WeatherCity
import com.loitu.yourrefri.feature.home.ui.HomeScreen
import com.loitu.yourrefri.feature.home.ui.clearOverdueUndoMessage
import com.loitu.yourrefri.feature.home.ui.buildDiningWorkerFilters
import com.loitu.yourrefri.feature.home.ui.NearbyDiningFilterDialog
import com.loitu.yourrefri.feature.home.ui.normalizeDiningArea
import com.loitu.yourrefri.feature.home.ui.openNearbyDiningMaps
import com.loitu.yourrefri.feature.home.ui.openPlacePinOnMaps
import com.loitu.yourrefri.feature.home.ui.initialDiningTags
import com.loitu.yourrefri.feature.home.ui.parseDiningTags
import com.loitu.yourrefri.feature.home.ui.serializeDiningTags
import com.loitu.yourrefri.ui.components.DISMISS_QUEUE_UNDO_MESSAGE
import com.loitu.yourrefri.ui.components.toggleAllBoughtIds
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.platform.LocalContext
import com.loitu.yourrefri.feature.notice.logic.parseMealReminderConfig
import com.loitu.yourrefri.feature.notice.logic.serializeMealReminderConfig
import com.loitu.yourrefri.feature.notice.logic.EAT_OUT_SUGGESTION_COPY
import com.loitu.yourrefri.feature.notice.logic.shouldSuggestEatOutBreak
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.pantry.ui.PantryGridScreen
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.loitu.yourrefri.feature.recipe.ui.RecipeDetailScreen
import com.loitu.yourrefri.feature.recipe.ui.RecipeScreen
import com.loitu.yourrefri.feature.recipe.ui.HandsFreeCookScreen
import com.loitu.yourrefri.feature.recipe.logic.defaultMealFor
import com.loitu.yourrefri.feature.recipe.ui.findRecipeById
import com.loitu.yourrefri.feature.recipe.ui.CookDone
import com.loitu.yourrefri.feature.recipe.ui.CookDoneScreen
import com.loitu.yourrefri.feature.recipe.ui.cookDoneNames
import com.loitu.yourrefri.feature.recipe.ui.cookDoneSummary
import com.loitu.yourrefri.feature.recipe.ui.buildDirectCookPlan
import com.loitu.yourrefri.feature.recipe.ui.freezerIngredientNames
import com.loitu.yourrefri.feature.recipe.logic.DietRestriction
import com.loitu.yourrefri.feature.recipe.logic.filterRecipesByDiet
import com.loitu.yourrefri.feature.recipe.logic.availableRecipesForPlanning
import com.loitu.yourrefri.feature.recipe.logic.isDietFilterTooStrict
import com.loitu.yourrefri.feature.settings.ui.SettingsPresentation
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.loitu.yourrefri.reminder.ReminderOpenRequest
import com.loitu.yourrefri.reminder.ReminderScheduler
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.loitu.yourrefri.feature.recipe.ui.WeeklyMealPlanAction
import com.loitu.yourrefri.feature.recipe.ui.WeeklyMealPlanState
import com.loitu.yourrefri.feature.recipe.ui.recipeRequestForAllRecipes
import com.loitu.yourrefri.feature.recipe.ui.recipeRequestForHomeCard
import com.loitu.yourrefri.feature.recipe.ui.RecipeScreenMode
import com.loitu.yourrefri.feature.recipe.data.Recipe
import com.loitu.yourrefri.feature.recipe.logic.buildWeeklyMealPlan
import com.loitu.yourrefri.feature.recipe.logic.buildWeeklyShoppingList
import com.loitu.yourrefri.feature.recipe.logic.cookableRecipes
import com.loitu.yourrefri.feature.recipe.ui.spinAgainCookablePick
import com.loitu.yourrefri.feature.recipe.logic.pickRandomRecipe
import com.loitu.yourrefri.feature.recipe.ui.RandomWheelDialog
import com.loitu.yourrefri.feature.recipe.ui.RandomRecipeCopy
import com.loitu.yourrefri.feature.recipe.ui.WeeklyMealPlanSection
import com.loitu.yourrefri.feature.recipe.ui.WeeklyShoppingSection
import com.loitu.yourrefri.feature.settings.ui.SettingsScreen
import com.loitu.yourrefri.ui.components.CircleTabBar
import com.loitu.yourrefri.ui.components.FlyToFridgeOverlay
import com.loitu.yourrefri.ui.components.ShoppingQueueFloatingBox
import com.loitu.yourrefri.ui.components.ShoppingQueueFloatingCircleButton
import com.loitu.yourrefri.ui.components.shoppingQueueBuyItems
import com.loitu.yourrefri.ui.components.areSystemAnimatorsEnabled
import com.loitu.yourrefri.ui.components.shoppingQueueRemainingIds
import com.loitu.yourrefri.ui.components.shouldShowShoppingQueuePill
import com.loitu.yourrefri.ui.components.stockedToFridgeSnackbarMessage
import com.loitu.yourrefri.ui.components.tabContentDurationMs
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import com.loitu.yourrefri.ui.theme.AppColors
import com.loitu.yourrefri.ui.theme.LocalAppColors
import com.loitu.yourrefri.ui.theme.QUEUE_PILL_PULSE_MAX_SCALE
import com.loitu.yourrefri.ui.theme.bottomBarTranslucentAlpha
import com.loitu.yourrefri.ui.theme.rememberBreathingScale
import com.loitu.yourrefri.ui.theme.standardScreenContentTransform
import com.loitu.yourrefri.reminder.ReminderPopupBoxDialog
import com.loitu.yourrefri.reminder.buildReminderPopupData
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableLongStateOf
import kotlin.time.Clock
import com.loitu.yourrefri.feature.recipe.logic.CookingQueueReducer
import com.loitu.yourrefri.feature.recipe.logic.CookingQueueState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.loitu.yourrefri.navigation.AppNavReducer
import com.loitu.yourrefri.navigation.AppNavState
import com.loitu.yourrefri.navigation.AppNavStateSaver
import com.loitu.yourrefri.navigation.AppRoute
import com.loitu.yourrefri.navigation.DeepLinkRequest

// Nhãn tab cho phép xuống dòng khi cỡ chữ hệ thống lớn, để không cắt còn một từ.
internal const val NAV_LABEL_MAX_LINES = 2

// Chữ nhãn tab không vượt 18sp hiển thị, kể cả khi cỡ chữ hệ thống lớn.
internal const val NAV_LABEL_MAX_DISPLAY_SP = 18f

// Cỡ chữ đặt cho Text (sp). Compose nhân với fontScale hệ thống, nên chia lại để chữ hiển thị bị chặn.
internal fun navLabelFontSizeSp(fontScale: Float): Float =
    if (fontScale <= 0f) 14f else minOf(14f, NAV_LABEL_MAX_DISPLAY_SP / fontScale)

// Đệm đáy chừa cho thanh tab nổi (chưa gồm thanh điều hướng hệ thống).
internal val FLOATING_TAB_BAR_INSET = 84.dp

// Đệm đáy mà các màn cuộn cần chừa để mục cuối không bị thanh tab nổi che; nội dung vẫn chảy tràn sau thanh.
val LocalFloatingBarInset = compositionLocalOf { 0.dp }

internal fun floatingContentBottomInset(showBar: Boolean, navBarBottom: Dp): Dp =
    if (showBar) FLOATING_TAB_BAR_INSET + navBarBottom else 0.dp

enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", AppIcons.Home),
    PANTRY("Tủ lạnh", AppIcons.Fridge),
    RECIPES("Món ăn", AppIcons.Pot),
    SETTINGS("Cài đặt", AppIcons.User),
}

internal fun tabStateKey(tab: NavTab): String = when (tab) {
    NavTab.HOME -> "tab-home"
    NavTab.PANTRY -> "tab-pantry"
    NavTab.RECIPES -> "tab-recipes"
    NavTab.SETTINGS -> "tab-settings"
}

private data class MainScreen(
    val tab: NavTab,
    val detail: Recipe? = null,
    val cooking: Recipe? = null,
    val done: CookDone? = null,
    val history: Boolean = false,
    val recipeMode: RecipeScreenMode = RecipeScreenMode.DAILY,
) {
    val overlayDepth: Int
        get() = when {
            done != null -> 4
            cooking != null -> 3
            detail != null || history -> 2
            else -> 0
        }

    val depth: Int get() = maxOf(overlayDepth, if (recipeMode == RecipeScreenMode.WEEKLY) 1 else 0)
}

internal fun shouldComputeGlobalOverlays(showWeeklyOverlay: Boolean, showShoppingOverlay: Boolean): Boolean =
    showWeeklyOverlay || showShoppingOverlay

@OptIn(kotlin.time.ExperimentalTime::class)
@Composable
fun MainScaffold(
    state: PantryGridState,
    weeklyMealPlanState: WeeklyMealPlanState,
    onWeeklyMealPlanAction: (WeeklyMealPlanAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    recipes: List<Recipe>,
    onAction: (PantryGridAction) -> Unit,
    settings: MainScaffoldSettingsBinding = MainScaffoldSettingsBinding(),
    collections: MainScaffoldCollectionBinding = MainScaffoldCollectionBinding(),
    currentHour: (() -> Int)? = null,
    modifier: Modifier = Modifier,
    homeViewModel: com.loitu.yourrefri.feature.home.presentation.HomeViewModel? = null,
) {
    val dietRestriction = settings.uiState.dietRestriction
    val tasteProfile = settings.uiState.tasteProfile
    val favoriteIds = collections.favoriteIds
    val onToggleFavorite = collections.onToggleFavorite
    val cookHistoryState = collections.cookHistoryState
    val onRecordCook = collections.onRecordCook
    val onDeleteCook = collections.onDeleteCook
    val unlockedIds = collections.unlockedIds
    val mysteryRewardsReady = collections.mysteryRewardsReady
    val mysteryUnlockFailedId = collections.mysteryUnlockFailedId
    val onUnlockMysteryRecipe = collections.onUnlockMysteryRecipe
    // Mặc định mở Trang chủ theo triết lý Warm Minimalism. Mọi thay đổi tab/màn toàn màn hình đi qua AppNavReducer.
    var navState by rememberSaveable(stateSaver = AppNavStateSaver) { mutableStateOf(AppNavState()) }
    // Món đã tick ở hộp "Cần mua": giữ ở đây để thu gọn rồi mở lại không mất dấu tick đang chọn dở.
    var boughtIds by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() }),
    ) { mutableStateOf(emptySet<String>()) }
    var showPurchaseSummary by remember { mutableStateOf(false) }
    fun selectTab(tab: NavTab) { navState = AppNavReducer.selectTab(navState, tab) }
    var showGlobalRandomWheel by remember { mutableStateOf(false) }
    var showGlobalNoCookable by remember { mutableStateOf(false) }
    var globalRandomPick by remember { mutableStateOf<com.loitu.yourrefri.feature.recipe.logic.RandomRecipePick?>(null) }
    var requestedRecipeId by remember { mutableStateOf<String?>(null) }
    var requestedRecipeMode by remember { mutableStateOf(RecipeScreenMode.DAILY) }
    // Công thức đang mở ở màn chi tiết. Tạm dùng state cục bộ; khi có Navigation Compose sẽ thành route RecipeDetail.
    var openedRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReminderPopup by rememberSaveable { mutableStateOf(false) }
    val appContext = LocalContext.current
    val mealPrefs = appContext.getSharedPreferences("meal_reminder_config", android.content.Context.MODE_PRIVATE)
    var mealReminderConfig by remember { mutableStateOf(parseMealReminderConfig(mealPrefs.getString("config", null))) }
    var eatOutBannerDismissed by rememberSaveable { mutableStateOf(false) }
    val recentHomeCookCount = cookHistoryState.weeks.firstOrNull()?.entries?.size ?: 0
    // Công thức đang nấu ở chế độ rảnh tay (màn riêng, tạm dùng state cục bộ như màn chi tiết).
    var handsFreeRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var handsFreeTargetServings by rememberSaveable { mutableStateOf<Int?>(null) }
    // Hàng đợi nhiều món đang nấu; ticker 1 giây chỉ chạy khi có món đang hẹn giờ.
    var cookingQueue by remember { mutableStateOf(CookingQueueState()) }
    var cookingNowMs by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    val anyQueueTimer = cookingQueue.entries.any { it.timerEndEpochMs != null }
    LaunchedEffect(anyQueueTimer) {
        while (anyQueueTimer) {
            cookingNowMs = Clock.System.now().toEpochMilliseconds()
            delay(1_000)
        }
    }
    // Bấm popup nhắc: mở thẳng nấu rảnh tay của món đó (id do MainActivity đặt vào ReminderOpenRequest).
    val openRequest by ReminderOpenRequest.recipeId.collectAsState()
    LaunchedEffect(openRequest) {
        openRequest?.let {
            handsFreeRecipeId = it
            ReminderOpenRequest.consume()
        }
    }
    // Màn "Đã nấu" mở từ Trang chủ, đóng bằng nút quay lại hoặc khi đổi tab.
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var flyToFridgeBurst by remember { mutableStateOf(0) }
    fun navigateTo(route: AppRoute) {
        navState = AppNavReducer.reduce(navState, route)
        when (route) {
            AppRoute.CookHistory -> showHistory = true
            is AppRoute.RecipeDetail -> openedRecipeId = route.recipeId
            is AppRoute.HandsFreeCook -> handsFreeRecipeId = route.recipeId
            else -> Unit
        }
    }
    LaunchedEffect(Unit) {
        DeepLinkRequest.routes.collect { navigateTo(it) }
    }
    BackHandler(enabled = showHistory && handsFreeRecipeId == null) { showHistory = false }
    BackHandler(enabled = handsFreeRecipeId != null) { handsFreeRecipeId = null }
    BackHandler(enabled = handsFreeRecipeId == null && openedRecipeId != null) { openedRecipeId = null }
    val scope = rememberCoroutineScope()
    val latestPantry by rememberUpdatedState(state.pantry)
    val tabStateHolder = rememberSaveableStateHolder()
    val resolvedHomeViewModel = homeViewModel ?: remember { com.loitu.yourrefri.feature.home.presentation.HomeViewModel() }

    // Bữa người dùng chọn ở Trang chủ; null = chưa chọn thì theo giờ. Giữ ở đây để không mất khi đổi tab.
    var chosenMeal by rememberSaveable { mutableStateOf<com.loitu.yourrefri.feature.recipe.data.MealSlot?>(null) }
    val currentMeal = chosenMeal ?: defaultMealFor(state.hourOfDay)

    // Nấu xong thì hiện màn chúc mừng rồi về Trang chủ (thay cho thông báo nhỏ dễ bỏ qua).
    var cookDone by remember { mutableStateOf<CookDone?>(null) }
    fun goHomeAfterCook() {
        cookDone = null
        handsFreeRecipeId = null
        openedRecipeId = null
        showHistory = false
        requestedRecipeId = null
        selectTab(NavTab.HOME)
    }
    BackHandler(enabled = cookDone != null) { goHomeAfterCook() }
    BackHandler(enabled = AppNavReducer.hasBackTarget(navState)) { navState = AppNavReducer.popBack(navState) }

    // Chế độ ăn lọc danh sách gợi ý một lần ở đây, mọi màn dùng chung. Lọc hết món thì nới ra và nhắn nhẹ.
    val availableRecipes = remember(recipes, unlockedIds) { availableRecipesForPlanning(recipes, unlockedIds) }
    val dietTooStrict = remember(availableRecipes, dietRestriction, state.ingredients) {
        isDietFilterTooStrict(availableRecipes, dietRestriction, state.ingredients)
    }
    val visibleRecipes = remember(availableRecipes, dietRestriction, dietTooStrict, state.ingredients) {
        if (dietTooStrict) availableRecipes else filterRecipesByDiet(availableRecipes, dietRestriction, state.ingredients)
    }
    val globalWeeklyPlan = if (shouldComputeGlobalOverlays(navState.fullScreenRoute == AppRoute.WeeklyPlan, navState.fullScreenRoute == AppRoute.Shopping || navState.shoppingQueuePinned)) {
        remember(
            visibleRecipes, state, weeklyMealPlanState.goal, weeklyMealPlanState.preferences,
            weeklyMealPlanState.swappedOffsets, tasteProfile, weeklyMealPlanState.includeLunchMealPrep,
        ) {
            buildWeeklyMealPlan(
                visibleRecipes, state, weeklyMealPlanState.goal, weeklyMealPlanState.preferences,
                weeklyMealPlanState.swappedOffsets, tasteProfile,
                separateLunchAndDinner = weeklyMealPlanState.includeLunchMealPrep,
            )
        }
    } else null
    val ingredientNames = remember(state.ingredients) {
        state.ingredients.associate { it.id to it.nameVi }
    }
    val globalShopping = if (globalWeeklyPlan != null) {
        remember(
            globalWeeklyPlan, state, weeklyMealPlanState.preferences,
            weeklyMealPlanState.includeLunchMealPrep, weeklyMealPlanState.servings,
        ) {
            buildWeeklyShoppingList(
                globalWeeklyPlan, state, weeklyMealPlanState.preferences,
                includeLunchMealPrep = weeklyMealPlanState.includeLunchMealPrep,
                servings = weeklyMealPlanState.servings,
            )
        }
    } else null
    // Chỉ đếm món thực sự còn cần mua. globalShopping == null (chưa tính xong) thì không đụng tới trạng thái ghim.
    val queueBuyItems = globalShopping?.let(::shoppingQueueBuyItems).orEmpty()
    val queueRemainingCount = shoppingQueueRemainingIds(queueBuyItems.map { it.ingredient.id }, weeklyMealPlanState.uncheckedIds).size
    LaunchedEffect(globalShopping != null, queueBuyItems.isEmpty(), navState.shoppingQueueExpanded) {
        if (globalShopping != null && queueBuyItems.isEmpty() && navState.shoppingQueueExpanded) {
            navState = AppNavReducer.collapseQueue(navState)
        }
    }
    fun stockIngredients(ids: List<String>) {
        ids.groupingBy { it }.eachCount().forEach { (id, needed) ->
            if (state.pantry[id]?.have != true) {
                onAction(PantryGridAction.AddIngredient(id, null))
                repeat((needed - 1).coerceAtLeast(0)) { onAction(PantryGridAction.IncreaseQuantity(id)) }
            } else repeat(needed.coerceAtLeast(0)) { onAction(PantryGridAction.IncreaseQuantity(id)) }
        }
    }
    fun clearOverdue(ids: List<String>) {
        val clearedIds = ids.filter { latestPantry[it]?.have == true }
        if (clearedIds.isEmpty()) return

        clearedIds.forEach { onAction(PantryGridAction.Tap(it)) }
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val undoJob = launch {
                val result = snackbarHostState.showSnackbar(
                    message = clearOverdueUndoMessage(clearedIds.size),
                    actionLabel = "Hoàn tác",
                    duration = SnackbarDuration.Indefinite,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    clearedIds.filter { latestPantry[it]?.have != true }
                        .forEach { onAction(PantryGridAction.Tap(it)) }
                }
            }
            delay(5_000)
            undoJob.cancel()
        }
    }

    LaunchedEffect(dietTooStrict, dietRestriction) {
        if (dietTooStrict) snackbarHostState.showSnackbar(SettingsPresentation.dietTooStrictNotice)
    }
    LaunchedEffect(navState.tab, recentHomeCookCount, mealReminderConfig.suggestEatOutEnabled, eatOutBannerDismissed) {
        if (navState.tab == NavTab.HOME &&
            shouldSuggestEatOutBreak(recentHomeCookCount, mealReminderConfig.suggestEatOutEnabled, eatOutBannerDismissed)
        ) {
            eatOutBannerDismissed = true
            // scope.launch để việc đặt cờ phía trên không hủy snackbar (LaunchedEffect khởi chạy lại khi key đổi).
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = EAT_OUT_SUGGESTION_COPY,
                    actionLabel = "Xem quán",
                    withDismissAction = true,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) navigateTo(AppRoute.Dining)
            }
        }
    }
    val handsFreeRecipe = findRecipeById(handsFreeRecipeId, visibleRecipes, availableRecipes)
    LaunchedEffect(handsFreeRecipe?.id) {
        handsFreeRecipe?.let { cookingQueue = CookingQueueReducer.startOrFocus(cookingQueue, it.id, it.title, it.steps.size) }
    }

    // Một chỗ duy nhất khi nấu xong (cả ba luồng): trừ nguyên liệu đang có, ghi một dòng vào "Đã nấu", hiện màn chúc mừng.
    fun completeCook(recipe: Recipe, consumedIds: List<String>) {
        val before = state
        val ids = consumedIds.distinct().filter { before.pantry[it]?.have == true }
        ids.forEach { onAction(PantryGridAction.ConsumeIngredient(it)) }
        // Ghi đúng bữa người dùng đang chọn ở Trang chủ; chưa chọn thì ViewModel tính theo giờ lúc ghi.
        // Chưa chọn bữa thì tính theo giờ lúc bấm nấu xong (không dùng giá trị cũ của state).
        val namesById = before.ingredients.associate { it.id to it.nameVi }
        cookDone = CookDone(
            recipeTitle = recipe.title,
            summary = cookDoneSummary(cookDoneNames(ids, namesById)),
            undo = com.loitu.yourrefri.feature.recipe.ui.cookUndoActions(before, ids),
            recipeId = recipe.id,
        )
        // Ghi lịch sử sau khi đặt cookDone để nhận id dòng vừa ghi; Hoàn tác (Q10) sẽ xóa dòng này.
        onRecordCook(recipe.id, ids, chosenMeal ?: defaultMealFor(currentHour?.invoke() ?: state.hourOfDay)) { id ->
            cookDone = cookDone?.copy(logId = id)
        }
        // Nấu xong từ màn chi tiết cũng phải gỡ món khỏi hàng đợi, không để nút "Đang nấu" còn sót.
        cookingQueue = CookingQueueReducer.finishOrRemove(cookingQueue, recipe.id)
        handsFreeRecipeId = null
        openedRecipeId = null
        showHistory = false
    }

    // Nấu rảnh tay xong: trừ nguyên liệu như nút "Nấu xong" ở màn công thức, rồi hiện màn chúc mừng (có Hoàn tác).
    fun finishHandsFree(recipe: Recipe) {
        val plan = buildDirectCookPlan(recipe, state, callbackAvailable = true) ?: return
        completeCook(recipe, plan.ingredientIds)
    }
    if (showReminderPopup) {
        val popupData = remember(state, state.today) { buildReminderPopupData(state, state.today.dayOfYear) }
        ReminderPopupBoxDialog(
            data = popupData,
            onOpenRecipe = { id -> showReminderPopup = false; openedRecipeId = id },
            onDismiss = { showReminderPopup = false },
        )
    }

    // Đang nấu rảnh tay thì ẩn thanh tab để màn hình tập trung vào bước nấu.
    val showBottomBar = shouldShowMainBottomBar(
        hasHandsFree = handsFreeRecipe != null,
        hasCookDone = cookDone != null,
        showHistory = showHistory,
        hasFullScreen = navState.fullScreenRoute != null,
        hasOpenedRecipe = openedRecipeId != null && navState.tab == NavTab.RECIPES,
    )
    val mainScreen = when {
        cookDone != null -> MainScreen(navState.tab, done = cookDone)
        handsFreeRecipe != null -> MainScreen(navState.tab, cooking = handsFreeRecipe)
        showHistory && navState.tab == NavTab.HOME -> MainScreen(NavTab.HOME, history = true)
        navState.tab == NavTab.RECIPES -> MainScreen(
            NavTab.RECIPES,
            detail = findRecipeById(openedRecipeId, visibleRecipes, availableRecipes),
            recipeMode = requestedRecipeMode,
        )
        else -> MainScreen(navState.tab)
    }
    // Thanh tab nổi phủ lên nội dung; chừa đệm đáy để chữ cuối danh sách và các nút nổi nằm phía trên thanh.
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingBarInset = floatingContentBottomInset(showBottomBar, navBarBottom)
    CompositionLocalProvider(LocalFloatingBarInset provides floatingBarInset) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 8.dp + floatingBarInset)) { data ->
                val colors = AppTheme.colors
                Snackbar(
                    containerColor = colors.snackbar,
                    contentColor = colors.onSnackbar,
                    action = data.visuals.actionLabel?.let { label ->
                        {
                            TextButton(
                                onClick = { data.performAction() },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(label, color = colors.snackbarAction, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                ) {
                    Text(data.visuals.message, color = colors.onSnackbar)
                }
            }
        },
    ) { innerPadding ->
        val animatorsEnabled = areSystemAnimatorsEnabled()
        Box(Modifier.fillMaxSize().statusBarsPadding().padding(innerPadding)) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = mainScreen,
                contentKey = { if (it.overlayDepth == 0) it.tab else it.overlayDepth to it.history },
                modifier = Modifier.fillMaxSize().clipToBounds(),
                transitionSpec = {
                    if (initialState.depth == 0 && targetState.depth == 0) {
                        val duration = tabContentDurationMs(animatorsEnabled)
                        (fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))).using(null)
                    } else {
                        standardScreenContentTransform(
                            isForward = targetState.depth >= initialState.depth,
                            animatorsEnabled = animatorsEnabled,
                        ).using(null)
                    }
                },
                label = "mainScreenTransition",
            ) { screen ->
            val doneNow = screen.done
            val handsFreeRecipe = screen.cooking
            if (doneNow != null) {
                CookDoneScreen(
                    done = doneNow,
                    onHome = { goHomeAfterCook() },
                    onUndo = { actions ->
                        // Q10: trả lại tủ đúng trạng thái trước khi nấu và xóa dòng "Đã nấu" vừa ghi.
                        actions.forEach { onAction(it) }
                        doneNow.logId?.let { onDeleteCook(it) }
                        cookDone = null
                    },
                )
            } else if (handsFreeRecipe != null) {
                val activeQueueEntry = cookingQueue.entries.firstOrNull { it.recipeId == handsFreeRecipe.id }
                HandsFreeCookScreen(
                    recipe = handsFreeRecipe,
                    onClose = {
                        // Đóng món không hẹn giờ thì bỏ khỏi hàng đợi; món đang hẹn giờ giữ lại để báo "Xong!" ở nền.
                        if (activeQueueEntry?.timerEndEpochMs == null) {
                            cookingQueue = CookingQueueReducer.finishOrRemove(cookingQueue, handsFreeRecipe.id)
                        }
                        handsFreeRecipeId = null
                    },
                    onFinished = {
                        cookingQueue = CookingQueueReducer.finishOrRemove(cookingQueue, handsFreeRecipe.id)
                        finishHandsFree(handsFreeRecipe)
                    },
                    freezerNames = freezerIngredientNames(handsFreeRecipe, state),
                    targetServings = activeQueueEntry?.targetServings ?: handsFreeTargetServings ?: handsFreeRecipe.servings,
                    initialStepIndex = activeQueueEntry?.stepIndex ?: 0,
                    onStepChanged = { idx -> cookingQueue = CookingQueueReducer.updateStep(cookingQueue, handsFreeRecipe.id, idx) },
                    queueEntries = cookingQueue.entries,
                    nowEpochMs = cookingNowMs,
                    onSelectQueueDish = { id -> cookingQueue = cookingQueue.copy(activeRecipeId = id); handsFreeRecipeId = id },
                    onAddAnotherDish = { handsFreeRecipeId = null; openedRecipeId = null; navigateTo(AppRoute.Recipes) },
                    onTimerEndEpochChanged = { endMs ->
                        cookingQueue = CookingQueueReducer.setTimerEnd(cookingQueue, handsFreeRecipe.id, endMs)
                    },
                )
            } else if (screen.history) {
                com.loitu.yourrefri.feature.cooklog.ui.CookHistoryScreen(
                    state = cookHistoryState,
                    recipes = availableRecipes,
                    onDelete = onDeleteCook,
                    onOpenRecipe = { recipeId ->
                        // Mở lại công thức ở tab Món ăn; dùng danh sách chưa lọc nên món cũ ngoài chế độ ăn vẫn mở được.
                        requestedRecipeId = recipeRequestForHomeCard(recipeId)
                        requestedRecipeMode = RecipeScreenMode.DAILY
                        openedRecipeId = recipeId
                        showHistory = false
                        selectTab(NavTab.RECIPES)
                    },
                    onBack = { showHistory = false },
                )
            } else {
                val tab = screen.tab
                    when (tab) {
                        NavTab.HOME -> tabStateHolder.SaveableStateProvider(tabStateKey(tab)) {
                            HomeScreen(
                                homeViewModel = resolvedHomeViewModel,
                                state = state,
                                recipes = availableRecipes,
                                dietRestriction = if (dietTooStrict) DietRestriction.NONE else dietRestriction,
                                onNavigateToPantry = { selectTab(NavTab.PANTRY) },
                                onClearOverdue = ::clearOverdue,
                                onOpenShopping = {
                                    requestedRecipeMode = RecipeScreenMode.SHOPPING
                                    selectTab(NavTab.RECIPES)
                                },
                                onNavigateToRecipes = {
                                    requestedRecipeId = recipeRequestForAllRecipes()
                                    requestedRecipeMode = RecipeScreenMode.DAILY
                                    selectTab(NavTab.RECIPES)
                                },
                                onNavigateToRecipe = { recipeId ->
                                    requestedRecipeId = recipeRequestForHomeCard(recipeId)
                                    requestedRecipeMode = RecipeScreenMode.DAILY
                                    openedRecipeId = recipeId
                                    selectTab(NavTab.RECIPES)
                                },
                                onNavigateToWeeklyRecipes = {
                                    requestedRecipeId = null
                                    requestedRecipeMode = RecipeScreenMode.WEEKLY
                                    selectTab(NavTab.RECIPES)
                                },
                                onNavigateToHistory = { showHistory = true },
                                onOpenDining = { navigateTo(AppRoute.Dining) },
                                meal = currentMeal,
                                onMealChange = { chosenMeal = it },
                                tasteProfile = tasteProfile,
                            )
                        }
                        NavTab.PANTRY -> tabStateHolder.SaveableStateProvider(tabStateKey(tab)) {
                            PantryGridScreen(
                                state = state,
                                onAction = onAction,
                                snackbarHostState = snackbarHostState,
                                onCookFromSoon = {
                                    requestedRecipeId = recipeRequestForAllRecipes()
                                    requestedRecipeMode = RecipeScreenMode.DAILY
                                    selectTab(NavTab.RECIPES)
                                },
                                onOpenFullAddFood = { navigateTo(AppRoute.PantryAdd) },
                            )
                        }
                        NavTab.RECIPES -> {
                            val opened = screen.detail
                            if (opened != null) {
                                RecipeDetailScreen(
                                    recipe = opened,
                                    state = state,
                                    isFavorite = opened.id in favoriteIds,
                                    onToggleFavorite = { onToggleFavorite(opened.id) },
                                    onStartHandsFreeWithServings = { servings ->
                                        handsFreeTargetServings = servings
                                        cookingQueue = CookingQueueReducer.startOrFocus(
                                            cookingQueue,
                                            opened.id,
                                            opened.title,
                                            opened.steps.size,
                                            targetServings = servings,
                                        )
                                        handsFreeRecipeId = opened.id
                                    },
                                    onBack = { openedRecipeId = null },
                                    onCook = { ids -> completeCook(opened, ids) },
                                    snackbarHostState = snackbarHostState,
                                    showDoneSnackbar = false,
                                )
                            } else {
                                tabStateHolder.SaveableStateProvider(tabStateKey(tab)) {
                                    RecipeScreen(
                                        state = state,
                                        recipes = recipes,
                                        unlockedIds = unlockedIds,
                                        totalCookCount = cookHistoryState.weeks.sumOf { it.entries.size },
                                        mysteryRewardsReady = mysteryRewardsReady,
                                        mysteryUnlockFailedId = mysteryUnlockFailedId,
                                        onUnlockMysteryRecipe = onUnlockMysteryRecipe,
                                        weekStart = weeklyMealPlanState.weekStart,
                                        favoriteIds = favoriteIds,
                                        onToggleFavorite = onToggleFavorite,
                                        onOpenHandsFree = { handsFreeRecipeId = it },
                                        dietRestriction = dietRestriction,
                                        initialRecipeId = requestedRecipeId,
                                        initialMode = screen.recipeMode,
                                        onWeeklyAction = onWeeklyMealPlanAction,
                                        weeklyGoal = weeklyMealPlanState.goal,
                                        weeklyPreferences = weeklyMealPlanState.preferences,
                                        weeklySwappedOffsets = weeklyMealPlanState.swappedOffsets,
                                        weeklyUncheckedIds = weeklyMealPlanState.uncheckedIds,
                                        weeklyIncludeLunchMealPrep = weeklyMealPlanState.includeLunchMealPrep,
                                        weeklyServings = weeklyMealPlanState.servings,
                                        onWeeklyIncludeLunchMealPrepChange = { enabled ->
                                            onWeeklyMealPlanAction(WeeklyMealPlanAction.SetLunchMealPrep(enabled))
                                        },
                                        onModeChange = { requestedRecipeMode = it },
                                        onBackHome = { selectTab(NavTab.HOME) },
                                        onOpenRecipe = { openedRecipeId = it },
                                        onCookRecipe = { cooked, ingredientIds -> completeCook(cooked, ingredientIds) },
                                        tasteProfile = tasteProfile,
                                        onStockIngredients = ::stockIngredients,
                                    )
                                }
                            }
                        }
                        NavTab.SETTINGS -> tabStateHolder.SaveableStateProvider(tabStateKey(tab)) {
                            SettingsScreen(
                                backupStatus = settings.uiState.backupStatus,
                                restoreConfirmationPending = settings.uiState.restoreConfirmationPending,
                                onExportBackup = settings.onExportBackup,
                                onImportBackup = settings.onImportBackup,
                                onConfirmRestore = settings.onConfirmRestore,
                                onCancelRestore = settings.onCancelRestore,
                                reminderEnabled = settings.uiState.reminderEnabled,
                                onReminderChanged = settings.onReminderChanged,
                                onTestReminder = {
                                    settings.onTestReminder()
                                    showReminderPopup = true
                                },
                                themeMode = settings.uiState.themeMode,
                                onThemeModeChange = settings.onThemeModeChange,
                                weeklyGoal = weeklyMealPlanState.goal,
                                onWeeklyGoalChange = { onWeeklyMealPlanAction(WeeklyMealPlanAction.SetGoal(it)) },
                                weeklyPreferences = weeklyMealPlanState.preferences,
                                onWeeklyPreferencesChange = { wanted ->
                                    // Màn cài đặt trả về cả tập khẩu vị; ViewModel chỉ có "đổi một khẩu vị", nên đổi từng cái khác nhau.
                                    val current = weeklyMealPlanState.preferences
                                    (wanted - current).forEach { onWeeklyMealPlanAction(WeeklyMealPlanAction.TogglePreference(it)) }
                                    (current - wanted).forEach { onWeeklyMealPlanAction(WeeklyMealPlanAction.TogglePreference(it)) }
                                },
                                dietRestriction = settings.uiState.dietRestriction,
                                onDietRestrictionChange = settings.onDietRestrictionChange,
                                appVersionName = settings.appVersionName,
                                weekdayTime = settings.uiState.weekdayTime,
                                onWeekdayTimeChange = settings.onWeekdayTimeChange,
                                sundayTime = settings.uiState.sundayTime,
                                onSundayTimeChange = settings.onSundayTimeChange,
                                weekendDay = settings.uiState.weekendDay,
                                onWeekendDayChange = settings.onWeekendDayChange,
                                weekdayEnabled = settings.uiState.weekdayEnabled,
                                onWeekdayEnabledChange = settings.onWeekdayEnabledChange,
                                tasteProfile = settings.uiState.tasteProfile,
                                onTasteProfileChange = settings.onTasteProfileChange,
                                mealReminderConfig = mealReminderConfig,
                                onMealReminderConfigChange = {
                                    mealReminderConfig = it
                                    mealPrefs.edit().putString("config", serializeMealReminderConfig(it)).apply()
                                    ReminderScheduler.scheduleMealReminders(appContext, it)
                                    settings.onWeekdayEnabledChange(it.lunchEnabled || it.dinnerEnabled)
                                },
                            )
                        }
                    }
                }
            }
            if (showBottomBar) {
                // Lớp mờ dần sau thanh tab nổi (không chạm được): chữ cuộn tới đáy tan dần thay vì bị thanh cắt ngang.
                val scrimColors = AppTheme.colors
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(floatingBarInset + 24.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    androidx.compose.ui.graphics.Color.Transparent,
                                    scrimColors.background.copy(alpha = 0.92f),
                                    scrimColors.background,
                                ),
                            ),
                        ),
                )
            }
            val queueOverlayAllowed = navState.fullScreenRoute == null && handsFreeRecipe == null && cookDone == null && !showHistory
            val queueBoxOpen = navState.shoppingQueueExpanded && queueOverlayAllowed && queueBuyItems.isNotEmpty()
            val showHomeFabs = shouldShowGlobalFloatingActions(navState.tab, cookDone != null, handsFreeRecipe != null, showHistory) &&
                navState.fullScreenRoute == null && !queueBoxOpen
            AnimatedVisibility(
                visible = showHomeFabs,
                enter = fadeIn(tween(if (animatorsEnabled) 180 else 0)),
                exit = fadeOut(tween(if (animatorsEnabled) 140 else 0)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp + floatingBarInset),
            ) {
                GlobalFloatingActionButtons(
                    onOpenWeeklyPlan = { navigateTo(AppRoute.WeeklyPlan) },
                    onOpenRandomWheel = {
                        val cookable = cookableRecipes(availableRecipes, state)
                        if (cookable.isEmpty()) showGlobalNoCookable = true
                        else {
                            globalRandomPick = pickRandomRecipe(cookable, state, globalRandomPick?.recipe?.id, kotlin.random.Random.Default)
                            showGlobalRandomWheel = globalRandomPick != null
                        }
                    },
                    modifier = Modifier,
                )
            }
            // Nút tròn nhỏ "Cần mua" ở góc trên-phải, không đè hai nút nổi góc dưới.
            AnimatedVisibility(
                visible = shouldShowShoppingQueuePill(navState.shoppingQueuePinned, queueRemainingCount, queueOverlayAllowed) && !queueBoxOpen,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 6.dp, end = 12.dp),
            ) {
                ShoppingQueueFloatingCircleButton(queueRemainingCount, onClick = { navigateTo(AppRoute.ShoppingQueue) })
            }
            val queueBoxVisible = queueBoxOpen && !showPurchaseSummary
            AnimatedVisibility(
                visible = queueBoxVisible,
                modifier = Modifier.fillMaxSize(),
                enter = if (animatorsEnabled) {
                    fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                    )
                } else {
                    EnterTransition.None
                },
                exit = if (animatorsEnabled) {
                    fadeOut(tween(140)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140))
                } else {
                    ExitTransition.None
                },
            ) {
                ShoppingQueueFloatingBox(
                    items = queueBuyItems,
                    boughtIds = boughtIds,
                    onToggleBought = { id -> boughtIds = toggleBoughtId(boughtIds, id) },
                    onDoneShopping = { showPurchaseSummary = true },
                    onToggleSelectAll = {
                        boughtIds = toggleAllBoughtIds(queueBuyItems.map { it.ingredient.id }, boughtIds)
                    },
                    onDismissQueue = {
                        val previousBought = boughtIds
                        boughtIds = emptySet()
                        showPurchaseSummary = false
                        navState = AppNavReducer.afterStock(navState, anythingLeft = false)
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val undoJob = launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = DISMISS_QUEUE_UNDO_MESSAGE,
                                    actionLabel = "Hoàn tác",
                                    duration = SnackbarDuration.Indefinite,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    boughtIds = previousBought
                                    navState = navState.copy(shoppingQueuePinned = true)
                                }
                            }
                            delay(5_000)
                            undoJob.cancel()
                        }
                    },
                    onOpenFullShopping = { navigateTo(AppRoute.Shopping) },
                    onCollapse = { navState = AppNavReducer.collapseQueue(navState) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Nút nổi "Đang nấu (n)" giữa đầu màn: bấm để mở lại màn nấu; viền cam khi có món đã hết giờ.
            val cookingPillVisible = queueOverlayAllowed && cookingQueue.entries.isNotEmpty()
            val anyDone = CookingQueueReducer.hasAnyDoneTimer(cookingQueue, cookingNowMs)
            val pillPulse = rememberBreathingScale(
                active = anyDone && animatorsEnabled,
                maxScale = QUEUE_PILL_PULSE_MAX_SCALE,
                durationMs = 900,
            )
            AnimatedVisibility(
                visible = cookingPillVisible,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                enter = if (animatorsEnabled) {
                    fadeIn(tween(200)) + slideInVertically(tween(200)) { -it }
                } else {
                    EnterTransition.None
                },
                exit = if (animatorsEnabled) {
                    fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it }
                } else {
                    ExitTransition.None
                },
            ) {
                Surface(
                    onClick = { handsFreeRecipeId = cookingQueue.activeRecipeId ?: cookingQueue.entries.last().recipeId },
                    modifier = Modifier.graphicsLayer {
                        scaleX = pillPulse.value
                        scaleY = pillPulse.value
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = AppTheme.colors.surface,
                    border = BorderStroke(1.dp, if (anyDone) AppTheme.colors.cta else AppTheme.colors.line),
                    shadowElevation = 2.dp,
                ) {
                    Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Đang nấu (${cookingQueue.entries.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = AppTheme.colors.text,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            var diningPermissionRequested by rememberSaveable { mutableStateOf(false) }
            if (navState.diningDialogOpen) {
                val context = LocalContext.current
                val diningPrefs = remember { context.getSharedPreferences("dining_filter", android.content.Context.MODE_PRIVATE) }
                val diningWorker = remember { DiningWorkerClient(httpClient = createAuthenticatedHttpJsonClient()) }
                var pendingPermission by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
                var diningLocationHint by remember { mutableStateOf<String?>(null) }
                val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    pendingPermission?.complete(granted)
                }
                NearbyDiningFilterDialog(
                    initialSelected = initialDiningTags(
                        saved = parseDiningTags(diningPrefs.getString("tags", null)),
                        isVegetarianDiet = dietRestriction == DietRestriction.VEGETARIAN,
                    ),
                    initialArea = diningPrefs.getString("dining_area", null).orEmpty(),
                    onAreaChange = { diningPrefs.edit().putString("dining_area", normalizeDiningArea(it)).apply() },
                    onSelectedChange = { diningPrefs.edit().putString("tags", serializeDiningTags(it)).apply() },
                    onFetchRecommendationsWithCraving = { tags, craving ->
                        val permission = Manifest.permission.ACCESS_COARSE_LOCATION
                        var granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
                        if (!granted && !diningPermissionRequested) {
                            diningPermissionRequested = true
                            val result = CompletableDeferred<Boolean>()
                            pendingPermission = result
                            try {
                                requestPermission.launch(permission)
                                granted = result.await()
                            } finally {
                                pendingPermission = null
                            }
                        }
                        val weatherCity = homeViewModel?.state?.value?.weatherCity ?: WeatherCity.HANOI
                        val deviceCoords = fetchFreshCoarseLocation(context)
                        val resolved = resolveDiningLocation(deviceCoords, weatherCity.latitude, weatherCity.longitude)
                        diningLocationHint = fallbackCityHint(resolved.usedFallbackCity, weatherCity.labelVi)
                        val filters = buildDiningWorkerFilters(tags, craving)
                        diningWorker.fetchNearby(resolved.lat, resolved.lng, filters)
                    },
                    locationHint = diningLocationHint,
                    onOpenPlacePin = { place -> openPlacePinOnMaps(context, place) },
                    onSearch = { query ->
                        openNearbyDiningMaps(context, query)
                        navState = AppNavReducer.closeDining(navState)
                    },
                    onDismiss = { navState = AppNavReducer.closeDining(navState) },
                )
            }
            LaunchedEffect(queueBoxOpen) { if (!queueBoxOpen) showPurchaseSummary = false }
            if (showPurchaseSummary && queueBoxOpen) {
                val boughtItems = shoppingQueueBoughtItems(queueBuyItems, boughtIds)
                if (boughtItems.isNotEmpty()) ShoppingPurchaseSummaryDialog(
                    boughtItems = boughtItems,
                    remainingCount = shoppingQueueRemainingAfterStock(queueBuyItems, boughtIds),
                    onDismiss = { showPurchaseSummary = false },
                    onConfirm = {
                        val remaining = shoppingQueueRemainingAfterStock(queueBuyItems, boughtIds)
                        val stockedCount = boughtItems.size
                        stockIngredients(shoppingQueueStockIds(boughtItems, boughtIds))
                        boughtIds = boughtIds - boughtItems.map { it.ingredient.id }.toSet()
                        showPurchaseSummary = false
                        navState = AppNavReducer.afterStock(navState, anythingLeft = remaining > 0)
                        flyToFridgeBurst = stockedCount
                        scope.launch { snackbarHostState.showSnackbar(stockedToFridgeSnackbarMessage(stockedCount)) }
                    },
                )
            }
            AnimatedContent(
                targetState = Triple(navState.fullScreenRoute, globalWeeklyPlan, globalShopping),
                contentKey = { it.first },
                modifier = Modifier.fillMaxSize().clipToBounds(),
                transitionSpec = {
                    standardScreenContentTransform(
                        isForward = targetState.first != null,
                        animatorsEnabled = animatorsEnabled,
                    ).using(null)
                },
                label = "fullScreenOverlayTransition",
            ) { (route, plan, shopping) ->
            if (route == AppRoute.WeeklyPlan && plan != null) Column(
                Modifier.fillMaxSize().background(AppTheme.colors.background)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { navState = AppNavReducer.closeFullScreen(navState) }) {
                        Icon(AppIcons.Back, contentDescription = "Quay lại", tint = AppTheme.colors.text)
                    }
                    Text("Thực đơn cả tuần", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AppTheme.colors.text)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
                WeeklyMealPlanSection(
                    plan = plan,
                    goal = weeklyMealPlanState.goal,
                    preferences = weeklyMealPlanState.preferences,
                    onGoal = { onWeeklyMealPlanAction(WeeklyMealPlanAction.SetGoal(it)) },
                    onPreference = { onWeeklyMealPlanAction(WeeklyMealPlanAction.TogglePreference(it)) },
                    onSwap = { onWeeklyMealPlanAction(WeeklyMealPlanAction.SwapDay(it)) },
                    onRequestCook = { cooked -> navigateTo(AppRoute.RecipeDetail(cooked.id)) },
                    updatedRecipeResult = null,
                    weekStart = weeklyMealPlanState.weekStart,
                    onNavigate = { target -> if (target == RecipeScreenMode.SHOPPING) navigateTo(AppRoute.Shopping) },
                    includeLunchMealPrep = weeklyMealPlanState.includeLunchMealPrep,
                    onIncludeLunchMealPrepChange = { onWeeklyMealPlanAction(WeeklyMealPlanAction.SetLunchMealPrep(it)) },
                    servings = weeklyMealPlanState.servings,
                    onServingsChange = { onWeeklyMealPlanAction(WeeklyMealPlanAction.SetServings(it)) },
                    ingredientNames = ingredientNames,
                )
                }
            }
            if (route == AppRoute.Shopping && shopping != null) Column(
                Modifier.fillMaxSize().background(AppTheme.colors.background)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { navState = AppNavReducer.closeFullScreen(navState) }) {
                        Icon(AppIcons.Back, contentDescription = "Quay lại", tint = AppTheme.colors.text)
                    }
                    Text("Danh sách đi chợ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AppTheme.colors.text)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
                WeeklyShoppingSection(
                    shopping = shopping,
                    uncheckedIds = weeklyMealPlanState.uncheckedIds,
                    onToggleChecked = { id, checked -> onWeeklyMealPlanAction(WeeklyMealPlanAction.ToggleIngredient(id, checked)) },
                    servings = weeklyMealPlanState.servings,
                    onServingsChange = { onWeeklyMealPlanAction(WeeklyMealPlanAction.SetServings(it)) },
                    // Chốt đi chợ: Shopping đã tự ghim nút nổi; về Trang chủ qua deep link yourrefri://home.
                    onConfirmShoppingPlan = { navigateTo(AppRoute.Home) },
                )
                }
            }
            if (route == AppRoute.PantryAdd) com.loitu.yourrefri.feature.pantry.ui.PantryAddFullScreen(
                state = state,
                onAction = onAction,
                onClose = { navState = AppNavReducer.closeFullScreen(navState) },
            )
            }
            val globalPick = globalRandomPick
            if (showGlobalRandomWheel && globalPick != null && availableRecipes.any { it.id == globalPick.recipe.id }) RandomWheelDialog(
                pool = cookableRecipes(availableRecipes, state), pick = globalPick,
                onSpinAgain = {
                    val next = spinAgainCookablePick(availableRecipes, state, globalPick.recipe.id)
                    if (next == null) {
                        showGlobalRandomWheel = false
                        showGlobalNoCookable = true
                    } else {
                        globalRandomPick = next
                    }
                },
                onOpenRecipe = { recipe -> showGlobalRandomWheel = false; showHistory = false; cookDone = null; handsFreeRecipeId = null; navigateTo(AppRoute.RecipeDetail(recipe.id)) },
                onDismiss = { showGlobalRandomWheel = false },
            )
        }
        if (showBottomBar) {
            val colors = AppTheme.colors
            val barColors = remember(colors) { translucentTabBarColors(colors) }
            navState.tab.let { currentTab ->
                CompositionLocalProvider(LocalAppColors provides barColors) {
                    CircleTabBar(
                        currentTab,
                        onSelectTab = { tab ->
                            if (tab != currentTab) requestedRecipeId = null
                            if (tab == NavTab.RECIPES) requestedRecipeMode = RecipeScreenMode.DAILY
                            cookDone = null
                            showHistory = false
                            openedRecipeId = null
                            selectTab(tab)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        // Nằm sau thanh tab (z-order cao nhất) để hạt bay đáp thẳng vào tab Tủ lạnh.
        if (flyToFridgeBurst > 0) FlyToFridgeOverlay(
            burstCount = flyToFridgeBurst,
            animatorsEnabled = animatorsEnabled,
            onFinished = { flyToFridgeBurst = 0 },
            modifier = Modifier.fillMaxSize(),
        )
        }
    }
    }
    if (showGlobalNoCookable) AlertDialog(
        onDismissRequest = { showGlobalNoCookable = false }, containerColor = AppTheme.colors.surface,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Nấu ngẫu nhiên", Modifier.weight(1f), color = AppTheme.colors.text)
                IconButton(onClick = { showGlobalNoCookable = false }) { Icon(AppIcons.Close, contentDescription = "Đóng", tint = AppTheme.colors.text) }
            }
        }, text = { Text(RandomRecipeCopy.noCookable, color = AppTheme.colors.muted) }, confirmButton = {},
    )
}

// Scope the alpha to the Canvas fill drawn by CircleTabBar.
private fun translucentTabBarColors(colors: AppColors): AppColors = AppColors(
    isDark = colors.isDark,
    background = colors.background,
    surface = colors.surface,
    surfaceSoft = colors.surfaceSoft,
    primarySoft = colors.primarySoft,
    primary = colors.primary,
    onPrimary = colors.onPrimary,
    brand = colors.brand,
    text = colors.text,
    muted = colors.muted,
    accentText = colors.accentText,
    line = colors.line,
    warn = colors.warn,
    warnSoft = colors.warnSoft,
    warnText = colors.warnText,
    beigeSoft = colors.beigeSoft,
    beigeText = colors.beigeText,
    snackbar = colors.snackbar,
    onSnackbar = colors.onSnackbar,
    snackbarAction = colors.snackbarAction,
    cta = colors.cta,
    onCta = colors.onCta,
    ctaSoft = colors.ctaSoft,
    ctaText = colors.ctaText,
    primaryEdge = colors.primaryEdge,
    ctaEdge = colors.ctaEdge,
    badgeRed = colors.badgeRed,
    navContainer = colors.navContainer.copy(alpha = bottomBarTranslucentAlpha(colors.isDark)),
    navUnselected = colors.navUnselected,
    notifyHeroStart = colors.notifyHeroStart,
    notifyHeroEnd = colors.notifyHeroEnd,
    notifyHeroOn = colors.notifyHeroOn,
    notifyHeroBadgeBg = colors.notifyHeroBadgeBg,
)

internal fun shouldShowMainBottomBar(
    hasHandsFree: Boolean,
    hasCookDone: Boolean,
    showHistory: Boolean,
    hasFullScreen: Boolean,
    hasOpenedRecipe: Boolean,
): Boolean = !hasHandsFree && !hasCookDone && !showHistory && !hasFullScreen && !hasOpenedRecipe
