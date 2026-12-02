package com.loitu.yourrefri.navigation

import androidx.compose.runtime.saveable.listSaver
import com.loitu.yourrefri.ui.NavTab

/** Trạng thái điều hướng cấp cao nhất: tab, màn toàn màn hình và hộp nổi "Cần mua". */
data class AppNavState(
    val tab: NavTab = NavTab.HOME,
    val fullScreenRoute: AppRoute? = null,
    val shoppingQueuePinned: Boolean = false,
    val shoppingQueueExpanded: Boolean = false,
    val diningDialogOpen: Boolean = false,
)

/** Lưu tab và ghim/mở hộp qua xoay màn hình; màn toàn màn hình không lưu (như trước đây). */
val AppNavStateSaver = listSaver<AppNavState, Any>(
    save = { listOf(it.tab.name, it.shoppingQueuePinned, it.shoppingQueueExpanded, it.diningDialogOpen) },
    restore = {
        AppNavState(
            NavTab.valueOf(it[0] as String), null, it[1] as Boolean, it[2] as Boolean,
            diningDialogOpen = it.getOrNull(3) as? Boolean ?: false,
        )
    },
)

/** Mọi thay đổi điều hướng đi qua đây; MainScaffold chỉ đọc state, không gán trực tiếp. */
object AppNavReducer {

    fun reduce(state: AppNavState, route: AppRoute): AppNavState = when (route) {
        AppRoute.Home -> selectTab(state, NavTab.HOME)
        AppRoute.Pantry -> selectTab(state, NavTab.PANTRY)
        AppRoute.PantryAdd -> state.copy(
            tab = NavTab.PANTRY,
            fullScreenRoute = AppRoute.PantryAdd,
            shoppingQueueExpanded = false,
            diningDialogOpen = false,
        )
        AppRoute.Recipes -> selectTab(state, NavTab.RECIPES)
        AppRoute.Settings -> selectTab(state, NavTab.SETTINGS)
        AppRoute.WeeklyPlan -> state.copy(fullScreenRoute = AppRoute.WeeklyPlan, shoppingQueueExpanded = false)
        AppRoute.Shopping -> state.copy(
            fullScreenRoute = AppRoute.Shopping,
            shoppingQueuePinned = true,
            shoppingQueueExpanded = false,
        )
        AppRoute.ShoppingQueue -> state.copy(
            fullScreenRoute = null,
            shoppingQueuePinned = true,
            shoppingQueueExpanded = true,
            diningDialogOpen = false,
        )
        AppRoute.Dining -> state.copy(
            fullScreenRoute = null,
            shoppingQueueExpanded = false,
            diningDialogOpen = true,
        )
        AppRoute.CookHistory, is AppRoute.HandsFreeCook -> state.copy(fullScreenRoute = null, shoppingQueueExpanded = false)
        is AppRoute.RecipeDetail -> selectTab(state, NavTab.RECIPES)
    }

    fun selectTab(state: AppNavState, tab: NavTab): AppNavState =
        state.copy(tab = tab, fullScreenRoute = null, shoppingQueueExpanded = false, diningDialogOpen = false)

    fun closeFullScreen(state: AppNavState): AppNavState = state.copy(fullScreenRoute = null)

    fun expandQueue(state: AppNavState): AppNavState =
        if (state.shoppingQueuePinned) state.copy(shoppingQueueExpanded = true) else state

    fun collapseQueue(state: AppNavState): AppNavState = state.copy(shoppingQueueExpanded = false)

    /** Đã cất xong: thu hộp lại; bỏ ghim khi không còn món nào cần mua. */
    fun afterStock(state: AppNavState, anythingLeft: Boolean): AppNavState =
        state.copy(shoppingQueueExpanded = false, shoppingQueuePinned = anythingLeft && state.shoppingQueuePinned)

    fun closeDining(state: AppNavState): AppNavState = state.copy(diningDialogOpen = false)

    fun hasBackTarget(state: AppNavState): Boolean =
        state.diningDialogOpen || state.shoppingQueueExpanded || state.fullScreenRoute != null

    /** Quay lại: đóng hộp ăn ngoài, thu hộp nổi trước, rồi mới đóng màn toàn màn hình; giữ nguyên tab. */
    fun popBack(state: AppNavState): AppNavState = when {
        state.diningDialogOpen -> state.copy(diningDialogOpen = false)
        state.shoppingQueueExpanded -> state.copy(shoppingQueueExpanded = false)
        state.fullScreenRoute != null -> state.copy(fullScreenRoute = null)
        else -> state
    }
}
