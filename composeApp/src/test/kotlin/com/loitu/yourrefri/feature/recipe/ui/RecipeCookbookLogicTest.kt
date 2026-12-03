package com.loitu.yourrefri.feature.recipe.ui

import com.loitu.yourrefri.feature.pantry.data.PantryItem
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.recipe.data.Recipe
import com.loitu.yourrefri.feature.recipe.data.Slot
import java.io.File
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeCookbookLogicTest {
    private val today = LocalDate(2026, 11, 23)
    private val pantry = PantryGridState(
        today = today,
        pantry = mapOf(
            "hanh-tay" to PantryItem("hanh-tay", true, today),
            "toi" to PantryItem("toi", false, today),
        ),
    )
    private val quick = recipe("quick", "Đậu phụ xào hành", 15)
    private val missing = recipe("missing", "Canh cà chua", 16, required = listOf(Slot(listOf("toi"))))
    private val untimed = recipe("untimed", "Trứng xào hành", null)
    private val unlocked = recipe("unlocked", "Cá hồi sốt chanh", 20, mystery = true)
    private val locked = recipe("locked", "Bò lúc lắc", 10, mystery = true)
    private val entries get() = buildCookbookEntries(listOf(locked, quick, missing, untimed, unlocked), pantry, setOf(unlocked.id))

    @Test
    fun countsMissingRequiredSlotsUsingAvailableAlternativesAndIgnoringOptionalSlots() {
        val mixed = quick.copy(required = listOf(quick.required.single(), Slot(listOf("toi", "gung")), Slot(listOf("ca-chua"))))
        assertEquals(
            listOf(CookbookEntry(quick, true, true, 0), CookbookEntry(mixed, true, false, 2)),
            buildCookbookEntries(listOf(quick, mixed), pantry, emptySet()),
        )
    }

    @Test
    fun lockedMysteryRecipesAreHiddenFromTheDefaultListAndSearch() {
        assertEquals(listOf(false, true), entries.filter { it.recipe.isMystery }.map { it.unlocked })
        assertEquals(listOf(quick, untimed, unlocked, missing), filtered())
        assertEquals(emptyList(), filtered(query = "bo luc lac"))
        assertEquals(emptyList(), filtered(query = "mon bi mat"))
    }

    @Test
    fun newlyUnlockedMysteryRecipeAppearsInTheListAndMatchesItsRealTitle() {
        val afterUnlock = buildCookbookEntries(listOf(locked, unlocked), pantry, setOf(locked.id, unlocked.id))
        assertEquals(listOf(locked, unlocked), filtered(source = afterUnlock))
        assertEquals(listOf(locked), filtered(query = "bo luc lac", source = afterUnlock))
    }

    @Test
    fun durationGroupsIncludeTheirUpperBoundAndPutUnknownMinutesInLong() {
        assertEquals(CookbookDurationGroup.QUICK, cookbookDurationOf(15))
        assertEquals(CookbookDurationGroup.MEDIUM, cookbookDurationOf(16))
        assertEquals(CookbookDurationGroup.MEDIUM, cookbookDurationOf(30))
        assertEquals(CookbookDurationGroup.LONG, cookbookDurationOf(31))
        assertEquals(CookbookDurationGroup.LONG, cookbookDurationOf(null))
    }

    @Test
    fun togglingADurationRemovesOrAddsOnlyThatGroup() {
        val quickAndLong = setOf(CookbookDurationGroup.QUICK, CookbookDurationGroup.LONG)
        val longOnly = setOf(CookbookDurationGroup.LONG)
        assertEquals(longOnly, toggleCookbookDuration(quickAndLong, CookbookDurationGroup.QUICK))
        assertEquals(quickAndLong, toggleCookbookDuration(longOnly, CookbookDurationGroup.QUICK))
    }

    @Test
    fun presenceSwitchLabelsReflectBothStates() {
        assertEquals("Đủ nguyên liệu nấu ngay", cookbookPresenceSwitchLabel(true))
        assertEquals("Tất cả món ăn", cookbookPresenceSwitchLabel(false))
    }

    @Test
    fun canCookOnlyAndFavoriteOnlyWorkIndependentlyAndCombined() {
        assertEquals(listOf(quick, untimed, unlocked), filtered(CookbookFilters(canCookOnly = true)))
        assertEquals(listOf(unlocked, missing), filtered(CookbookFilters(favoriteOnly = true)))
        assertEquals(listOf(unlocked), filtered(CookbookFilters(canCookOnly = true, favoriteOnly = true)))
    }

    @Test
    fun selectedDurationsMatchTheUnionOfZeroOneTwoOrThreeGroups() {
        val quickOnly = setOf(CookbookDurationGroup.QUICK)
        val mediumOnly = setOf(CookbookDurationGroup.MEDIUM)
        val quickAndLong = quickOnly + CookbookDurationGroup.LONG
        assertEquals(emptyList(), filtered(CookbookFilters(selectedDurations = emptySet())))
        assertEquals(listOf(quick), filtered(CookbookFilters(selectedDurations = quickOnly)))
        assertEquals(listOf(unlocked, missing), filtered(CookbookFilters(selectedDurations = mediumOnly)))
        assertEquals(listOf(quick, untimed), filtered(CookbookFilters(selectedDurations = quickAndLong)))
        assertEquals(
            listOf(quick, untimed, unlocked, missing),
            filtered(CookbookFilters(selectedDurations = ALL_COOKBOOK_DURATIONS)),
        )
    }

    @Test
    fun sortsFilteredRecipesByMissingCountAscendingPreservingOrderOnTies() {
        val twoMissing = CookbookEntry(recipe("m2", "Gà rán", 25), unlocked = true, canCookNow = false, missingCount = 2)
        val readyFirst = CookbookEntry(recipe("r1", "Gà luộc", 15), unlocked = true, canCookNow = true, missingCount = 0)
        val oneMissing = CookbookEntry(recipe("m1", "Gà kho", 20), unlocked = true, canCookNow = false, missingCount = 1)
        val readySecond = CookbookEntry(recipe("r2", "Gà hấp", 35), unlocked = true, canCookNow = true, missingCount = 0)
        val customEntries = listOf(twoMissing, readyFirst, oneMissing, readySecond)
        assertEquals(
            listOf("r1", "r2", "m1", "m2"),
            filterCookbookEntries(customEntries, emptySet(), CookbookFilters(), "").map { it.recipe.id },
        )
        assertEquals(
            listOf("r1", "m1", "m2"),
            filterCookbookEntries(
                customEntries,
                emptySet(),
                CookbookFilters(selectedDurations = setOf(CookbookDurationGroup.QUICK, CookbookDurationGroup.MEDIUM)),
                "ga",
            ).map { it.recipe.id },
        )
    }

    @Test
    fun durationBitmaskRoundTripsEverySubsetAndIgnoresUnknownBits() {
        val subsets = listOf(
            emptySet(),
            setOf(CookbookDurationGroup.QUICK),
            setOf(CookbookDurationGroup.MEDIUM, CookbookDurationGroup.LONG),
            ALL_COOKBOOK_DURATIONS,
        )
        subsets.forEach { subset ->
            assertEquals(subset, subset.toDurationMask().toCookbookDurations(), subset.toString())
        }
        assertEquals(setOf(CookbookDurationGroup.QUICK), (1 or (1 shl 9)).toCookbookDurations())
    }

    @Test
    fun combinedFiltersRequireIngredientsFavoriteDurationAndNormalizedTitle() {
        val noIngredients = missing.copy(title = "Cá kho cà chua")
        val notFavorite = quick.copy(title = "Cá kho hành")
        val wrongDuration = untimed.copy(title = "Cá cơm kho")
        val wrongTitle = recipe("wrong-title", "Thịt kho trứng", 20)
        val matching = unlocked.copy(title = "Cá hồi kho")
        val lockedMatch = locked.copy(title = "Cá bống kho")
        val source = buildCookbookEntries(
            listOf(noIngredients, notFavorite, wrongDuration, wrongTitle, matching, lockedMatch),
            pantry,
            setOf(matching.id),
        )
        val favorites = setOf(noIngredients.id, wrongDuration.id, wrongTitle.id, matching.id, lockedMatch.id)
        val filters = CookbookFilters(
            canCookOnly = true,
            favoriteOnly = true,
            selectedDurations = setOf(CookbookDurationGroup.QUICK, CookbookDurationGroup.MEDIUM),
        )
        assertEquals(listOf(matching), filtered(filters, "  CA   KHO ", source, favorites))
    }

    @Test
    fun resetDurationsKeepsSwitchesAndResetAllRestoresDefaults() {
        val filters = CookbookFilters(canCookOnly = true, favoriteOnly = true, selectedDurations = emptySet())
        assertEquals(CookbookFilters(canCookOnly = true, favoriteOnly = true), filters.resetDurations())
        assertEquals(CookbookFilters(), filters.resetAll())
    }

    @Test
    fun cookbookWeeklyShortcutAndRandomWheelPoolRespectReadyOnlyToggle() {
        assertEquals("Thực đơn", COOKBOOK_WEEKLY_SHORTCUT_LABEL)
        assertEquals("Mở thực đơn tuần", COOKBOOK_WEEKLY_SHORTCUT_DESC)
        assertEquals("Chỉ quay từ đồ đang có", RANDOM_WHEEL_READY_ONLY_LABEL)
        val cookable = listOf(quick)
        val all = listOf(quick, missing)
        assertEquals(cookable, randomWheelPool(cookable, all, onlyReadyIngredients = true))
        assertEquals(all, randomWheelPool(cookable, all, onlyReadyIngredients = false))
        assertEquals(emptyList(), randomWheelPool(emptyList(), all, onlyReadyIngredients = true))
    }

    @Test
    fun cookbookTitleIsMonAn() {
        assertEquals("Món ăn", COOKBOOK_SCREEN_TITLE)
    }

    @Test
    fun favoriteTogglePreservesDurationAndIngredientFiltersInBothDirections() {
        val current = CookbookFilters(canCookOnly = true, selectedDurations = setOf(CookbookDurationGroup.MEDIUM))
        val enabled = toggleCookbookFavoriteOnly(current)
        assertEquals(current.copy(favoriteOnly = true), enabled)
        assertEquals(current, toggleCookbookFavoriteOnly(enabled))
    }

    @Test
    fun durationPresetsReplaceTheSelectionAndPreserveBothSwitches() {
        val current = CookbookFilters(canCookOnly = true, favoriteOnly = true)
        for (group in CookbookDurationGroup.entries) {
            assertEquals(
                current.copy(selectedDurations = setOf(group)),
                selectCookbookDurationPreset(current, group),
            )
        }
        val quickOnly = current.copy(selectedDurations = setOf(CookbookDurationGroup.QUICK))
        assertEquals(current, selectCookbookDurationPreset(quickOnly, null))
        val switchesOff = CookbookFilters()
        val mediumOnly = switchesOff.copy(selectedDurations = setOf(CookbookDurationGroup.MEDIUM))
        assertEquals(mediumOnly, selectCookbookDurationPreset(switchesOff, CookbookDurationGroup.MEDIUM))
    }

    @Test
    fun activeDurationPresetRequiresExactlyOneGroupRegardlessOfFavorites() {
        val current = CookbookFilters(canCookOnly = true, favoriteOnly = true)
        for (group in CookbookDurationGroup.entries) {
            assertEquals(group, activeCookbookDurationPreset(current.copy(selectedDurations = setOf(group))))
        }
        assertNull(activeCookbookDurationPreset(current))
        assertNull(activeCookbookDurationPreset(current.copy(selectedDurations = emptySet())))
        val twoGroups = setOf(CookbookDurationGroup.QUICK, CookbookDurationGroup.MEDIUM)
        assertNull(activeCookbookDurationPreset(current.copy(selectedDurations = twoGroups)))
    }

    @Test
    fun durationPresetLabelsDescribeEachCookingTime() {
        assertEquals("Tất cả thời gian", cookbookDurationPresetLabel(null))
        assertEquals("Nấu nhanh · ≤15 phút", cookbookDurationPresetLabel(CookbookDurationGroup.QUICK))
        assertEquals("Nấu vừa · 16–30 phút", cookbookDurationPresetLabel(CookbookDurationGroup.MEDIUM))
        assertEquals("Nấu cầu kỳ · >30 phút", cookbookDurationPresetLabel(CookbookDurationGroup.LONG))
    }

    @Test
    fun durationBadgeLabelsFitShortCookingTimePills() {
        assertEquals("≤15p", cookbookDurationBadgeLabel(CookbookDurationGroup.QUICK))
        assertEquals("16–30p", cookbookDurationBadgeLabel(CookbookDurationGroup.MEDIUM))
        assertEquals(">30p", cookbookDurationBadgeLabel(CookbookDurationGroup.LONG))
    }

    @Test
    fun quickFavoritesRequireBothFiltersRegardlessOfSelectionOrder() {
        val otherQuick = recipe("other-quick", "Rau luộc", 12)
        val source = entries + CookbookEntry(otherQuick, unlocked = true, canCookNow = true, missingCount = 0)
        val favorites = setOf(quick.id, unlocked.id)
        val favoritesFirst = selectCookbookDurationPreset(
            toggleCookbookFavoriteOnly(CookbookFilters()),
            CookbookDurationGroup.QUICK,
        )
        val durationFirst = toggleCookbookFavoriteOnly(
            selectCookbookDurationPreset(CookbookFilters(), CookbookDurationGroup.QUICK),
        )
        assertEquals(favoritesFirst, durationFirst)
        assertEquals(listOf(quick), filtered(favoritesFirst, source = source, favoriteIds = favorites))
        val favoritesCleared = toggleCookbookFavoriteOnly(favoritesFirst)
        val durationCleared = selectCookbookDurationPreset(favoritesFirst, null)
        assertEquals(listOf(quick, otherQuick), filtered(favoritesCleared, source = source, favoriteIds = favorites))
        assertEquals(listOf(quick, unlocked), filtered(durationCleared, source = source, favoriteIds = favorites))
    }

    @Test
    fun recipeScreenOmitsDuplicateWeeklyNavigation() {
        val path = "src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/RecipeScreen.kt"
        val source = listOf(File(path), File("composeApp", path)).first { it.isFile }.readText()
        assertFalse(Regex("""\bRecipeTabChips\s*\(""").containsMatchIn(source))

        val cookbookCall = assertNotNull(
            Regex("""^([ \t]*)RecipeCookbook\s*\(([\s\S]*?)^\1\)""", RegexOption.MULTILINE).find(source),
            "RecipeScreen should render the cookbook",
        )
        val arguments = cookbookCall.groupValues[2]
        assertFalse(Regex("""\bRecipeScreenMode\s*\.\s*WEEKLY\b""").containsMatchIn(arguments))
    }

    @Test
    fun cookbookFloatsRewardFabAtBottomEnd() {
        val source = readRecipeUiSource("components/RecipeCookbook.kt")
        assertTrue(
            Regex("""\.\s*align\s*\(\s*Alignment\s*\.\s*BottomEnd\s*\)""").containsMatchIn(source),
            "Mystery reward FAB should float at BottomEnd above the navigation bar",
        )
        assertFalse(source.contains("FavoriteFilterFab"), "The header heart replaces the floating button")
    }

    @Test
    fun handsFreeBackButtonHasSurfaceColorsAndBorder() {
        val source = readRecipeUiSource("HandsFreeCookScreen.kt")
        val backButton = assertNotNull(
            Regex(
                """^([ \t]*)Button\s*\((.*?)^\1\)\s*\{\s*Text\s*\(\s*HandsFreeCopy\.BACK\b""",
                setOf(RegexOption.MULTILINE, RegexOption.DOT_MATCHES_ALL),
            ).find(source),
            "Hands-free cooking should render a Back button",
        )
        val arguments = backButton.groupValues[2]
        assertTrue(Regex("""\bcontainerColor\s*=\s*colors\.surface\b""").containsMatchIn(arguments))
        assertTrue(Regex("""\bcontentColor\s*=\s*colors\.text\b""").containsMatchIn(arguments))
        assertTrue(Regex("""\bborder\s*=\s*BorderStroke\(\s*1\.5\.dp,\s*colors\.line\s*,?\s*\)""").containsMatchIn(arguments))
    }

    private fun readRecipeUiSource(fileName: String): String {
        val path = "src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/$fileName"
        return listOf(File(path), File("composeApp", path)).first { it.isFile }.readText()
    }

    private fun filtered(
        filters: CookbookFilters = CookbookFilters(),
        query: String = "",
        source: List<CookbookEntry> = entries,
        favoriteIds: Set<String> = setOf(locked.id, missing.id, unlocked.id),
    ) = filterCookbookEntries(source, favoriteIds, filters, query).map { it.recipe }

    private fun recipe(
        id: String,
        title: String,
        minutes: Int?,
        mystery: Boolean = false,
        required: List<Slot> = listOf(Slot(listOf("toi", "hanh-tay"))),
    ) = Recipe(
        id = id, title = title, steps = listOf("Nấu chín."), required = required,
        optional = listOf(Slot(listOf("nuoc-mam"))), minutes = minutes, isMystery = mystery,
    )
}
