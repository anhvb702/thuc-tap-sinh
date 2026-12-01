package com.loitu.yourrefri.feature.recipe.logic

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.pantry.logic.cellsOf
import com.loitu.yourrefri.feature.recipe.data.Measure
import com.loitu.yourrefri.feature.recipe.data.Recipe
import com.loitu.yourrefri.feature.recipe.data.MealSlot
import com.loitu.yourrefri.feature.recipe.data.MealSlotKey
import kotlinx.datetime.LocalDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlinx.datetime.minus
import kotlin.math.round

const val DEFAULT_WEEKLY_SERVINGS = 2
const val MIN_WEEKLY_SERVINGS = 1
const val MAX_WEEKLY_SERVINGS = 20

enum class DietGoal(val labelVi: String) {
    BALANCED("Cân bằng gia đình"), LIGHT("Thanh đạm · Nhiều rau"),
    RICH_PROTEIN("Đậm đà · Đủ đạm"), QUICK("Nấu nhanh ≤ 20 phút"),
}

enum class FamilyPreferenceTag(val labelVi: String) {
    KID_FAVORITE("Món dễ ăn (trứng, gà, khoai)"), SEAFOOD("Cá & Tôm"),
    VEGGIE_TOFU("Rau, Đậu & Nấm"), MEAT("Thịt heo, bò, gà"),
}

enum class WeeklyDishSlot { DINNER_MAIN, DINNER_SIDE, LUNCH_MAIN, LUNCH_SIDE }

fun weeklyDishSwapKey(dayIndex: Int, slot: WeeklyDishSlot): Int = 100 + dayIndex * 10 + slot.ordinal

fun isValidWeeklySwapKey(key: Int): Boolean =
    key in 0..6 || (key >= 100 && (key - 100) / 10 in 0..6 && (key - 100) % 10 in WeeklyDishSlot.entries.indices)

data class PlannedDayMeal(
    val dayIndex: Int,
    val dayLabelVi: String,
    val recipe: Recipe,
    val matchReasonVi: String,
    val sideRecipe: Recipe? = null,
    val mealTypeVi: String = "Bữa cơm chính",
    val mealSlot: MealSlot = MealSlot.DINNER,
    val lunchRecipe: Recipe? = null,
    val lunchSideRecipe: Recipe? = null,
) {
    val dishes: List<Recipe>
        get() = listOfNotNull(recipe, sideRecipe, lunchRecipe, lunchSideRecipe)
}

data class ShoppingListItem(
    val ingredient: Ingredient,
    val mealCount: Int,
    val alreadyInPantry: Boolean,
    val availableQuantity: Int = if (alreadyInPantry) mealCount else 0,
    val missingQuantity: Int = if (alreadyInPantry) 0 else mealCount,
    val totalMeasures: List<Measure> = emptyList(),
)

fun parseServingsInput(raw: String, fallback: Int = DEFAULT_WEEKLY_SERVINGS): Int {
    val parsed = raw.trim().toIntOrNull() ?: return fallback
    if (parsed < MIN_WEEKLY_SERVINGS) return fallback
    return parsed.coerceAtMost(MAX_WEEKLY_SERVINGS)
}

fun scaleMeasure(measure: Measure, recipeServings: Int, targetServings: Int): Measure {
    val base = recipeServings.coerceAtLeast(1).toDouble()
    val target = targetServings.coerceIn(MIN_WEEKLY_SERVINGS, MAX_WEEKLY_SERVINGS).toDouble()
    return measure.copy(amount = measure.amount * target / base)
}

