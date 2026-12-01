package com.loitu.yourrefri.feature.recipe.ui

import com.loitu.yourrefri.feature.recipe.data.Measure
import kotlin.test.Test
import kotlin.test.assertEquals

class WeeklyShoppingQuantityPresentationTest {

    @Test
    fun shoppingItemQuantitySubtitlePrependsAggregatedMeasure() {
        val text = shoppingItemQuantitySubtitle(
            measures = listOf(Measure(1.2, "kg")),
            mealCount = 3,
            availableQuantity = 0,
            missingQuantity = 3,
        )
        assertEquals("Khoảng 1,2 kg · Dùng cho 3 bữa", text)
    }

    @Test
    fun shoppingItemQuantitySubtitleFallsBackWhenMeasuresEmpty() {
        val text = shoppingItemQuantitySubtitle(
            measures = emptyList(),
            mealCount = 2,
            availableQuantity = 1,
            missingQuantity = 1,
        )
        assertEquals("Cần cho 2 bữa (trong tủ có 1, mua thêm 1)", text)
    }

    @Test
    fun servingsSummaryLabelFormatsCustomCount() {
        assertEquals("Ước tính cho 5 người ăn", servingsSummaryLabel(5))
    }
}
