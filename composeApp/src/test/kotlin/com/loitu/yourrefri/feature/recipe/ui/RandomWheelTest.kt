package com.loitu.yourrefri.feature.recipe.ui

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.data.PantryItem
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.recipe.data.Recipe
import com.loitu.yourrefri.feature.recipe.data.Slot
import kotlinx.datetime.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RandomWheelTest {
    private fun recipe(id: String) = Recipe(
        id = id,
        title = id,
        steps = listOf("nấu"),
        required = listOf(Slot(listOf("trứng"))),
    )

    private fun assertHasTail(pool: List<Recipe>, winner: Recipe) {
        val (items, winnerIndex) = wheelReel(pool, winner)
        assertEquals(winner.id, items[winnerIndex].id)
        assertTrue(items.size - 1 - winnerIndex >= 3)
    }

    @Test
    fun oneRecipeWrapsTail() {
        val pool = listOf(recipe("one"))
        assertHasTail(pool, pool.single())
    }

    @Test
    fun twoRecipesWrapAround() {
        val pool = listOf(recipe("one"), recipe("two"))
        assertHasTail(pool, pool.last())
    }

    @Test
    fun fifteenRecipesKeepWinnerAndTail() {
        val pool = (1..15).map { recipe("recipe-$it") }
        assertHasTail(pool, pool[7])
    }

    @Test
    fun lastRecipeNeverLeavesEmptyRightSide() {
        val pool = (1..15).map { recipe("recipe-$it") }
        val (items, winnerIndex) = wheelReel(pool, pool.last())
        assertTrue(items.size - 1 - winnerIndex >= 3)
        assertEquals(pool.last().id, items[winnerIndex].id)
    }

    private val today = LocalDate(2026, 1, 10)
    private val eggState = PantryGridState(
        today = today,
        ingredients = listOf(Ingredient("trung", "Trứng", "fresh", 5), Ingredient("ca", "Cá", "fresh", 5)),
        pantry = mapOf("trung" to PantryItem("trung", true, today)),
    )

    private fun needs(id: String, ingredient: String) =
        Recipe(id = id, title = id, steps = listOf("nấu"), required = listOf(Slot(listOf(ingredient))))

    @Test
    fun spinAgainOnlyDrawsRecipesWithIngredientsOnHand() {
        val recipes = listOf(needs("trung-a", "trung"), needs("trung-b", "trung"), needs("ca-missing", "ca"))
        val seen = (0 until 80).mapTo(mutableSetOf()) {
            spinAgainCookablePick(recipes, eggState, excludeId = null, random = Random(it))!!.recipe.id
        }
        assertEquals(setOf("trung-a", "trung-b"), seen)
    }

    @Test
    fun spinAgainReturnsNullWhenNoRecipeIsCookable() {
        assertNull(spinAgainCookablePick(listOf(needs("ca-missing", "ca")), eggState, excludeId = null))
    }
}
