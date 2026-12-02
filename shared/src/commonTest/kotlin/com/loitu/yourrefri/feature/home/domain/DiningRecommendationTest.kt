package com.loitu.yourrefri.feature.home.domain

import com.loitu.yourrefri.feature.home.domain.model.MAX_RECOMMENDED_PLACES
import com.loitu.yourrefri.feature.home.domain.model.RecommendedPlace
import com.loitu.yourrefri.feature.home.domain.model.formatDistanceVi
import com.loitu.yourrefri.feature.home.domain.model.isValidCoordinate
import com.loitu.yourrefri.feature.home.domain.model.percentEncodeUtf8
import com.loitu.yourrefri.feature.home.domain.model.placePinGeoUri
import com.loitu.yourrefri.feature.home.domain.model.placePinWebFallbackUri
import com.loitu.yourrefri.feature.home.domain.model.sanitizeRecommendedPlaces
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DiningRecommendationTest {

    private fun place(
        name: String = "Quán Ngon",
        lat: Double = 21.02626,
        lng: Double = 105.843304,
        distanceM: Int = 1158,
        address: String = "18 Phan Bội Châu",
        tag: String = "Cơm gia đình",
    ) = RecommendedPlace(name, lat, lng, distanceM, address, tag)

    // ---- formatDistanceVi ----

    @Test
    fun formatDistance_underOneKm_showsMeters() {
        assertEquals("450 m", formatDistanceVi(450))
        assertEquals("999 m", formatDistanceVi(999))
        assertEquals("101 m", formatDistanceVi(101))
    }

    @Test
    fun formatDistance_zeroAndNegative_clampToZeroMeters() {
        assertEquals("0 m", formatDistanceVi(0))
        assertEquals("0 m", formatDistanceVi(-10))
        assertEquals("0 m", formatDistanceVi(Int.MIN_VALUE))
    }

    @Test
    fun formatDistance_exactlyOneKm_showsOneDecimalKm() {
        assertEquals("1,0 km", formatDistanceVi(1000))
    }

    @Test
    fun formatDistance_oneKmAndAbove_roundsToOneDecimalWithComma() {
        assertEquals("1,3 km", formatDistanceVi(1250))
        assertEquals("1,2 km", formatDistanceVi(1158))
        assertEquals("1,5 km", formatDistanceVi(1450))
        assertEquals("1,6 km", formatDistanceVi(1550))
        assertEquals("10,0 km", formatDistanceVi(10000))
    }

    @Test
    fun formatDistance_roundingBoundary_1249And1250() {
        // (1249 + 50) / 100 = 12 -> 1,2 ; (1250 + 50) / 100 = 13 -> 1,3
        assertEquals("1,2 km", formatDistanceVi(1249))
        assertEquals("1,3 km", formatDistanceVi(1250))
    }

    @Test
    fun formatDistance_nearOneKmBoundary_999IsMetersAndHalfwayRoundsCorrectly() {
        assertEquals("999 m", formatDistanceVi(999))
        // (1049 + 50) / 100 = 10 -> 1,0 km ; (1050 + 50) / 100 = 11 -> 1,1 km
        assertEquals("1,0 km", formatDistanceVi(1049))
        assertEquals("1,1 km", formatDistanceVi(1050))
    }

    @Test
    fun formatDistance_intMaxValue_doesNotOverflow() {
        // 2147483647 m = 2147483,647 km -> làm tròn 2147483,6 km (không tràn Int khi cộng 50)
        assertEquals("2147483,6 km", formatDistanceVi(Int.MAX_VALUE))
    }

    // ---- isValidCoordinate ----

    @Test
    fun validCoordinate_acceptsInRangeAndEdges() {
        assertTrue(isValidCoordinate(21.02626, 105.843304))
        assertTrue(isValidCoordinate(90.0, 180.0))
        assertTrue(isValidCoordinate(-90.0, -180.0))
        assertTrue(isValidCoordinate(0.0, 0.0))
    }

    @Test
    fun invalidCoordinate_rejectsOutOfRange() {
        assertFalse(isValidCoordinate(99.0, 105.0))
        assertFalse(isValidCoordinate(-90.0001, 0.0))
        assertFalse(isValidCoordinate(0.0, 180.0001))
        assertFalse(isValidCoordinate(0.0, -181.0))
    }

    @Test
    fun invalidCoordinate_rejectsNaNAndInfinity() {
        assertFalse(isValidCoordinate(Double.NaN, 105.0))
        assertFalse(isValidCoordinate(21.0, Double.NaN))
        assertFalse(isValidCoordinate(Double.POSITIVE_INFINITY, 105.0))
        assertFalse(isValidCoordinate(21.0, Double.NEGATIVE_INFINITY))
    }

    // ---- sanitizeRecommendedPlaces ----

    @Test
    fun sanitize_dropsBlankName() {
        val out = sanitizeRecommendedPlaces(listOf(place(name = "   "), place(name = "Quán B")))
        assertEquals(listOf("Quán B"), out.map { it.name })
    }

    @Test
    fun sanitize_dropsInvalidCoordinate() {
        val out = sanitizeRecommendedPlaces(
            listOf(
                place(name = "Lỗi vĩ độ", lat = 99.0),
                place(name = "NaN", lat = Double.NaN),
                place(name = "Lỗi kinh độ", lng = 200.0),
                place(name = "Hợp lệ"),
            ),
        )
        assertEquals(listOf("Hợp lệ"), out.map { it.name })
    }

    @Test
    fun sanitize_clampsNegativeDistanceToZero() {
        val out = sanitizeRecommendedPlaces(listOf(place(distanceM = -5)))
        assertEquals(1, out.size)
        assertEquals(0, out[0].distanceM)
    }

    @Test
    fun sanitize_trimsNameAddressAndTag() {
        val out = sanitizeRecommendedPlaces(
            listOf(place(name = "  Quán Ngon  ", address = " 18 Phan Bội Châu ", tag = " Bình dân ")),
        )
        assertEquals("Quán Ngon", out[0].name)
        assertEquals("18 Phan Bội Châu", out[0].address)
        assertEquals("Bình dân", out[0].tag)
    }

    @Test
    fun sanitize_deduplicatesByLowercaseName_keepingFirst() {
        val out = sanitizeRecommendedPlaces(
            listOf(
                place(name = "Quán Ngon", distanceM = 100),
                place(name = "QUÁN NGON", distanceM = 200),
                place(name = " quán ngon ", distanceM = 300),
                place(name = "Quán Khác", distanceM = 400),
            ),
        )
        assertEquals(listOf("Quán Ngon", "Quán Khác"), out.map { it.name })
        assertEquals(100, out[0].distanceM)
    }

    @Test
    fun sanitize_capsAtMaxThree_fromFiveValidPlaces() {
        assertEquals(3, MAX_RECOMMENDED_PLACES)
        val raw = (1..5).map { place(name = "Quán $it") }
        val out = sanitizeRecommendedPlaces(raw)
        assertEquals(listOf("Quán 1", "Quán 2", "Quán 3"), out.map { it.name })
    }

    @Test
    fun sanitize_fiveRawWithOneBlankOneBadCoord_keepsFirstThreeValid() {
        val raw = listOf(
            place(name = ""),
            place(name = "Quán A", lat = 99.0),
            place(name = "Quán B"),
            place(name = "Quán C"),
            place(name = "Quán D"),
            place(name = "Quán E"),
        )
        val out = sanitizeRecommendedPlaces(raw)
        assertEquals(listOf("Quán B", "Quán C", "Quán D"), out.map { it.name })
    }

    @Test
    fun sanitize_fewerThanThreeValid_returnsAllValid() {
        val out = sanitizeRecommendedPlaces(listOf(place(name = "Một"), place(name = "Hai")))
        assertEquals(listOf("Một", "Hai"), out.map { it.name })
    }

    @Test
    fun sanitize_emptyInput_returnsEmpty() {
        assertEquals(emptyList<RecommendedPlace>(), sanitizeRecommendedPlaces(emptyList()))
    }

    // ---- percentEncodeUtf8 ----

    @Test
    fun percentEncode_keepsUnreservedAsciiIntact() {
        val s = "AZaz09-_.~"
        assertEquals(s, percentEncodeUtf8(s))
    }

    @Test
    fun percentEncode_encodesSpaceAndParentheses() {
        assertEquals("Quan%20%28Ngon%29", percentEncodeUtf8("Quan (Ngon)"))
    }

    @Test
    fun percentEncode_encodesVietnameseDiacriticsAsUtf8Bytes() {
        // "Cơm" -> C, ơ = U+01A1 -> C6 A1, m
        assertEquals("C%C6%A1m", percentEncodeUtf8("Cơm"))
        // "đ" = U+0111 -> C4 91
        assertEquals("%C4%91", percentEncodeUtf8("đ"))
        // "Đ" = U+0110 -> C4 90
        assertEquals("%C4%90", percentEncodeUtf8("Đ"))
    }

    @Test
    fun percentEncode_fullVietnameseName() {
        assertEquals(
            "Qu%C3%A1n%20Ngon%20%28B%C3%ACnh%20d%C3%A2n%29",
            percentEncodeUtf8("Quán Ngon (Bình dân)"),
        )
    }

    @Test
    fun percentEncode_encodesReservedSymbolsAndEmptyString() {
        assertEquals("a%2Cb%3Fc%3D1%26d%23e", percentEncodeUtf8("a,b?c=1&d#e"))
        assertEquals("", percentEncodeUtf8(""))
    }

    @Test
    fun percentEncode_outputHasNoRawSpacesOrNonAscii() {
        val out = percentEncodeUtf8("Cơm gia đình (số 1)")
        assertFalse(out.contains(' '))
        assertTrue(out.all { it.code < 128 })
    }

    // ---- placePinGeoUri ----

    @Test
    fun geoUri_matchesSpecFormatWithEncodedName() {
        val p = place()
        val uri = placePinGeoUri(p)
        assertEquals(
            "geo:21.02626,105.843304?q=21.02626,105.843304(Qu%C3%A1n%20Ngon)",
            uri,
        )
        assertTrue(uri.startsWith("geo:21.02626,105.843304?q=21.02626,105.843304("))
        assertFalse(uri.contains(' '))
    }

    @Test
    fun geoUri_trimsNameBeforeEncoding() {
        val uri = placePinGeoUri(place(name = "  Quán Ngon  "))
        assertTrue(uri.endsWith("(Qu%C3%A1n%20Ngon)"))
    }

    @Test
    fun geoUri_encodesParenthesesInName() {
        val uri = placePinGeoUri(place(name = "Cơm (gia đình)"))
        assertEquals(
            "geo:21.02626,105.843304?q=21.02626,105.843304(C%C6%A1m%20%28gia%20%C4%91%C3%ACnh%29)",
            uri,
        )
    }

    @Test
    fun geoUri_usesPlaceCoordinatesNotZero() {
        val uri = placePinGeoUri(place(lat = -33.5, lng = 151.25))
        assertTrue(uri.startsWith("geo:-33.5,151.25?q=-33.5,151.25("))
        assertFalse(uri.startsWith("geo:0,0"))
    }

    // ---- placePinWebFallbackUri ----

    @Test
    fun webFallbackUri_matchesSpec() {
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=21.02626,105.843304",
            placePinWebFallbackUri(place()),
        )
    }
}
