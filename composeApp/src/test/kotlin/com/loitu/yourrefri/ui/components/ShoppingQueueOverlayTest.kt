package com.loitu.yourrefri.ui.components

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
}
