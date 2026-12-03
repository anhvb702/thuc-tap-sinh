package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.logic.PantryCell
import com.loitu.yourrefri.feature.pantry.logic.Urgency
import com.loitu.yourrefri.feature.pantry.logic.urgencyOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PantryTabFilterTest {
    private fun cell(
        id: String,
        have: Boolean = true,
        urgency: Urgency? = null,
        kind: String = "fresh",
        group: String? = null,
    ) = PantryCell(
        ingredientId = id,
        nameVi = id,
        have = have,
        quantity = 1,
        unit = "g",
        daysLeft = null,
        urgency = urgency,
        kind = kind,
        group = group,
    )

    @Test
    fun allKeepsOnlyCellsThatAreHave() {
        val cells = listOf(
            cell("a", have = true),
            cell("b", have = false),
            cell("c", have = true),
            cell("d", have = false),
        )

        assertEquals(listOf("a", "c"), filterPantryCells(cells, PantryTabFilter.ALL).map { it.ingredientId })
    }

    @Test
    fun useSoonKeepsSoonAndOverdueOnly() {
        val fresh = cell("tuoi", urgency = urgencyOf(5))
        val soon = cell("sap-dung", urgency = urgencyOf(1))
        val overdue = cell("qua-han", urgency = urgencyOf(-2))

        val result = filterPantryCells(listOf(fresh, soon, overdue), PantryTabFilter.USE_SOON)

        assertEquals(listOf("sap-dung", "qua-han"), result.map { it.ingredientId })
    }

    @Test
    fun frozenAndChilledSplitByFreezerItems() {
        val cells = listOf(
            cell("thit-bo"),
            cell("cai-xanh"),
        )

        assertEquals(listOf("thit-bo"), filterPantryCells(cells, PantryTabFilter.FROZEN).map { it.ingredientId })
        assertEquals(listOf("cai-xanh"), filterPantryCells(cells, PantryTabFilter.CHILLED).map { it.ingredientId })
    }

    @Test
    fun leftoverKeepsReadyFoodAndDoThuaGroup() {
        val cells = listOf(
            cell("com-nguoi", kind = "ready"),
            cell("canh-thua", group = "do-thua"),
            cell("cai-xanh"),
        )

        assertEquals(
            listOf("com-nguoi", "canh-thua"),
            filterPantryCells(cells, PantryTabFilter.LEFTOVER).map { it.ingredientId },
        )
    }

    @Test
    fun seasoningKeepsSeasoningKindAndGiaViGroup() {
        val cells = listOf(
            cell("nuoc-mam", kind = "seasoning"),
            cell("dau-an", group = "gia-vi"),
            cell("cai-xanh"),
        )

        assertEquals(
            listOf("nuoc-mam", "dau-an"),
            filterPantryCells(cells, PantryTabFilter.SEASONING).map { it.ingredientId },
        )
    }

    @Test
    fun countUseSoonIgnoresCellsThatAreNotHave() {
        val cells = listOf(
            cell("da-het", have = false, urgency = Urgency.EXPIRED),
            cell("sap-het", urgency = Urgency.SOON),
            cell("qua-han", urgency = Urgency.EXPIRED),
        )

        assertEquals(2, countUseSoon(cells))
    }

    @Test
    fun chipLabelsCarryCountsOnlyWhereRequired() {
        assertEquals("Tất cả (4)", pantryTabChipLabel(PantryTabFilter.ALL, haveCount = 4, useSoonCount = 0))
        assertEquals("Dùng sớm (2)", pantryTabChipLabel(PantryTabFilter.USE_SOON, haveCount = 4, useSoonCount = 2))
        assertEquals("Dùng sớm", pantryTabChipLabel(PantryTabFilter.USE_SOON, haveCount = 4, useSoonCount = 0))
        assertEquals("Ngăn đông", pantryTabChipLabel(PantryTabFilter.FROZEN, haveCount = 4, useSoonCount = 2))
    }

    @Test
    fun copyHasNoForbiddenWords() {
        val copy = PantryTabFilter.entries.map { it.labelVi } + listOf(
            ADD_SHEET_TITLE,
            ADD_SHEET_INGREDIENT_TITLE, ADD_SHEET_INGREDIENT_SUBTITLE,
            ADD_SHEET_VOICE_TITLE, ADD_SHEET_VOICE_SUBTITLE,
            ADD_SHEET_LEFTOVER_TITLE, ADD_SHEET_LEFTOVER_SUBTITLE,
            ADD_SHEET_OTHER_TITLE, ADD_SHEET_OTHER_SUBTITLE,
        )
        val banned = listOf("bạn quên", "lãng phí", "bỏ lỡ", "hết hạn", "điểm số", "so sánh", "streak") // lint-copy: rule

        copy.forEach { text ->
            banned.forEach { word -> assertFalse(text.contains(word, ignoreCase = true), "$word in $text") }
        }
    }
}
