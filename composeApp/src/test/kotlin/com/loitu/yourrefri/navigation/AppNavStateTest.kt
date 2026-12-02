package com.loitu.yourrefri.navigation

import com.loitu.yourrefri.ui.NavTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppNavStateTest {
    private fun state(tab: NavTab = NavTab.HOME, expanded: Boolean = false, pinned: Boolean = expanded) =
        AppNavState(tab = tab, shoppingQueuePinned = pinned, shoppingQueueExpanded = expanded)

    @Test fun shoppingRouteOpensFullScreenAndPinsQueue() {
        val next = AppNavReducer.reduce(state(NavTab.HOME), AppRoute.Shopping)
        assertEquals(AppRoute.Shopping, next.fullScreenRoute)
        assertTrue(next.shoppingQueuePinned)
        assertFalse(next.shoppingQueueExpanded)
    }

    @Test fun pantryAddOpensFullScreenAndClosesOverlays() {
        val from = state(NavTab.HOME, expanded = true).copy(diningDialogOpen = true)
        val next = AppNavReducer.reduce(from, AppRoute.PantryAdd)
        assertEquals(AppRoute.PantryAdd, next.fullScreenRoute)
        assertFalse(next.shoppingQueueExpanded)
        assertFalse(next.diningDialogOpen)
        assertEquals(NavTab.PANTRY, next.tab)
        assertNull(AppNavReducer.popBack(next).fullScreenRoute)
    }

    @Test fun queueRouteKeepsTabAndExpandsBox() {
        val next = AppNavReducer.reduce(state(NavTab.PANTRY), AppRoute.ShoppingQueue)
        assertEquals(NavTab.PANTRY, next.tab)
        assertNull(next.fullScreenRoute)
        assertTrue(next.shoppingQueueExpanded)
        assertTrue(next.shoppingQueuePinned)
    }

    @Test fun tabRoutesSelectTabAndClearFullScreen() {
        val from = state(NavTab.HOME).copy(fullScreenRoute = AppRoute.WeeklyPlan)
        val next = AppNavReducer.reduce(from, AppRoute.Recipes)
        assertEquals(NavTab.RECIPES, next.tab)
        assertNull(next.fullScreenRoute)
    }

    @Test fun recipeDetailSelectsRecipesTab() {
        assertEquals(NavTab.RECIPES, AppNavReducer.reduce(state(), AppRoute.RecipeDetail("x")).tab)
    }

    @Test fun popBackCollapsesBoxFirstAndKeepsTab() {
        val from = state(NavTab.RECIPES, expanded = true).copy(fullScreenRoute = AppRoute.WeeklyPlan)
        val next = AppNavReducer.popBack(from)
        assertFalse(next.shoppingQueueExpanded)
        assertEquals(NavTab.RECIPES, next.tab)
        assertEquals(AppRoute.WeeklyPlan, next.fullScreenRoute)
        assertNull(AppNavReducer.popBack(next).fullScreenRoute)
    }

    @Test fun diningRouteKeepsTabAndOpensDialog() {
        val from = state(NavTab.PANTRY, expanded = true).copy(fullScreenRoute = AppRoute.WeeklyPlan)
        val next = AppNavReducer.reduce(from, AppRoute.Dining)
        assertEquals(NavTab.PANTRY, next.tab)
        assertNull(next.fullScreenRoute)
        assertFalse(next.shoppingQueueExpanded)
        assertTrue(next.diningDialogOpen)
        assertTrue(AppNavReducer.hasBackTarget(next))
    }

    @Test fun closeDiningClosesDialog() {
        val open = AppNavReducer.reduce(state(), AppRoute.Dining)
        assertFalse(AppNavReducer.closeDining(open).diningDialogOpen)
    }

    @Test fun popBackClosesDiningFirst() {
        val from = state(NavTab.RECIPES, expanded = true).copy(diningDialogOpen = true, fullScreenRoute = AppRoute.WeeklyPlan)
        val next = AppNavReducer.popBack(from)
        assertFalse(next.diningDialogOpen)
        assertTrue(next.shoppingQueueExpanded)
        assertEquals(AppRoute.WeeklyPlan, next.fullScreenRoute)
    }

    @Test fun popBackWithNothingOpenIsNoop() {
        val s = state(NavTab.PANTRY)
        assertEquals(s, AppNavReducer.popBack(s))
        assertFalse(AppNavReducer.hasBackTarget(s))
    }

    @Test fun selectTabCollapsesBoxButKeepsPin() {
        val next = AppNavReducer.selectTab(state(expanded = true), NavTab.SETTINGS)
        assertFalse(next.shoppingQueueExpanded)
        assertTrue(next.shoppingQueuePinned)
    }

    @Test fun afterStockUnpinsOnlyWhenNothingLeft() {
        assertFalse(AppNavReducer.afterStock(state(expanded = true), anythingLeft = false).shoppingQueuePinned)
        val kept = AppNavReducer.afterStock(state(expanded = true), anythingLeft = true)
        assertTrue(kept.shoppingQueuePinned)
        assertFalse(kept.shoppingQueueExpanded)
    }
}
