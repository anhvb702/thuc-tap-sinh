package com.loitu.yourrefri.feature.home.ui

import com.loitu.yourrefri.feature.home.data.ResolvedDiningLocation
import com.loitu.yourrefri.feature.home.data.buildDiningWorkerRequestBody
import com.loitu.yourrefri.feature.home.data.fallbackCityHint
import com.loitu.yourrefri.feature.home.data.parseDiningWorkerJson
import com.loitu.yourrefri.feature.home.data.resolveDiningLocation
import com.loitu.yourrefri.feature.home.domain.model.RecommendedPlace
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

    @Test fun smartDiningCtaIsHonestLabel() =
        assertEquals("Gợi ý quán gần đây", SMART_DINING_CTA)

    @Test fun copyAvoidsForbiddenWords() {
        val copy = listOf(
            DEFAULT_NEARBY_DINING_QUERY,
            NEARBY_DINING_SUBTITLE,
            NEARBY_DINING_CTA,
            SMART_DINING_CTA,
            SMART_DINING_LOADING,
            SMART_DINING_EMPTY,
            SMART_DINING_ERROR,
            SMART_DINING_OPEN_MAPS,
            SMART_DINING_FALLBACK_MAPS,
            composeNearbyDiningQuery(DiningFilterTag.entries.toSet()),
            nearbyDiningTitle(0),
            nearbyDiningTitle(1),
        )
        val forbidden = listOf(
            "hết hạn", "lãng phí", "bỏ lỡ", "bạn quên", "điểm", "streak", "so sánh", // lint-copy: rule
            "chuỗi ngày liên tiếp", "xếp hạng", "so với người khác", "đáng xấu hổ", // lint-copy: rule
        )
        forbidden.forEach { word ->
            copy.forEach { text ->
                assertFalse(text.contains(word, ignoreCase = true), "$text chứa từ cấm: $word")
            }
        }
    }

    @Test fun workerRequestContainsCoordinatesAndFilters() {
        // Kiểm chuỗi chính xác: composeApp không có kotlinx.serialization trên classpath test.
        assertEquals(
            """{"lat":21.02626,"lng":105.843304,"filters":["cơm gia đình","bình dân"]}""",
            buildDiningWorkerRequestBody(21.02626, 105.843304, listOf("cơm gia đình", "bình dân")),
        )
    }

    @Test fun workerResponseMapsAllThreePlaces() {
        val response = """
            {"places":[
              {"name":"Quán Ngon","lat":21.02626,"lng":105.843304,"distanceM":1158,"address":"18 Phan Bội Châu","tag":"Cơm gia đình"},
              {"name":"Phở Nhà","lat":21.03,"lng":105.84,"distanceM":460,"address":"2 Lý Thường Kiệt","tag":"Phở / Bún"},
              {"name":"Bếp Chay","lat":21.02,"lng":105.85,"distanceM":810,"address":"","tag":"Đồ chay"}
            ]}
        """.trimIndent()
        assertEquals(
            listOf(
                RecommendedPlace("Quán Ngon", 21.02626, 105.843304, 1158, "18 Phan Bội Châu", "Cơm gia đình"),
                RecommendedPlace("Phở Nhà", 21.03, 105.84, 460, "2 Lý Thường Kiệt", "Phở / Bún"),
                RecommendedPlace("Bếp Chay", 21.02, 105.85, 810, "", "Đồ chay"),
            ),
            parseDiningWorkerJson(response),
        )
    }

    @Test fun workerResponseReturnsEmptyForInvalidOrEmptyJson() {
        for (raw in listOf("", "   ", "{invalid", "{}", """{"places":[]}""")) {
            assertEquals(emptyList(), parseDiningWorkerJson(raw), raw)
        }
    }

    @Test fun workerResponseKeepsOnlyTheFirstThreePlaces() {
        val places = (1..5).joinToString(",") { """{"name":"Quán $it","lat":21,"lng":105}""" }
        assertEquals(
            listOf("Quán 1", "Quán 2", "Quán 3"),
            parseDiningWorkerJson("""{"places":[$places]}""").map { it.name },
        )
    }

    @Test fun workerResponseDropsInvalidCoordinates() {
        val response = """
            {"places":[
              {"name":"Sai vĩ độ","lat":99,"lng":105},
              {"name":"Sai kinh độ","lat":21,"lng":181},
              {"name":"Thiếu tọa độ","lng":105},
              {"name":"Quán Ngon","lat":21,"lng":105}
            ]}
        """.trimIndent()
        assertEquals(listOf("Quán Ngon"), parseDiningWorkerJson(response).map { it.name })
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

    // U17-02

    @Test fun craving_normalizeTrimsAndCaps() {
        assertEquals("bún chả không cay", normalizeDiningCraving("  bún chả không cay  "))
        assertEquals(40, normalizeDiningCraving("a".repeat(60)).length)
    }

    @Test fun craving_workerFiltersCravingFirstThenChips() =
        assertEquals(listOf("bún chả", "bình dân"), buildDiningWorkerFilters(setOf(DiningFilterTag.BUDGET), "bún chả"))

    @Test fun craving_workerFiltersCravingOnly() =
        assertEquals(listOf("lẩu nấm cho bé"), buildDiningWorkerFilters(emptySet(), "lẩu nấm cho bé"))

    @Test fun craving_workerFiltersBothBlankIsEmpty() =
        assertEquals(emptyList(), buildDiningWorkerFilters(emptySet(), "   "))

    @Test fun craving_workerFiltersCappedAtEightWithCraving() {
        val filters = buildDiningWorkerFilters(DiningFilterTag.entries.toSet(), "bún chả")
        assertEquals(8, filters.size)
        assertEquals("bún chả", filters.first())
    }

    @Test fun craving_mapsQueryWithCravingAndArea() =
        assertEquals(
            "quán bún chả bình dân tại Gia Lâm",
            composeNearbyDiningQuery(setOf(DiningFilterTag.BUDGET), "Gia Lâm", "bún chả"),
        )

    @Test fun craving_mapsQueryCravingOnlyIsNearby() =
        assertEquals(
            "quán bún chả bình dân gần đây",
            composeNearbyDiningQuery(setOf(DiningFilterTag.BUDGET), "", "bún chả"),
        )

    @Test fun craving_placeholderAvoidsForbiddenWords() {
        val forbidden = listOf(
            "hết hạn", "lãng phí", "bỏ lỡ", "bạn quên", "điểm", "streak", "so sánh", // lint-copy: rule
            "chuỗi ngày liên tiếp", "xếp hạng", "so với người khác", "đáng xấu hổ", // lint-copy: rule
        )
        forbidden.forEach { word ->
            assertFalse(
                DINING_CRAVING_PLACEHOLDER.contains(word, ignoreCase = true),
                "${DINING_CRAVING_PLACEHOLDER} chứa từ cấm: $word",
            )
        }
    }

    // U16-04

    @Test fun location_validDeviceCoordsUsed() =
        assertEquals(
            ResolvedDiningLocation(21.03, 105.80, usedFallbackCity = false),
            resolveDiningLocation(21.03 to 105.80, 21.0285, 105.8542),
        )

    @Test fun location_nullDeviceCoordsFallsBackToCity() =
        assertEquals(
            ResolvedDiningLocation(21.0285, 105.8542, usedFallbackCity = true),
            resolveDiningLocation(null, 21.0285, 105.8542),
        )

    @Test fun location_invalidDeviceCoordsFallsBackToCity() =
        assertEquals(
            ResolvedDiningLocation(21.0285, 105.8542, usedFallbackCity = true),
            resolveDiningLocation(99.0 to 105.0, 21.0285, 105.8542),
        )

    @Test fun cityHint_deviceLocationHasNoHint() =
        assertEquals(null, fallbackCityHint(false, "Hà Nội"))

    @Test fun cityHint_fallbackShowsCityName() =
        assertEquals("Đang tìm quanh trung tâm Hà Nội", fallbackCityHint(true, "Hà Nội"))

    @Test fun cityHint_blankCityHasNoHint() =
        assertEquals(null, fallbackCityHint(true, "   "))

    @Test fun cityHint_copyAvoidsForbiddenWords() {
        val copy = listOfNotNull(fallbackCityHint(true, "Hà Nội"), fallbackCityHint(true, "TP.HCM"))
        val forbidden = listOf(
            "hết hạn", "lãng phí", "bỏ lỡ", "bạn quên", "điểm", "streak", "so sánh", // lint-copy: rule
            "chuỗi ngày liên tiếp", "xếp hạng", "so với người khác", "đáng xấu hổ", // lint-copy: rule
        )
        forbidden.forEach { word ->
            copy.forEach { text ->
                assertFalse(text.contains(word, ignoreCase = true), "$text chứa từ cấm: $word")
            }
        }
    }
}
