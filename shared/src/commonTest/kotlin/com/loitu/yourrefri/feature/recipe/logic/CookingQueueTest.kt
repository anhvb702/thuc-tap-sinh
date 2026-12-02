package com.loitu.yourrefri.feature.recipe.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CookingQueueTest {

    private val r = CookingQueueReducer

    private fun state1() = r.startOrFocus(CookingQueueState(), "r1", "Thịt kho", 4)
    private fun state2() = r.startOrFocus(state1(), "r2", "Rau muống", 3)

    // Bảng test 1–8 (docs/tests/U16-03.md)

    @Test
    fun case1_startFirstDish() {
        val s = state1()
        assertEquals(1, s.entries.size)
        assertEquals("r1", s.activeRecipeId)
        assertEquals(0, s.entries.single().stepIndex)
    }

    @Test
    fun case2_addSecondDishKeepsFirstProgressAndTimer() {
        val s = r.setTimerEnd(r.updateStep(state1(), "r1", 2), "r1", 9_000L)
        val next = r.startOrFocus(s, "r2", "Rau muống", 3)
        assertEquals(2, next.entries.size)
        assertEquals("r2", next.activeRecipeId)
        val first = next.entries.first { it.recipeId == "r1" }
        assertEquals(2, first.stepIndex)
        assertEquals(9_000L, first.timerEndEpochMs)
    }

    @Test
    fun case3_refocusExistingDishDoesNotDuplicate() {
        val s = r.startOrFocus(state2(), "r1", "Thịt kho", 4)
        assertEquals(2, s.entries.size)
        assertEquals("r1", s.activeRecipeId)
    }

    @Test
    fun case4_maxFourConcurrentDishes() {
        var s = CookingQueueState()
        for (i in 1..5) s = r.startOrFocus(s, "r$i", "Món $i", 2)
        assertEquals(MAX_CONCURRENT_DISHES, s.entries.size)
        assertEquals(4, s.entries.size)
        assertFalse(s.entries.any { it.recipeId == "r5" })
        assertEquals("r4", s.activeRecipeId)
    }

    @Test
    fun case5_updateStepClampsToRange() {
        val high = r.updateStep(state1(), "r1", 99)
        assertEquals(3, high.entries.single().stepIndex)
        val low = r.updateStep(state1(), "r1", -1)
        assertEquals(0, low.entries.single().stepIndex)
    }

    @Test
    fun case6_remainingSecondsCountsDown() {
        val e = CookingQueueEntry("r1", "Thịt kho", 0, 4, timerEndEpochMs = 10_000L)
        assertEquals(6, r.remainingSeconds(e, 4_500L))
        assertFalse(r.isTimerDone(e, 4_500L))
    }

    @Test
    fun case7_backgroundTimerDone() {
        val s = r.setTimerEnd(state2(), "r1", 10_000L)
        val e = s.entries.first { it.recipeId == "r1" }
        assertEquals(0, r.remainingSeconds(e, 10_000L))
        assertTrue(r.isTimerDone(e, 10_000L))
        assertTrue(r.hasAnyDoneTimer(s, 10_000L))
    }

    @Test
    fun case8_finishActiveDishFallsBackToRemaining() {
        val s = r.finishOrRemove(state2(), "r2")
        assertEquals(listOf("r1"), s.entries.map { it.recipeId })
        assertEquals("r1", s.activeRecipeId)
    }

    // Biên bổ sung

    @Test
    fun startTrimsTitleAndCoercesTotalStepsToAtLeastOne() {
        val s = r.startOrFocus(CookingQueueState(), "r1", "  Canh chua  ", 0)
        val e = s.entries.single()
        assertEquals("Canh chua", e.title)
        assertEquals(1, e.totalSteps)
        assertNull(e.timerEndEpochMs)
    }

    @Test
    fun updateStepUnknownRecipeIsNoOp() {
        assertEquals(state2(), r.updateStep(state2(), "missing", 1))
    }

    @Test
    fun finishNonActiveDishKeepsActive() {
        val s = r.finishOrRemove(state2(), "r1")
        assertEquals(listOf("r2"), s.entries.map { it.recipeId })
        assertEquals("r2", s.activeRecipeId)
    }

    @Test
    fun remainingSecondsRoundsUpAndNullWithoutTimer() {
        val e = CookingQueueEntry("r1", "Thịt kho", 0, 4, timerEndEpochMs = 10_000L)
        assertEquals(1, r.remainingSeconds(e, 9_001L))
        assertEquals(1, r.remainingSeconds(e, 9_999L))
        assertNull(r.remainingSeconds(e.copy(timerEndEpochMs = null), 9_999L))
        assertFalse(r.isTimerDone(e.copy(timerEndEpochMs = null), 9_999L))
    }

    @Test
    fun setTimerEndNullClearsTimer() {
        val s = r.setTimerEnd(state1(), "r1", 5_000L)
        assertNull(r.setTimerEnd(s, "r1", null).entries.single().timerEndEpochMs)
    }

    @Test
    fun hasAnyDoneTimerFalseWhenNoTimerExpired() {
        val s = r.setTimerEnd(state2(), "r1", 10_000L)
        assertFalse(r.hasAnyDoneTimer(s, 9_999L))
        assertFalse(r.hasAnyDoneTimer(state2(), 10_000L))
    }

    // Mutation 1: CookingQueue.kt:startOrFocus — bỏ kiểm tra trùng recipeId → case 3 phải đỏ.
    // Mutation 2: CookingQueue.kt:startOrFocus — bỏ giới hạn MAX_CONCURRENT_DISHES → case 4 phải đỏ.
    // Mutation 3: CookingQueue.kt:updateStep — bỏ coerceIn → case 5 phải đỏ.
    // Mutation 4: CookingQueue.kt:remainingSeconds — bỏ coerceAtLeast(0) → test "now > end" phải đỏ.
    // Mutation 5: CookingQueue.kt:isTimerDone — đổi >= thành > → test đúng mốc phải đỏ.
    // Mutation 6: CookingQueue.kt:finishOrRemove — luôn activeRecipeId = null → case 8 phải đỏ.

    @Test
    fun remainingSecondsClampsToZeroAfterEnd() {
        val e = CookingQueueEntry("r1", "Thịt kho", 0, 4, timerEndEpochMs = 10_000L)
        assertEquals(0, r.remainingSeconds(e, 12_500L))
    }

    @Test
    fun isTimerDoneExactlyAtEndBoundary() {
        val e = CookingQueueEntry("r1", "Thịt kho", 0, 4, timerEndEpochMs = 10_000L)
        assertTrue(r.isTimerDone(e, 10_000L))
        assertFalse(r.isTimerDone(e, 9_999L))
    }

    @Test
    fun duplicateStartDoesNotExceedLimitAtFull() {
        var s = CookingQueueState()
        for (i in 1..4) s = r.startOrFocus(s, "r$i", "Món $i", 2)
        val again = r.startOrFocus(s, "r2", "Món 2", 2)
        assertEquals(4, again.entries.size)
        assertEquals("r2", again.activeRecipeId)
    }

    @Test
    fun finishOnlyDishLeavesEmptyQueue() {
        val s = r.finishOrRemove(state1(), "r1")
        assertTrue(s.entries.isEmpty())
        assertNull(s.activeRecipeId)
    }
}
