package com.loitu.yourrefri.feature.recipe.logic

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.recipe.data.Measure
import com.loitu.yourrefri.feature.recipe.data.Recipe
import com.loitu.yourrefri.feature.recipe.data.Slot
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WeeklyShoppingQuantityTest {

    private val pork = Ingredient(id = "thit-heo", nameVi = "Thịt heo", group = "thit", defaultShelfDays = 2)
    private val egg = Ingredient(id = "trung-ga", nameVi = "Trứng gà", group = "sua-trung", defaultShelfDays = 21)
    private val tomato = Ingredient(id = "ca-chua", nameVi = "Cà chua", group = "rau-cu", defaultShelfDays = 5)

    private val state = PantryGridState(
        today = LocalDate(2026, 12, 1),
        ingredients = listOf(pork, egg, tomato),
        pantry = emptyMap(),
    )

    private val porkEgg = Recipe(
        id = "thit-kho-trung",
        title = "Thịt kho trứng",
        steps = listOf("Kho thịt với trứng."),
        servings = 2,
        required = listOf(
            Slot(listOf("thit-heo"), mapOf("thit-heo" to Measure(350.0, "g"))),
            Slot(listOf("trung-ga"), mapOf("trung-ga" to Measure(4.0, "quả"))),
        ),
    )

    private val porkTomato = Recipe(
        id = "thit-sot-ca",
        title = "Thịt sốt cà",
        steps = listOf("Xào thịt với cà chua."),
        servings = 2,
        required = listOf(
            Slot(listOf("thit-heo"), mapOf("thit-heo" to Measure(350.0, "g"))),
            Slot(listOf("ca-chua"), mapOf("ca-chua" to Measure(2.0, "quả"))),
        ),
    )

    @Test
    fun parseServingsInputClampsAndFallsBackSafely() {
        assertEquals(2, parseServingsInput("", fallback = 2))
        assertEquals(2, parseServingsInput("abc", fallback = 2))
        assertEquals(2, parseServingsInput("0", fallback = 2))
        assertEquals(2, parseServingsInput("-5", fallback = 2))
        assertEquals(5, parseServingsInput("5", fallback = 2))
        assertEquals(MAX_WEEKLY_SERVINGS, parseServingsInput("99", fallback = 2))
    }

    @Test
    fun aggregateMeasuresSumsAndConvertsGramsToKilograms() {
        val aggregated = aggregateMeasures(
            listOf(
                Measure(350.0, "g"),
                Measure(350.0, "g"),
                Measure(550.0, "g"),
            ),
        )
        assertEquals(listOf(Measure(1.25, "kg")), aggregated)
        assertEquals("1,25 kg", formatMeasuresVi(aggregated))
        assertEquals("1 kg", formatMeasuresVi(aggregateMeasures(listOf(Measure(333.3333, "g"), Measure(333.3333, "g"), Measure(333.3334, "g")))))
    }

    @Test
    fun aggregateMeasuresKeepsDistinctUnitsSeparate() {
        val aggregated = aggregateMeasures(
            listOf(
                Measure(300.0, "g"),
                Measure(2.0, "miếng"),
            ),
        )
        assertEquals("300 g + 2 miếng", formatMeasuresVi(aggregated))
    }

    @Test
    fun buildWeeklyShoppingListAggregatesAndScalesByCustomServings() {
        val plan = listOf(
            PlannedDayMeal(dayIndex = 0, dayLabelVi = "Thứ 2", recipe = porkEgg, matchReasonVi = ""),
            PlannedDayMeal(dayIndex = 1, dayLabelVi = "Thứ 3", recipe = porkTomato, matchReasonVi = ""),
        )
        val itemsFor4 = buildWeeklyShoppingList(plan, state, servings = 4)
        val porkItem = itemsFor4.first { it.ingredient.id == "thit-heo" }
        val eggItem = itemsFor4.first { it.ingredient.id == "trung-ga" }
        val tomatoItem = itemsFor4.first { it.ingredient.id == "ca-chua" }

        assertEquals("1,4 kg", formatMeasuresVi(porkItem.totalMeasures))
        assertEquals("8 quả", formatMeasuresVi(eggItem.totalMeasures))
        assertEquals("4 quả", formatMeasuresVi(tomatoItem.totalMeasures))
    }

    @Test
    fun dishMeasuresSummaryViScalesForCustomServings() {
        val summary = dishMeasuresSummaryVi(
            recipe = porkEgg,
            targetServings = 3,
            ingredientNames = mapOf("thit-heo" to "Thịt heo", "trung-ga" to "Trứng gà"),
        )
        assertEquals("Thịt heo 525 g · Trứng gà 6 quả", summary)
    }
}