fun aggregateMeasures(measures: List<Measure>): List<Measure> {
    if (measures.isEmpty()) return emptyList()
    val totals = linkedMapOf<String, Double>()
    val displayUnits = mutableMapOf<String, String>()
    measures.forEach { measure ->
        val trimmed = measure.unit.trim()
        val lower = trimmed.lowercase()
        val (key, scaledAmount, display) = when (lower) {
            "kg" -> Triple("g", measure.amount * 1000.0, "g")
            "l", "lít" -> Triple("ml", measure.amount * 1000.0, "ml")
            else -> Triple(lower, measure.amount, trimmed)
        }
        totals[key] = (totals[key] ?: 0.0) + scaledAmount
        displayUnits.putIfAbsent(key, display)
    }
    return totals.map { (key, rawSum) ->
        val sum = round(rawSum * 1000.0) / 1000.0
        when {
            key == "g" && sum >= 1000.0 -> Measure(sum / 1000.0, "kg")
            key == "ml" && sum >= 1000.0 -> Measure(sum / 1000.0, "lít")
            else -> Measure(sum, displayUnits.getValue(key))
        }
    }
}

fun formatMeasureVi(measure: Measure): String {
    val unitLower = measure.unit.trim().lowercase()
    val numberText = when (unitLower) {
        "g", "ml" -> round(measure.amount).toLong().coerceAtLeast(1L).toString()
        "kg", "l", "lít" -> {
            val rounded = round(measure.amount * 100.0) / 100.0
            if (rounded == rounded.toLong().toDouble()) {
                rounded.toLong().toString()
            } else {
                rounded.toString().trimEnd('0').trimEnd('.').replace('.', ',')
            }
        }
        else -> {
            val rounded = (round(measure.amount * 10.0) / 10.0).coerceAtLeast(0.1)
            if (rounded == rounded.toLong().toDouble()) {
                rounded.toLong().toString()
            } else {
                rounded.toString().replace('.', ',')
            }
        }
    }
    return "$numberText ${measure.unit}"
}

fun formatMeasuresVi(measures: List<Measure>): String =
    measures.joinToString(" + ") { formatMeasureVi(it) }

fun dishMeasuresSummaryVi(
    recipe: Recipe,
    targetServings: Int = DEFAULT_WEEKLY_SERVINGS,
    ingredientNames: Map<String, String> = emptyMap(),
): String = recipe.required.mapNotNull { slot ->
    val id = slot.anyOf.firstOrNull() ?: return@mapNotNull null
    val measure = slot.measures[id] ?: return@mapNotNull null
    val scaled = aggregateMeasures(listOf(scaleMeasure(measure, recipe.servings, targetServings)))
    val formatted = formatMeasuresVi(scaled)
    if (formatted.isEmpty()) null else "${ingredientNames[id] ?: id} $formatted"
}.joinToString(" · ")

private val days = listOf("Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật")
private val lightIds = setOf("rau-muong", "rau-ngot", "cai-ngot", "xa-lach", "bi-xanh", "dau-phu", "nam", "ca-basa", "ca-hoi")
private val proteinIds = setOf("thit-heo", "thit-heo-xay", "thit-bo", "thit-ga", "ca-basa", "ca-hoi", "tom", "trung-ga")
private val kidIds = setOf("trung-ga", "thit-ga", "khoai-tay", "khoai")
private val seaIds = setOf("ca-basa", "ca-hoi", "tom")
private val veggieIds = lightIds - setOf("ca-basa", "ca-hoi")
private val meatIds = setOf("thit-heo", "thit-heo-xay", "thit-bo", "thit-ga")
private val soupOrVeggiePrefixes = listOf("canh-", "rau-")

private fun Recipe.ids() = required.flatMap { it.anyOf }.toSet()

internal fun Recipe.isSoupOrVeggieSide(): Boolean {
    val lowerTitle = title.lowercase()
    return soupOrVeggiePrefixes.any { id.startsWith(it) } ||
        lowerTitle.startsWith("canh ") ||
        lowerTitle.startsWith("rau ")
}

private fun FamilyPreferenceTag.ingredientIds(): Set<String> = when (this) {
    FamilyPreferenceTag.KID_FAVORITE -> kidIds
    FamilyPreferenceTag.SEAFOOD -> seaIds
    FamilyPreferenceTag.VEGGIE_TOFU -> veggieIds
    FamilyPreferenceTag.MEAT -> meatIds
}

