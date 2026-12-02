package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.data.PantryItem
import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PantryQuickActionsTest {
    private val today = LocalDate(2026, 11, 19)
    private val state = PantryGridState(
        today = today,
        ingredients = listOf(Ingredient("thit-heo", "Thịt heo", "thit", 3), Ingredient("trung-ga", "Trứng gà", "sua-trung", 7)),
        pantry = mapOf("thit-heo" to PantryItem("thit-heo", true, today)),
    )

    @Test fun combo_increasesPresent_addsMissing_skipsUnknown() {
        val combo = GroceryCombo("x", "X", "X", listOf("thit-heo", "trung-ga", "khong-co"))
        assertEquals(
            listOf(PantryGridAction.IncreaseQuantity("thit-heo"), PantryGridAction.AddIngredient("trung-ga", null)),
            comboActionsFor(combo, state),
        )
    }

    @Test fun clearAll_marksEveryPresentItem_once() {
        val all = state.copy(
            ingredients = state.ingredients + Ingredient("tom", "Tôm", "hai-san", 2),
            pantry = state.pantry + ("tom" to PantryItem("tom", true, today)) +
                ("trung-ga" to PantryItem("trung-ga", false, today)),
        )
        assertEquals(
            listOf(PantryGridAction.Tap("thit-heo"), PantryGridAction.Tap("tom")),
            clearAllPantryActions(all),
        )
    }

    @Test fun copy_hasNoProductBannedWords() {
        val copy = (GROCERY_COMBOS.flatMap { listOf(it.titleVi, it.subtitleVi) } + LEFTOVER_PRESETS + "Đã dọn món khỏi tủ" + "Hoàn tác").joinToString(" ").lowercase()
        listOf("bạn quên", "lãng phí", "bỏ lỡ", "hết hạn", "điểm số", "streak").forEach { assertFalse(copy.contains(it), it) } // lint-copy: rule
        assertTrue(copy.contains("hoàn tác"))
    }

    @Test fun comboItemsFor_excludesUnknownIdsAndMarksAlreadyHave() {
        val combo = GroceryCombo("x", "X", "X", listOf("trung-ga", "khong-co", "thit-heo", "tom"))
        val pantryState = state.copy(
            ingredients = state.ingredients + Ingredient("tom", "Tôm", "hai-san", 2),
            pantry = state.pantry + ("trung-ga" to PantryItem("trung-ga", false, today)),
        )
        assertEquals(
            listOf(
                ComboIngredientItem("trung-ga", "Trứng gà", false),
                ComboIngredientItem("thit-heo", "Thịt heo", true),
                ComboIngredientItem("tom", "Tôm", false),
            ),
            comboItemsFor(combo, pantryState),
        )
    }

    @Test fun comboActionsForSelected_addsNewAndIncreasesExistingOnlyForSelected() {
        val combo = GroceryCombo("x", "X", "X", listOf("trung-ga", "ca-chua", "khong-co", "thit-heo"))
        val pantryState = state.copy(
            ingredients = state.ingredients + listOf(Ingredient("ca-chua", "Cà chua", "rau", 4), Ingredient("tom", "Tôm", "hai-san", 2)),
            pantry = state.pantry + ("trung-ga" to PantryItem("trung-ga", false, today)),
        )
        assertEquals(
            listOf(PantryGridAction.AddIngredient("trung-ga", null), PantryGridAction.IncreaseQuantity("thit-heo")),
            comboActionsForSelected(combo, setOf("thit-heo", "khong-co", "trung-ga", "tom"), pantryState),
        )
    }

    @Test fun comboActionsForSelected_emptySelectionReturnsNoActions() {
        val combo = GroceryCombo("x", "X", "X", listOf("thit-heo", "trung-ga"))
        assertEquals(emptyList(), comboActionsForSelected(combo, emptySet(), state))
    }

    @Test fun comboChipLabel_appendsPlusOneWhenAlreadyHave() {
        assertEquals("Thịt heo +1", comboChipLabel(ComboIngredientItem("thit-heo", "Thịt heo", true)))
        assertEquals("Trứng gà", comboChipLabel(ComboIngredientItem("trung-ga", "Trứng gà", false)))
    }

    @Test fun comboConfirmLabel_formatsCountAndZeroPrompt() {
        assertEquals("Chọn ít nhất 1 món", comboConfirmLabel(0))
        assertEquals("Thêm 1 món vào tủ", comboConfirmLabel(1))
        assertEquals("Thêm 3 món vào tủ", comboConfirmLabel(3))
    }

    @Test fun comboReviewCtaLabel_showsCountOrPlainLabel() {
        assertEquals("Cất 3 món vào tủ", comboReviewCtaLabel(3))
        assertEquals("Cất vào tủ", comboReviewCtaLabel(0))
    }

    @Test fun toggleComboIngredient_removesWhenPresentAddsWhenAbsent() {
        assertEquals(setOf("b"), toggleComboIngredient(setOf("a", "b"), "a"))
        assertEquals(setOf("a", "b"), toggleComboIngredient(setOf("a"), "b"))
    }

    @Test fun formatLeftoverEntryName_neverContainsComma() {
        assertEquals(false, formatLeftoverEntryName("Thịt kho", "1 hộp, 300g").contains(','))
    }

    @Test fun formatLeftoverEntryName_appendsQuantityOnlyWhenPresent() {
        assertEquals("Canh chua (1 hộp)", formatLeftoverEntryName("Canh chua", "1 hộp"))
        assertEquals("Canh chua", formatLeftoverEntryName("Canh chua", "   "))
        assertEquals("Thịt kho (1 hộp)", formatLeftoverEntryName("  Thịt kho ", " 1 hộp "))
    }

    @Test fun clampLeftoverDays_keepsWithinOneToFive() {
        assertEquals(1, clampLeftoverDays(0))
        assertEquals(2, clampLeftoverDays(2))
        assertEquals(5, clampLeftoverDays(9))
    }

    @Test fun comboLabels_containNoBannedCopy() {
        val copy = GROCERY_COMBOS.map { it.titleVi } +
            listOf(comboConfirmLabel(0), comboConfirmLabel(2)) +
            listOf(
                comboChipLabel(ComboIngredientItem("thit-heo", "Thịt heo", true)),
                comboChipLabel(ComboIngredientItem("trung-ga", "Trứng gà", false)),
            )
        val banned = listOf("bạn quên", "lãng phí", "bỏ lỡ", "hết hạn", "điểm số", "so sánh", "streak", "chuỗi ngày liên tiếp", "xếp hạng", "so với người khác", "đáng xấu hổ") // lint-copy: rule
        copy.forEach { label ->
            banned.forEach { word -> assertFalse(label.contains(word, ignoreCase = true), label) }
        }
    }
}
