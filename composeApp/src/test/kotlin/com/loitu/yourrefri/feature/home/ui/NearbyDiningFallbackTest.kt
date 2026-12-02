package com.loitu.yourrefri.feature.home.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NearbyDiningFallbackTest {

    // --- shouldShowNearbyDiningCard: all 8 boolean combinations ---

    @Test fun show_emptyPantry_noCookable_weekday() =
        assertTrue(shouldShowNearbyDiningCard(pantryHaveCount = 0, cookableRecipeCount = 0, isWeekend = false))

    @Test fun show_emptyPantry_noCookable_weekend() =
        assertTrue(shouldShowNearbyDiningCard(pantryHaveCount = 0, cookableRecipeCount = 0, isWeekend = true))

    @Test fun show_emptyPantry_hasCookable_weekday() =
        assertTrue(shouldShowNearbyDiningCard(pantryHaveCount = 0, cookableRecipeCount = 2, isWeekend = false))

    @Test fun show_emptyPantry_hasCookable_weekend() =
        assertTrue(shouldShowNearbyDiningCard(pantryHaveCount = 0, cookableRecipeCount = 2, isWeekend = true))

    @Test fun hide_hasPantry_noCookable_weekday() =
        assertFalse(shouldShowNearbyDiningCard(pantryHaveCount = 3, cookableRecipeCount = 0, isWeekend = false))

    @Test fun show_hasPantry_noCookable_weekend() =
        assertTrue(shouldShowNearbyDiningCard(pantryHaveCount = 3, cookableRecipeCount = 0, isWeekend = true))

    @Test fun hide_hasPantry_hasCookable_weekday() =
        assertFalse(shouldShowNearbyDiningCard(pantryHaveCount = 3, cookableRecipeCount = 2, isWeekend = false))

    @Test fun hide_hasPantry_hasCookable_weekend() =
        assertFalse(shouldShowNearbyDiningCard(pantryHaveCount = 3, cookableRecipeCount = 2, isWeekend = true))

    // --- composeNearbyDiningQuery ---

    @Test fun query_emptySelectionIsDefault() =
        assertEquals(DEFAULT_NEARBY_DINING_QUERY, composeNearbyDiningQuery(emptySet()))

    @Test fun query_singleTag() =
        assertEquals("quán đồ chay gần đây", composeNearbyDiningQuery(setOf(DiningFilterTag.VEGETARIAN)))

    @Test fun query_stackedTagsKeepDeclarationOrder() {
        val q = composeNearbyDiningQuery(setOf(DiningFilterTag.KID_FRIENDLY, DiningFilterTag.FAMILY_RICE, DiningFilterTag.BUDGET))
        assertEquals("quán cơm gia đình bình dân có chỗ cho trẻ em gần đây", q)
    }

    // --- shouldShowNearbyDiningEntry ---

    @Test fun entry_emptyPantry() = assertTrue(shouldShowNearbyDiningEntry(0, 3))
    @Test fun entry_noCookable() = assertTrue(shouldShowNearbyDiningEntry(5, 0))
    @Test fun entry_hasBoth() = assertFalse(shouldShowNearbyDiningEntry(5, 2))

    // --- nearbyDiningTitle ---

    @Test fun title_emptyPantry() =
        assertEquals("Tủ chưa kịp mua đồ?", nearbyDiningTitle(0))

    @Test fun title_hasPantry() =
        assertEquals("Cuối tuần bận chưa kịp nấu?", nearbyDiningTitle(5))

    // --- nearbyDiningGeoUri ---

    @Test fun geoUri_startsWithPrefix() =
        assertTrue(nearbyDiningGeoUri().startsWith("geo:0,0?q="))

    @Test fun geoUri_containsEncodedQuery() {
        val uri = nearbyDiningGeoUri("cơm tấm")
        assertTrue(uri.startsWith("geo:0,0?q="))
        assertFalse(uri.contains(" "), "URI không được chứa khoảng trắng thô")
    }

    @Test fun geoUri_blankQueryFallsBackToDefault() {
        val withBlank = nearbyDiningGeoUri("   ")
        val withDefault = nearbyDiningGeoUri(DEFAULT_NEARBY_DINING_QUERY)
        assertEquals(withDefault, withBlank)
    }

    @Test fun geoUri_emptyQueryFallsBackToDefault() {
        val withEmpty = nearbyDiningGeoUri("")
        val withDefault = nearbyDiningGeoUri(DEFAULT_NEARBY_DINING_QUERY)
        assertEquals(withDefault, withEmpty)
    }

    // --- nearbyDiningWebFallbackUri ---

    @Test fun webUri_startsWithMapsPrefix() =
        assertTrue(nearbyDiningWebFallbackUri().startsWith("https://www.google.com/maps/search/?api=1&query="))

    @Test fun webUri_containsEncodedQuery() {
        val uri = nearbyDiningWebFallbackUri("bún bò")
        assertFalse(uri.contains(" "), "URI không được chứa khoảng trắng thô")
    }

    @Test fun webUri_blankQueryFallsBackToDefault() {
        val withBlank = nearbyDiningWebFallbackUri("  ")
        val withDefault = nearbyDiningWebFallbackUri(DEFAULT_NEARBY_DINING_QUERY)
        assertEquals(withDefault, withBlank)
    }

    // --- forbidden words ---

    @Test fun copyAvoidsForbiddenWords() {
        val copy = listOf(
            DEFAULT_NEARBY_DINING_QUERY,
            NEARBY_DINING_SUBTITLE,
            NEARBY_DINING_CTA,
            composeNearbyDiningQuery(DiningFilterTag.entries.toSet()),
            nearbyDiningTitle(0),
            nearbyDiningTitle(1),
        )
        listOf("hết hạn", "lãng phí", "bỏ lỡ", "bạn quên", "điểm", "streak", "so sánh").forEach { word -> // lint-copy: rule
            copy.forEach { text ->
                assertFalse(text.contains(word, ignoreCase = true), "$text chứa từ cấm: $word")
            }
        }
    }

    // U15-03

    @Test fun area_budgetWithArea() =
        assertEquals("quán bình dân tại Cầu Giấy", composeNearbyDiningQuery(setOf(DiningFilterTag.BUDGET), "Cầu Giấy"))

    @Test fun area_emptyTagsWithArea() =
        assertEquals("quán cơm gia đình ngon tại Quận 1", composeNearbyDiningQuery(emptySet(), "Quận 1"))

    @Test fun area_blankKeepsNearby() =
        assertEquals("quán bình dân gần đây", composeNearbyDiningQuery(setOf(DiningFilterTag.BUDGET), "   "))

    @Test fun area_ctaLabel() {
        assertEquals("Tìm quán tại Cầu Giấy", diningSearchCtaLabel("Cầu Giấy"))
        assertEquals("Tìm quán tại Cầu Giấy", diningSearchCtaLabel("  Cầu Giấy  "))
        assertEquals("Tìm quán gần nhà", diningSearchCtaLabel(""))
        assertEquals("Tìm quán gần nhà", diningSearchCtaLabel("   "))
    }

    @Test fun area_normalize() {
        assertEquals("Cầu Giấy", normalizeDiningArea("  Cầu Giấy  "))
        assertEquals("", normalizeDiningArea(""))
        assertEquals(40, normalizeDiningArea("a".repeat(60)).length)
    }

    // U14-01

    @Test fun diningTags_roundTrip() {
        val tags = setOf(DiningFilterTag.BUDGET, DiningFilterTag.FAMILY_RICE)
        assertEquals("FAMILY_RICE,BUDGET", serializeDiningTags(tags))
        assertEquals(tags, parseDiningTags(serializeDiningTags(tags)))
    }

    @Test fun diningTags_parseIgnoresUnknownAndEmpty() {
        assertEquals(setOf(DiningFilterTag.FAMILY_RICE), parseDiningTags("FAMILY_RICE,UNKNOWN_TAG,"))
        assertEquals(emptySet(), parseDiningTags(null))
        assertEquals(emptySet(), parseDiningTags(""))
    }

    @Test fun initialDiningTags_vegetarianAddsToSaved() {
        assertEquals(
            setOf(DiningFilterTag.BUDGET, DiningFilterTag.VEGETARIAN),
            initialDiningTags(setOf(DiningFilterTag.BUDGET), isVegetarianDiet = true),
        )
    }

    @Test fun initialDiningTags_nonVegetarianKeepsSaved() {
        assertEquals(
            setOf(DiningFilterTag.BUDGET),
            initialDiningTags(setOf(DiningFilterTag.BUDGET), isVegetarianDiet = false),
        )
    }
}
