package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.data.PantryItem
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuickAddConfirmTest {
    private val today = LocalDate(2026, 11, 12)
    private val state = PantryGridState(
        today = today,
        ingredients = listOf(
            Ingredient("egg", "Trứng gà", "sua-trung", 7),
            Ingredient("pork", "Thịt heo", "thit", 3),
            Ingredient("tomato", "Cà chua", "rau-cu", 7),
            Ingredient("milk", "Sữa tươi", "sua-trung", 5),
            Ingredient("milk_alt", "Sữa hạt", "sua-trung", 5),
        ),
        pantry = mapOf("egg" to PantryItem("egg", true, today)),
    )

    @Test fun uniquePresentMatch_increasesByOne() {
        assertEquals(listOf(PantryGridAction.IncreaseQuantity("egg")), quickAddConfirmActions(state, emptySet(), "Trứng gà", 3))
        assertEquals(listOf(PantryGridAction.IncreaseQuantity("egg")), quickAddConfirmActions(state, emptySet(), "trung ga", null))
    }

    @Test fun absentUniqueMatch_stillAdds() {
        assertEquals(listOf(PantryGridAction.AddIngredient("tomato", 3)), quickAddConfirmActions(state, emptySet(), "Cà chua", 3))
    }

    @Test fun selectedTiles_winOverTypedPresentName() {
        assertEquals(listOf(PantryGridAction.AddIngredient("pork", null)), quickAddConfirmActions(state, setOf("pork"), "Trứng gà", null))
    }

    @Test fun ambiguousOrBlankQuery_doesNothing() {
        assertEquals(emptyList(), quickAddConfirmActions(state, emptySet(), "Sữa", null))
        assertEquals(emptyList(), quickAddConfirmActions(state, emptySet(), "  ", null))
        val mixed = state.copy(pantry = state.pantry + ("milk" to PantryItem("milk", true, today)))
        assertEquals(emptyList(), quickAddConfirmActions(mixed, emptySet(), "Sữa", null))
    }

    @Test fun confirmLabel_saysOneMoreOnlyForExistingMatch() {
        assertEquals("Thêm 1 nữa vào tủ", quickAddConfirmLabelFor(0, true))
        assertEquals("Thêm vào tủ", quickAddConfirmLabelFor(0, false))
        assertEquals("Thêm 2 món vào tủ", quickAddConfirmLabelFor(2, false))
    }

    @Test fun hintKeepsAlreadyPresentPhrase() {
        assertTrue(AddFoodSheetCopy.alreadyPresentWithIncrease.contains("đã có trong tủ"))
    }

    @Test fun presentItemsStillNotOfferedAsTiles() {
        assertTrue(quickAddSuggestions(state).none { it.id == "egg" })
        assertTrue(quickAddSuggestions(state, "Trứng gà").isEmpty())
    }

    @Test fun unmatchedName_addsAsCustomFood() {
        assertEquals(listOf(PantryGridAction.AddIngredient("custom:Không có", null)), quickAddConfirmActions(state, emptySet(), "Không có", null))
        assertEquals(listOf(PantryGridAction.AddIngredient("custom:Rau cải", 3)), quickAddConfirmActions(state, emptySet(), "  Rau   cải ", 3))
    }

    @Test fun invalidCustomName_doesNothing() {
        assertEquals(emptyList(), quickAddConfirmActions(state, emptySet(), "ca, rot", null))
        assertEquals(emptyList(), quickAddConfirmActions(state, emptySet(), "a".repeat(41), null))
    }

    // U17-01: chọn 2 cột và chỉnh số lượng

    @Test fun u1701_toggleSelectsNewItemWithQuantityOne() =
        assertEquals(mapOf("ca_chua" to 1), toggleQuickAddQuantity(emptyMap(), "ca_chua"))

    @Test fun u1701_toggleDeselectsExistingItem() =
        assertEquals(emptyMap(), toggleQuickAddQuantity(mapOf("ca_chua" to 3), "ca_chua"))

    @Test fun u1701_setQuantityChangesValue() =
        assertEquals(mapOf("ca_chua" to 5), setQuickAddQuantity(mapOf("ca_chua" to 1), "ca_chua", 5))

    @Test fun u1701_setQuantityZeroRemovesItem() =
        assertEquals(emptyMap(), setQuickAddQuantity(mapOf("ca_chua" to 1), "ca_chua", 0))

    @Test fun u1701_setQuantityClampsToMax() =
        assertEquals(mapOf("trung" to MAX_QUICK_ADD_QUANTITY), setQuickAddQuantity(emptyMap(), "trung", 99))

    @Test fun u1701_actionsCarryQuantity() =
        assertEquals(
            listOf(
                PantryGridAction.AddIngredient("trung", null),
                PantryGridAction.SetQuantity("trung", 3),
            ),
            quickAddActionsWithQuantities(mapOf("trung" to 3), null),
        )

    @Test fun u1701_totalSummaryLabel() {
        assertEquals("Thêm 2 món vào tủ", quickAddTotalSummaryLabel(mapOf("a" to 2, "b" to 1)))
        assertEquals("Chọn món để thêm", quickAddTotalSummaryLabel(emptyMap()))
    }
}
