package com.loitu.yourrefri.reminder

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderPictureTest {
    private val recipesJson: String = File("src/main/assets/recipes.json").readText()

    // Khớp "id": "x" bất kể khoảng trắng hay định dạng JSON.
    private fun hasRecipeId(id: String): Boolean =
        Regex(""""id"\s*:\s*"${Regex.escape(id)}"""").containsMatchIn(recipesJson)

    @Test
    fun everyPictureMapsToARealRecipeId() {
        for (entry in ReminderPicture.ENTRIES) {
            assertTrue(hasRecipeId(entry.recipeId), "công thức không tồn tại: ${entry.recipeId}")
            assertTrue(entry.assetPath.startsWith("notify/") && entry.assetPath.endsWith(".webp"), entry.assetPath)
            assertTrue(File("src/main/assets/${entry.assetPath}").exists(), "thiếu ảnh ${entry.assetPath}")
        }
    }

    @Test
    fun pictureRotatesEveryDayAndRepeatsAfterAllDishes() {
        val size = ReminderPicture.ENTRIES.size
        val picks = (1..size).map { ReminderPicture.assetFor(it) }
        assertEquals(size, picks.toSet().size)
        assertEquals(ReminderPicture.assetFor(1), ReminderPicture.assetFor(1 + size))
    }

    @Test
    fun pictureForDayIsAlwaysOneOfTheEntries() {
        for (day in 1..366) {
            assertTrue(ReminderPicture.ENTRIES.any { it.assetPath == ReminderPicture.assetFor(day) }, "ngày $day")
        }
    }

    @Test
    fun entryForDayGivesRecipeAndPictureOfTheSameDish() {
        for (day in 1..366) {
            val entry = ReminderPicture.entryFor(day)
            assertEquals(ReminderPicture.assetFor(day), entry.assetPath)
            assertTrue(hasRecipeId(entry.recipeId), "ngày $day")
        }
    }
}