fun buildWeeklyMealPlan(
    recipes: List<Recipe>, state: PantryGridState, goal: DietGoal = DietGoal.BALANCED,
    preferences: Set<FamilyPreferenceTag> = emptySet(), swappedOffsets: Map<Int, Int> = emptyMap(),
    tasteProfile: FamilyTasteProfile = FamilyTasteProfile(),
    separateLunchAndDinner: Boolean = false,
): List<PlannedDayMeal> {
    val unique = recipes.distinctBy { it.id }
    if (unique.isEmpty()) return emptyList()
    val tasteFiltered = if (!tasteProfile.isEmpty) {
        unique.filterNot { isAvoidedByTaste(it, tasteProfile) }.ifEmpty { unique }
    } else {
        unique
    }
    val cells = cellsOf(state).associateBy { it.ingredientId }
    val available = cells.values.filter { it.have }.mapTo(HashSet()) { it.ingredientId }
    val urgent = cells.values.filter { it.have && it.daysLeft in 0..2 }.mapTo(HashSet()) { it.ingredientId }
    fun score(recipe: Recipe, day: Int): Int {
        val ids = recipe.ids()
        val pantryScore = recipe.required.count { slot -> slot.anyOf.any { it in urgent } } * 100 +
            if (recipe.required.all { slot -> slot.anyOf.any { it in available } }) 50 else 0
        val goalScore = when (goal) {
            DietGoal.BALANCED -> 10
            DietGoal.QUICK -> if (recipe.minutes != null && recipe.minutes <= 20) 40 else 0
            DietGoal.LIGHT -> if (ids.any { it in lightIds }) 40 else 0
            DietGoal.RICH_PROTEIN -> if (ids.any { it in proteinIds }) 40 else 0
        }
        val preferenceScore = preferences.sumOf { tag ->
            if (ids.any { it in tag.ingredientIds() }) 20 else 0
        }
        return (if (day <= 1) pantryScore else 0) + goalScore + preferenceScore
    }
    fun rankedFrom(pool: List<Recipe>, day: Int, excluded: Set<String>) = pool.withIndex()
        .filter { it.value.id !in excluded }
        .sortedWith(
            compareByDescending<IndexedValue<Recipe>> { score(it.value, day) }
                .thenByDescending { tasteAffinityScore(it.value, tasteProfile) }
                .thenBy { it.index },
        )
        .map { it.value }

    val mainPool = tasteFiltered.filterNot { it.isSoupOrVeggieSide() }.ifEmpty { tasteFiltered }
    val sidePool = tasteFiltered.filter { it.isSoupOrVeggieSide() }
    val hasTwoCourseCatalog = mainPool.size >= 2 && sidePool.isNotEmpty() && mainPool.any { main -> sidePool.any { it.id != main.id } }

    fun slotOffset(day: Int, slot: WeeklyDishSlot): Int =
        (swappedOffsets[day]?.coerceAtLeast(0) ?: 0) +
            (swappedOffsets[weeklyDishSwapKey(day, slot)]?.coerceAtLeast(0) ?: 0)

    fun pickSeries(pool: List<Recipe>): MutableList<Recipe> {
        val picks = mutableListOf<Recipe>()
        repeat(7) { day ->
            val candidates = rankedFrom(pool, day, setOfNotNull(picks.lastOrNull()?.id))
            if (candidates.isEmpty()) return@repeat
            picks += candidates.firstOrNull { c -> picks.none { it.id == c.id } } ?: candidates.first()
        }
        for (day in 0 until picks.size) {
            val offset = slotOffset(day, WeeklyDishSlot.DINNER_MAIN)
            if (offset == 0) continue
            val options = rankedFrom(pool, day, setOfNotNull(picks.getOrNull(day - 1)?.id))
            if (options.isEmpty()) continue
            val start = options.indexOfFirst { it.id == picks[day].id }.coerceAtLeast(0)
            picks[day] = options[(start + offset) % options.size]
            var next = day + 1
            while (next < picks.size && picks[next].id == picks[next - 1].id) {
                val avoid = setOfNotNull(picks[next - 1].id, picks.getOrNull(next + 1)?.id)
                picks[next] = rankedFrom(pool, next, avoid).firstOrNull()
                    ?: rankedFrom(pool, next, setOf(picks[next - 1].id)).firstOrNull()
                    ?: picks[next]
                next++
            }
        }
        return picks
    }

    val mainPicks = pickSeries(if (hasTwoCourseCatalog) mainPool else tasteFiltered)
    val sidePicks = if (hasTwoCourseCatalog) {
        val sides = mutableListOf<Recipe?>()
        repeat(mainPicks.size) { day ->
            val mainId = mainPicks[day].id
            val priorSideId = sides.lastOrNull()?.id
            val candidates = rankedFrom(sidePool, day, setOfNotNull(mainId, priorSideId))
                .ifEmpty { rankedFrom(sidePool, day, setOf(mainId)) }
            if (candidates.isEmpty()) {
                sides += null
            } else {
                val unseen = candidates.filter { c -> sides.none { it?.id == c.id } }.ifEmpty { candidates }
                val offset = slotOffset(day, WeeklyDishSlot.DINNER_SIDE)
                sides += unseen[offset % unseen.size]
            }
        }
        sides
    } else {
        List(mainPicks.size) { null }
    }

    val lunchMainPicks = mutableListOf<Recipe>()
    val lunchSidePicks = mutableListOf<Recipe?>()
    if (separateLunchAndDinner) {
        val lunchPool = if (hasTwoCourseCatalog) mainPool else tasteFiltered
        mainPicks.forEachIndexed { day, dinnerMain ->
            val priorId = lunchMainPicks.lastOrNull()?.id
            val candidates = rankedFrom(lunchPool, day, setOfNotNull(dinnerMain.id, priorId))
                .ifEmpty { rankedFrom(lunchPool, day, setOf(dinnerMain.id)) }
                .ifEmpty { rankedFrom(lunchPool, day, emptySet()) }
            val unseen = candidates.filter { c -> lunchMainPicks.none { it.id == c.id } }.ifEmpty { candidates }
            val offset = slotOffset(day, WeeklyDishSlot.LUNCH_MAIN)
            val lunchMain =unseen[offset % unseen.size]
            lunchMainPicks += lunchMain
            lunchSidePicks += if (hasTwoCourseCatalog) {
                val dinnerSideId = sidePicks.getOrNull(day)?.id
                val sideCandidates = rankedFrom(
                    sidePool, day, setOfNotNull(dinnerSideId, lunchMain.id, dinnerMain.id, lunchSidePicks.lastOrNull()?.id),
                ).ifEmpty { rankedFrom(sidePool, day, setOfNotNull(dinnerSideId, lunchMain.id, dinnerMain.id)) }
                    .ifEmpty { rankedFrom(sidePool, day, setOf(lunchMain.id)) }
                val unseenSides = sideCandidates.filter { c -> lunchSidePicks.none { it?.id == c.id } }.ifEmpty { sideCandidates }
                val sideOffset = slotOffset(day, WeeklyDishSlot.LUNCH_SIDE)
                if (unseenSides.isEmpty()) null else unseenSides[sideOffset % unseenSides.size]
            } else {
                null
            }
        }
    }

    val chosen = mutableListOf<PlannedDayMeal>()
    mainPicks.forEachIndexed { day, selected ->
        val side = sidePicks.getOrNull(day)
        val combinedIds = selected.ids() + (side?.ids() ?: emptySet())
        val reason = when {
            day <= 1 && combinedIds.any { it in urgent } -> "Nên dùng sớm nguyên liệu đang có"
            goal == DietGoal.QUICK && selected.minutes != null && selected.minutes <= 20 -> "Nấu trong khoảng ${selected.minutes} phút"
            goal == DietGoal.LIGHT && combinedIds.any { it in lightIds } -> "Có rau, đậu, nấm hoặc cá"
            goal == DietGoal.RICH_PROTEIN && combinedIds.any { it in proteinIds } -> "Có nguyên liệu giàu đạm"
            preferences.any { tag -> combinedIds.any { it in tag.ingredientIds() } } -> "Hợp với lựa chọn của gia đình"
            side != null -> "Đủ mâm: 1 món mặn + 1 món canh/rau"
            else -> "Gợi ý cân bằng cho bữa cơm gia đình"
        }
        chosen += PlannedDayMeal(
            day, days[day], selected, reason, sideRecipe = side,
            lunchRecipe = lunchMainPicks.getOrNull(day),
            lunchSideRecipe = lunchSidePicks.getOrNull(day),
        )
    }
    return chosen
}

