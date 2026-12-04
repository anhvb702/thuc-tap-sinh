package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.data.Ingredient
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SCAN_BUTTON
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SCAN_EMPTY
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SCAN_LOADING
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SOURCE_CAMERA
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SOURCE_GALLERY
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_SOURCE_TITLE
import com.loitu.yourrefri.feature.pantry.data.RECEIPT_VISION_PROMPT
import com.loitu.yourrefri.feature.pantry.data.parseScannedReceiptItems
import com.loitu.yourrefri.feature.pantry.data.receiptFoundLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReceiptVisionScannerTest {
    private val ingredients = listOf(
        Ingredient("ca-chua", "Cà chua", "rau-cu", 5),
        Ingredient("hanh-la", "Hành lá", "rau-la", 5),
        Ingredient("toi", "Tỏi", "gia-vi", 30),
        Ingredient("thit-heo", "Thịt heo", "thit", 2),
        Ingredient("trung-ga", "Trứng gà", "sua-trung", 21),
        Ingredient("rau-muong", "Rau muống", "rau-la", 3),
        Ingredient("dau-phu", "Đậu phụ", "khac", 2),
        Ingredient("nuoc-tuong", "Nước tương", "gia-vi", 30),
    )

    private fun parse(text: String) = parseScannedReceiptItems(text, ingredients)

    @Test
    fun multipleItemsWithoutQuantityDefaultToOne() {
        assertEquals(
            mapOf("thit-heo" to 1, "ca-chua" to 1, "rau-muong" to 1),
            parse("thịt heo, cà chua, rau muống"),
        )
    }

    @Test
    fun quantitySuffixIsReadWithOrWithoutSpace() {
        assertEquals(
            mapOf("trung-ga" to 2, "dau-phu" to 3),
            parse("trứng gà x2, đậu phụ x 3"),
        )
    }

    @Test
    fun newlinesAndSemicolonsSplitItems() {
        assertEquals(
            mapOf("ca-chua" to 1, "hanh-la" to 1, "toi" to 2),
            parse("cà chua\nhành lá; tỏi x2"),
        )
    }

    @Test
    fun duplicateItemsAreSummedAndClampedToMax() {
        assertEquals(mapOf("ca-chua" to 3), parse("cà chua, cà chua x2"))
        assertEquals(mapOf("trung-ga" to 20), parse("trứng gà x99"))
        assertEquals(mapOf("trung-ga" to 20), parse("trứng gà x15, trứng gà x15"))
    }

    @Test
    fun blankOrNonFoodTextGivesEmptyMap() {
        assertEquals(emptyMap(), parse(""))
        assertEquals(emptyMap(), parse("   \n  "))
        assertEquals(emptyMap(), parse("nước rửa chén, khăn giấy"))
    }

    @Test
    fun uiStringsContainNoForbiddenWords() {
        val forbidden = listOf("bạn quên", "lãng phí", "bỏ lỡ", "hết hạn", "so sánh", "streak") // lint-copy: rule
        val uiStrings = listOf(
            RECEIPT_SCAN_BUTTON,
            RECEIPT_SOURCE_TITLE,
            RECEIPT_SOURCE_CAMERA,
            RECEIPT_SOURCE_GALLERY,
            RECEIPT_SCAN_LOADING,
            RECEIPT_SCAN_EMPTY,
            receiptFoundLabel(3),
        )
        uiStrings.forEach { text ->
            forbidden.forEach { word ->
                assertFalse(text.lowercase().contains(word), "\"$text\" chứa từ cấm \"$word\"")
            }
        }
    }

    @Test
    fun promptIsNotBlank() {
        assertTrue(RECEIPT_VISION_PROMPT.isNotBlank())
    }
}
