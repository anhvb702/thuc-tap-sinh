package com.loitu.yourrefri.ui.components

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.recipe.data.Measure
import com.loitu.yourrefri.feature.recipe.logic.ShoppingListItem
import com.loitu.yourrefri.feature.recipe.ui.WEEKLY_SHOPPING_CONFIRM_BUTTON_LABEL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingQueueOverlayTest {

    // shoppingQueueRemainingIds

    @Test
    fun `remaining ids - empty inputs return empty`() {
        assertEquals(emptyList<String>(), shoppingQueueRemainingIds(emptyList(), emptySet()))
    }

    @Test
    fun `remaining ids - unchecked id is excluded`() {
        assertEquals(listOf("a", "c"), shoppingQueueRemainingIds(listOf("a", "b", "c"), setOf("b")))
    }

    @Test
    fun `remaining ids - duplicates collapsed`() {
        assertEquals(listOf("a", "b"), shoppingQueueRemainingIds(listOf("a", "a", "b"), emptySet()))
    }

    @Test
    fun `remaining ids - all unchecked returns empty`() {
        assertEquals(emptyList<String>(), shoppingQueueRemainingIds(listOf("a", "b"), setOf("a", "b")))
    }

    @Test
    fun `badge text - empty at zero, number up to 9, capped at 9 plus`() {
        assertEquals("", shoppingQueueBadgeText(0))
        assertEquals("4", shoppingQueueBadgeText(4))
        assertEquals("9", shoppingQueueBadgeText(9))
        assertEquals("9+", shoppingQueueBadgeText(10))
        assertEquals("9+", shoppingQueueBadgeText(12))
    }

    // shouldShowShoppingQueuePill visibility matrix

    @Test
    fun `pill visible - pinned queue with remaining on main tab`() {
        assertTrue(shouldShowShoppingQueuePill(hasPinnedQueue = true, remainingCount = 3, isMainTab = true))
    }

    @Test
    fun `pill hidden - no pinned queue`() {
        assertFalse(shouldShowShoppingQueuePill(hasPinnedQueue = false, remainingCount = 3, isMainTab = true))
    }

    @Test
    fun `pill hidden - zero remaining`() {
        assertFalse(shouldShowShoppingQueuePill(hasPinnedQueue = true, remainingCount = 0, isMainTab = true))
    }

    @Test
    fun `pill hidden - not main tab`() {
        assertFalse(shouldShowShoppingQueuePill(hasPinnedQueue = true, remainingCount = 3, isMainTab = false))
    }

    // shoppingQueuePillLabel

    @Test
    fun `pill label - single item`() {
        assertEquals("Cần mua · 1", shoppingQueuePillLabel(1))
    }

    @Test
    fun `pill label - many items`() {
        assertEquals("Cần mua · 5", shoppingQueuePillLabel(5))
    }

    // stockedToFridgeSnackbarMessage

    @Test
    fun `snackbar message - single item`() {
        assertEquals("Đã cất 1 món vào tủ lạnh", stockedToFridgeSnackbarMessage(1))
    }

    @Test
    fun `snackbar message - multiple items`() {
        assertEquals("Đã cất 3 món vào tủ lạnh", stockedToFridgeSnackbarMessage(3))
    }

    // quadraticBezierPoint

    @Test
    fun `bezier t=0 returns start point`() {
        val (x, y) = quadraticBezierPoint(0f, 0f, 0f, 1f, 1f, 2f, 0f)
        assertEquals(0f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    @Test
    fun `bezier t=1 returns end point`() {
        val (x, y) = quadraticBezierPoint(1f, 0f, 0f, 1f, 1f, 2f, 0f)
        assertEquals(2f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    @Test
    fun `bezier t=0_5 returns mid-curve point`() {
        // p0=(0,0) c=(1,1) p1=(2,0): x=0.25*0+0.5*1+0.25*2=1, y=0.25*0+0.5*1+0.25*0=0.5
        val (x, y) = quadraticBezierPoint(0.5f, 0f, 0f, 1f, 1f, 2f, 0f)
        assertEquals(1f, x, 0.001f)
        assertEquals(0.5f, y, 0.001f)
    }

    @Test
    fun `bezier t=-0_5 clamped to 0 returns start point`() {
        val (x, y) = quadraticBezierPoint(-0.5f, 0f, 0f, 1f, 1f, 2f, 0f)
        assertEquals(0f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    @Test
    fun `bezier t=1_5 clamped to 1 returns end point`() {
        val (x, y) = quadraticBezierPoint(1.5f, 0f, 0f, 1f, 1f, 2f, 0f)
        assertEquals(2f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    // formatQueueMeasures

    @Test
    fun `format measures - single gram`() {
        assertEquals("600g", formatQueueMeasures(listOf(Measure(600.0, "g"))))
    }

    @Test
    fun `format measures - limited to two units plus remainder`() {
        val measures = listOf(Measure(2.0, "bó"), Measure(300.0, "g"), Measure(1.0, "củ"))
        assertEquals("2 bó, 300g +1", formatQueueMeasures(measures))
    }

    @Test
    fun `format measures - empty is blank`() {
        assertEquals("", formatQueueMeasures(emptyList()))
    }

    // shoppingQueueCtaLabel

    @Test
    fun `cta label - selected items`() {
        assertEquals("Cất 2 món đã chọn vào tủ", shoppingQueueCtaLabel(selectedCount = 2, remainingCount = 5))
    }

    @Test
    fun `cta label - nothing selected stocks all`() {
        assertEquals("Cất tất cả 5 món vào tủ", shoppingQueueCtaLabel(selectedCount = 0, remainingCount = 5))
    }

    // toggleQueueSide / boughtIds

    @Test
    fun `side toggles both ways`() {
        assertEquals(QueueSide.START, toggleQueueSide(QueueSide.END))
        assertEquals(QueueSide.END, toggleQueueSide(QueueSide.START))
    }

    @Test
    fun `bought ids toggle on and off`() {
        val on = toggleBoughtId(emptySet(), "a")
        assertEquals(setOf("a"), on)
        assertEquals(emptySet<String>(), toggleBoughtId(on, "a"))
    }

    // shoppingQueueBuyItems / shoppingQueueStockIds

    private fun item(id: String, inPantry: Boolean, missing: Int) = ShoppingListItem(
        ingredient = Ingredient(id, id, "g", 3),
        mealCount = 2, alreadyInPantry = inPantry, availableQuantity = 2 - missing, missingQuantity = missing,
    )

    @Test
    fun `buy items - only those still needed`() {
        val items = listOf(item("a", false, 2), item("b", true, 0), item("c", true, 1))
        assertEquals(listOf("a", "c"), shoppingQueueBuyItems(items).map { it.ingredient.id })
    }

    // U12-01: luồng "Đã đi chợ xong" → "Bạn đã mua những gì"

    @Test
    fun `done label - nothing selected has no counter`() {
        assertEquals("Đã đi chợ xong", shoppingQueueDoneLabel(0, 4))
    }

    @Test
    fun `done label - shows selected over total`() {
        assertEquals("Đã đi chợ xong (2/4)", shoppingQueueDoneLabel(2, 4))
    }

    @Test
    fun `weekly shopping confirm button label`() {
        assertEquals("Chốt đi chợ", WEEKLY_SHOPPING_CONFIRM_BUTTON_LABEL)
    }

    @Test
    fun `done enabled only when something selected`() {
        assertFalse(isShoppingDoneEnabled(0))
        assertTrue(isShoppingDoneEnabled(1))
    }

    @Test
    fun `summary remaining note - shown only when items remain`() {
        assertEquals("Còn 2 món, mình giữ lại cho lần sau nhé.", shoppingQueueSummaryRemainingNote(2))
        assertEquals(null, shoppingQueueSummaryRemainingNote(0))
    }

    @Test
    fun `bought items - filters by bought ids`() {
        val items = listOf(item("a", false, 1), item("b", false, 1), item("c", false, 1))
        assertEquals(listOf("a", "c"), shoppingQueueBoughtItems(items, setOf("a", "c")).map { it.ingredient.id })
    }

    @Test
    fun `remaining after stock - counts items not bought`() {
        val items = listOf(item("a", false, 1), item("b", false, 1), item("c", false, 1))
        assertEquals(2, shoppingQueueRemainingAfterStock(items, setOf("a")))
        assertEquals(0, shoppingQueueRemainingAfterStock(items, setOf("a", "b", "c")))
    }

    @Test
    fun `stock ids - bought subset repeats by missing quantity`() {
        val items = listOf(item("a", false, 2), item("c", true, 1))
        assertEquals(listOf("a", "a"), shoppingQueueStockIds(items, setOf("a")))
        assertEquals(listOf("a", "a", "c"), shoppingQueueStockIds(items, emptySet()))
    }

    @Test
    fun `weekly shopping title is minimal`() {
        assertEquals("Tuần này", com.loitu.yourrefri.feature.recipe.ui.WEEKLY_SHOPPING_TITLE)
    }

    // U14-01

    @Test
    fun `toggleAll - none selected selects all`() {
        assertEquals(setOf("a", "b"), toggleAllBoughtIds(listOf("a", "b"), emptySet()))
    }

    @Test
    fun `toggleAll - partial selection selects all`() {
        assertEquals(setOf("a", "b"), toggleAllBoughtIds(listOf("a", "b"), setOf("a")))
    }

    @Test
    fun `toggleAll - all selected clears`() {
        assertEquals(emptySet<String>(), toggleAllBoughtIds(listOf("a", "b"), setOf("a", "b")))
    }

    @Test
    fun `toggleAll - empty list stays empty`() {
        assertEquals(emptySet<String>(), toggleAllBoughtIds(emptyList(), emptySet()))
    }

    @Test
    fun `select all label switches`() {
        assertEquals("Chọn hết", selectAllQueueLabel(false))
        assertEquals("Bỏ chọn", selectAllQueueLabel(true))
    }

    @Test
    fun `dismiss undo message`() {
        assertEquals("Đã ẩn danh sách đi chợ", DISMISS_QUEUE_UNDO_MESSAGE)
    }

    @Test
    fun `fly alpha stays opaque until 80 percent`() {
        listOf(0f, 0.5f, 0.8f).forEach { assertEquals(1f, flyToFridgeAlpha(it), 1e-4f) }
    }

    @Test
    fun `fly alpha fades at the end`() {
        assertEquals(0.5f, flyToFridgeAlpha(0.9f), 1e-4f)
        assertEquals(0f, flyToFridgeAlpha(1f), 1e-4f)
    }

    @Test
    fun `fly duration is 750ms`() {
        assertEquals(750, FLY_TO_FRIDGE_DURATION_MS)
        assertTrue(FLY_TO_FRIDGE_DURATION_MS in 700..900)
    }
}