fun buildWeeklyShoppingList(
    plan: List<PlannedDayMeal>,
    state: PantryGridState,
    preferences: Set<FamilyPreferenceTag> = emptySet(),
    includeLunchMealPrep: Boolean = false,
    disabledMeals: List<MealSlotKey> = emptyList(),
    weekStart: LocalDate = state.today.minus(DatePeriod(days = state.today.dayOfWeek.ordinal)),
    servings: Int = DEFAULT_WEEKLY_SERVINGS,
): List<ShoppingListItem> {
    val preferredIds = preferences.flatMapTo(HashSet()) { it.ingredientIds() }
    val counts = linkedMapOf<String, Int>()
    val measuresById = linkedMapOf<String, MutableList<Measure>>()
    val hasSeparateLunchDishes = plan.any { it.lunchRecipe != null }
    val portionMultiplier = if (includeLunchMealPrep && !hasSeparateLunchDishes) 2 else 1
    val safeServings = servings.coerceIn(MIN_WEEKLY_SERVINGS, MAX_WEEKLY_SERVINGS)
    val disabled = disabledMeals.toSet()
    plan.forEach { meal ->
        if (MealSlotKey(weekStart.plus(DatePeriod(days = meal.dayIndex)), meal.mealSlot) in disabled) return@forEach
        meal.dishes.forEach { dish ->
            dish.required.forEach { slot ->
                val selected = slot.anyOf.firstOrNull { state.pantry[it]?.have == true }
                    ?: slot.anyOf.firstOrNull { it in preferredIds }
                    ?: slot.anyOf.first()
                counts[selected] = (counts[selected] ?: 0) + portionMultiplier
                slot.measures[selected]?.let { baseMeasure ->
                    val scaled = scaleMeasure(baseMeasure, dish.servings, safeServings)
                    measuresById.getOrPut(selected) { mutableListOf() } += scaled.copy(
                        amount = scaled.amount * portionMultiplier,
                    )
                }
            }
        }
    }
    val catalog = state.ingredients.associateBy { it.id }
    val order = state.ingredients.mapIndexed { index, ingredient -> ingredient.id to index }.toMap()
    return counts.mapNotNull { (id, count) ->
        catalog[id]?.let { ingredient ->
            val have = state.pantry[id]?.have == true
            val currentQty = if (have) (state.quantities[id] ?: 1) else 0
            val missingQty = (count - currentQty).coerceAtLeast(0)
            ShoppingListItem(
                ingredient = ingredient,
                mealCount = count,
                alreadyInPantry = have,
                availableQuantity = currentQty,
                missingQuantity = missingQty,
                totalMeasures = aggregateMeasures(measuresById[id].orEmpty()),
            )
        }
    }.sortedWith(compareBy<ShoppingListItem> { it.alreadyInPantry && it.missingQuantity == 0 }.thenBy { order[it.ingredient.id] ?: Int.MAX_VALUE })
}

fun shoppingIdsToStock(items: List<ShoppingListItem>, uncheckedIds: Set<String> = emptySet()): List<String> =
    items.filter { (!it.alreadyInPantry || it.missingQuantity > 0) && it.ingredient.id !in uncheckedIds }.map { it.ingredient.id }

fun shoppingQuantitiesToStock(items: List<ShoppingListItem>, uncheckedIds: Set<String> = emptySet()): Map<String, Int> =
    items.filter { (!it.alreadyInPantry || it.missingQuantity > 0) && it.ingredient.id !in uncheckedIds }
        .associate { it.ingredient.id to it.missingQuantity.coerceAtLeast(1) }
