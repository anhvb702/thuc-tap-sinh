package com.loitu.yourrefri.feature.backup.data

import com.loitu.yourrefri.feature.pantry.data.PANTRY_UNITS
import com.loitu.yourrefri.feature.recipe.data.MealSlot
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BackupCodec {
    const val FORMAT = "yourrefri-backup"
    const val LEGACY_VERSION = 1
    const val VERSION = 2
    private const val MAX_ITEMS = 2_000
    private const val MAX_COOK_LOGS = 10_000
    private const val MAX_WEEKLY_MEALS = 1_000
    private const val MAX_ID_LENGTH = 128

    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    fun encode(snapshot: PantryBackupSnapshot): String {
        validate(snapshot)
        return try {
            json.encodeToString(snapshot)
        } catch (error: SerializationException) {
            throw IllegalArgumentException("Invalid backup snapshot", error)
        }
    }

    fun decode(json: String): PantryBackupSnapshot {
        val snapshot = try {
            this.json.decodeFromString<PantryBackupSnapshot>(json)
        } catch (error: Exception) {
            if (error is IllegalArgumentException) throw error
            throw IllegalArgumentException("Invalid backup JSON", error)
        }
        validate(snapshot)
        return snapshot
    }

    private fun validate(snapshot: PantryBackupSnapshot) {
        require(snapshot.format == FORMAT) { "Unsupported backup format" }
        require(snapshot.version == LEGACY_VERSION || snapshot.version == VERSION) { "Unsupported backup version" }
        if (snapshot.version == LEGACY_VERSION) {
            require(snapshot.weeklyMeals.isEmpty()) { "Version 1 cannot contain weekly meals" }
            require(snapshot.mealToggles.isEmpty()) { "Version 1 cannot contain meal toggles" }
            require(snapshot.weeklySettings == null) { "Version 1 cannot contain weekly settings" }
            require(snapshot.favorites.isEmpty()) { "Version 1 cannot contain favorites" }
            require(snapshot.cookMeals.isEmpty()) { "Version 1 cannot contain cook meals" }
        }
        validateBounds(snapshot)
        snapshot.tasteProfile?.let { profile ->
            require(profile.avoidIngredientIds.all { it.isNotBlank() && ',' !in it }) {
                "Taste profile ingredient ids must be non-empty and contain no commas"
            }
        }

        validateUniqueIds("pantry", snapshot.pantry.map { it.ingredientId })
        snapshot.pantry.forEach { LocalDate.parse(it.markedAt) }

        validateUniqueIds("shelfOverrides", snapshot.shelfOverrides.map { it.ingredientId })
        snapshot.shelfOverrides.forEach { require(it.shelfDays >= 0) { "shelfDays must be non-negative" } }

        validateUniqueIds("quantities", snapshot.quantities.map { it.ingredientId })
        snapshot.quantities.forEach { require(it.quantity > 1) { "quantity must be greater than one" } }

        snapshot.units.forEach { require(it.ingredientId.isNotBlank()) { "units id must not be blank" } }
        validateUniqueIds("units", snapshot.units.map { it.ingredientId })
        snapshot.units.forEach { require(it.unit in PANTRY_UNITS) { "Unsupported pantry unit" } }

        validateUniqueIds("cookLogs", snapshot.cookLogs.map { it.id.toString() })
        snapshot.cookLogs.forEach { log ->
            require(log.id > 0) { "Cook log id must be positive" }
            require(log.recipeId.isNotEmpty()) { "recipeId must not be empty" }
            LocalDate.parse(log.cookedOn)
            require(log.savedIngredientIds.all { it.isNotEmpty() && ',' !in it }) {
                "Saved ingredient ids must be non-empty and contain no commas"
            }
        }

        val cookLogIds = snapshot.cookLogs.mapTo(HashSet()) { it.id }
        validateUniqueIds("cookMeals", snapshot.cookMeals.map { it.cookLogId.toString() })
        snapshot.cookMeals.forEach { meal ->
            require(meal.cookLogId in cookLogIds) { "Cook meal must belong to a cook log" }
            require(meal.meal == MealSlot.LUNCH.name || meal.meal == MealSlot.DINNER.name) { "Unsupported meal slot" }
        }

        validateUniqueIds("favorites", snapshot.favorites.map { it.recipeId })
        snapshot.favorites.forEach {
            require(it.recipeId.isNotBlank()) { "Favorite recipe id must not be blank" }
            require(it.createdAtEpochMs >= 0) { "Favorite createdAt must be non-negative" }
        }

        val toggleKeys = HashSet<Pair<String, String>>()
        snapshot.mealToggles.forEach { toggle ->
            LocalDate.parse(toggle.day)
            require(toggle.mealSlot == MealSlot.LUNCH.name || toggle.mealSlot == MealSlot.DINNER.name) { "Unsupported meal slot" }
            require(toggleKeys.add(toggle.day to toggle.mealSlot)) { "Meal toggle day and slot must be unique" }
        }

        val weeklyKeys = HashSet<Pair<String, String>>()
        snapshot.weeklyMeals.forEach { meal ->
            LocalDate.parse(meal.day)
            require(meal.meal == MealSlot.LUNCH.name || meal.meal == MealSlot.DINNER.name) { "Unsupported meal slot" }
            require(meal.recipeId.isNotBlank()) { "Weekly recipe id must not be blank" }
            require(meal.portions >= 1) { "Weekly portions must be positive" }
            require(weeklyKeys.add(meal.day to meal.meal)) { "Weekly day and meal must be unique" }
        }

        snapshot.weeklySettings?.let { settings ->
            LocalDate.parse(settings.weekStart)
            require(settings.goalId.isNotBlank()) { "Weekly goal id must not be blank" }
            validateUniqueIds("weekly preferences", settings.preferenceIds)
            validateUniqueIds("weekly unchecked ids", settings.uncheckedIds)
            val swapDays = HashSet<Int>()
            settings.swappedOffsets.forEach { swap ->
                require(swap.dayIndex in 0..6) { "Weekly swap day must be between 0 and 6" }
                require(swap.offset >= 0) { "Weekly swap offset must be non-negative" }
                require(swapDays.add(swap.dayIndex)) { "Weekly swap day must be unique" }
            }
        }
    }

    private fun validateBounds(snapshot: PantryBackupSnapshot) {
        fun <T> cap(name: String, list: List<T>, max: Int) =
            require(list.size <= max) { "Backup $name has too many entries" }
        cap("pantry", snapshot.pantry, MAX_ITEMS)
        cap("shelfOverrides", snapshot.shelfOverrides, MAX_ITEMS)
        cap("quantities", snapshot.quantities, MAX_ITEMS)
        cap("units", snapshot.units, MAX_ITEMS)
        cap("favorites", snapshot.favorites, MAX_ITEMS)
        cap("cookLogs", snapshot.cookLogs, MAX_COOK_LOGS)
        cap("cookMeals", snapshot.cookMeals, MAX_COOK_LOGS)
        cap("weeklyMeals", snapshot.weeklyMeals, MAX_WEEKLY_MEALS)
        cap("mealToggles", snapshot.mealToggles, MAX_WEEKLY_MEALS)
        snapshot.tasteProfile?.let { cap("avoidIngredientIds", it.avoidIngredientIds.toList(), MAX_ITEMS) }
        snapshot.weeklySettings?.let {
            cap("weekly preferences", it.preferenceIds, MAX_ITEMS)
            cap("weekly unchecked ids", it.uncheckedIds, MAX_ITEMS)
        }

        val ids = sequence {
            snapshot.pantry.forEach { yield(it.ingredientId) }
            snapshot.shelfOverrides.forEach { yield(it.ingredientId) }
            snapshot.quantities.forEach { yield(it.ingredientId) }
            snapshot.units.forEach { yield(it.ingredientId) }
            snapshot.favorites.forEach { yield(it.recipeId) }
            snapshot.weeklyMeals.forEach { yield(it.recipeId) }
            snapshot.cookLogs.forEach { log ->
                yield(log.recipeId)
                yieldAll(log.savedIngredientIds)
            }
            snapshot.tasteProfile?.avoidIngredientIds?.forEach { yield(it) }
            snapshot.weeklySettings?.let {
                yield(it.goalId)
                yieldAll(it.preferenceIds)
                yieldAll(it.uncheckedIds)
            }
        }
        require(ids.all { it.length <= MAX_ID_LENGTH }) { "Backup id is too long" }
    }

    private fun validateUniqueIds(table: String, ids: List<String>) {
        val seen = HashSet<String>()
        ids.forEach { id ->
            require(id.isNotEmpty()) { "$table id must not be empty" }
            require(seen.add(id)) { "$table id must be unique" }
        }
    }
}
