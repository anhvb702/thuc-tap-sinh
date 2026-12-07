package com.loitu.yourrefri.feature.recipe.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SeasoningScaleTest {

    // Bảng test U16-01 (C. Bảng Test)
    @Test
    fun sameServingsKeepsText() {
        assertEquals("2 muỗng canh", scaleSeasoningAmount("2 muỗng canh", 4, 4))
    }

    @Test
    fun doublesWholeNumber() {
        assertEquals("4 muỗng canh", scaleSeasoningAmount("2 muỗng canh", 2, 4))
    }

    @Test
    fun doublesHalfFractionToWhole() {
        assertEquals("1 thìa cà phê", scaleSeasoningAmount("1/2 thìa cà phê", 2, 4))
    }

    @Test
    fun doublesQuarterFractionToHalf() {
        assertEquals("1/2 thìa cà phê", scaleSeasoningAmount("1/4 thìa cà phê", 2, 4))
    }

    @Test
    fun halvesCommaDecimalToQuarterFraction() {
        assertEquals("3/4 muỗng canh", scaleSeasoningAmount("1,5 muỗng canh", 4, 2))
    }

    @Test
    fun scalesGramsToNearestInteger() {
        assertEquals("45 g", scaleSeasoningAmount("30 g", 4, 6))
    }

    @Test
    fun scalesRangePreservingSeparator() {
        assertEquals("4–6 tép", scaleSeasoningAmount("2–3 tép", 2, 4))
    }

    @Test
    fun keepsQualitativeTextWithoutNumber() {
        assertEquals("vừa miệng", scaleSeasoningAmount("vừa miệng", 2, 6))
    }

    @Test
    fun zeroBaseServingsKeepsText() {
        assertEquals("1 thìa cà phê", scaleSeasoningAmount("1 thìa cà phê", 0, 4))
    }

    // Edge cases
    @Test
    fun zeroTargetServingsKeepsText() {
        assertEquals("1 thìa cà phê", scaleSeasoningAmount("1 thìa cà phê", 4, 0))
    }

    @Test
    fun negativeServingsKeepsText() {
        assertEquals("2 muỗng canh", scaleSeasoningAmount("2 muỗng canh", -2, 4))
        assertEquals("2 muỗng canh", scaleSeasoningAmount("2 muỗng canh", 2, -4))
    }

    @Test
    fun blankTextKeepsText() {
        assertEquals("", scaleSeasoningAmount("", 2, 4))
        assertEquals("   ", scaleSeasoningAmount("   ", 2, 4))
    }

    @Test
    fun commaDecimalDoublesToWhole() {
        assertEquals("3 muỗng canh", scaleSeasoningAmount("1,5 muỗng canh", 2, 4))
    }

    @Test
    fun fractionWithZeroDenominatorKeepsText() {
        assertEquals("1/0 thìa", scaleSeasoningAmount("1/0 thìa", 2, 4))
    }

    @Test
    fun rangeWithFractionScalesBothEnds() {
        assertEquals("1–2 tép", scaleSeasoningAmount("1/2–1 tép", 2, 4))
    }

    @Test
    fun hyphenRangeKeepsHyphen() {
        assertEquals("4-6 tép", scaleSeasoningAmount("2-3 tép", 2, 4))
    }

    @Test
    fun unitWithoutSpaceIsKept() {
        assertEquals("45g", scaleSeasoningAmount("30g", 4, 6))
    }

    @Test
    fun keepsMultiWordUnit() {
        assertEquals("1 thìa cà phê", scaleSeasoningAmount("1/2 thìa cà phê", 2, 4))
    }

    @Test
    fun trimsLeadingWhitespaceBeforeScaling() {
        assertEquals("4 củ", scaleSeasoningAmount("  2 củ", 2, 4))
    }

    @Test
    fun mlUnitRoundsToInteger() {
        assertEquals("15 ml", scaleSeasoningAmount("10 ml", 4, 6))
    }

    @Test
    fun gramBelowOneStaysAtLeastOne() {
        assertEquals("1 g", scaleSeasoningAmount("0,2 g", 4, 5))
    }

    // parseSeasoningNumber
    @Test
    fun parsesIntegerDecimalCommaAndFraction() {
        assertEquals(2.0, parseSeasoningNumber("2"))
        assertEquals(1.5, parseSeasoningNumber("1,5"))
        assertEquals(1.5, parseSeasoningNumber("1.5"))
        assertEquals(0.5, parseSeasoningNumber("1/2"))
        assertEquals(0.25, parseSeasoningNumber("1/4"))
    }

    @Test
    fun parseRejectsInvalidTokens() {
        assertNull(parseSeasoningNumber("1/0"))
        assertNull(parseSeasoningNumber("abc"))
        assertNull(parseSeasoningNumber(""))
        assertNull(parseSeasoningNumber("1/2/3"))
    }

    // formatKitchenNumber
    @Test
    fun formatsSpoonQuarterSteps() {
        assertEquals("1/4", formatKitchenNumber(0.25, isGramOrMl = false))
        assertEquals("1/2", formatKitchenNumber(0.5, isGramOrMl = false))
        assertEquals("3/4", formatKitchenNumber(0.75, isGramOrMl = false))
        assertEquals("1", formatKitchenNumber(0.95, isGramOrMl = false))
    }

    @Test
    fun formatsSpoonHalfStepsAboveOne() {
        assertEquals("1", formatKitchenNumber(1.0, isGramOrMl = false))
        assertEquals("1,5", formatKitchenNumber(1.5, isGramOrMl = false))
        assertEquals("2", formatKitchenNumber(2.0, isGramOrMl = false))
        assertEquals("3", formatKitchenNumber(3.0, isGramOrMl = false))
    }

    @Test
    fun formatsTinyValueAsQuarter() {
        assertEquals("1/4", formatKitchenNumber(0.01, isGramOrMl = false))
    }

    @Test
    fun formatsGramsAsIntegerWithMinimumOne() {
        assertEquals("45", formatKitchenNumber(45.0, isGramOrMl = true))
        assertEquals("1", formatKitchenNumber(0.2, isGramOrMl = true))
    }

    // scaleStepTextAmounts
    @Test
    fun scalesInlineWaterAndSeasoningAmountsWhenDoublingServings() {
        val step = "Đun sôi khoảng 700 ml nước, nêm 1/2 thìa cà phê muối và 1,5 muỗng canh nước mắm trong 5 phút."
        val expected = "Đun sôi khoảng 1400 ml nước, nêm 1 thìa cà phê muối và 3 muỗng canh nước mắm trong 5 phút."
        assertEquals(expected, scaleStepTextAmounts(step, baseServings = 2, targetServings = 4))
    }

    @Test
    fun preservesMinutesCutSizeTemperatureAndFractionsOfPieces() {
        val step = "Cắt thịt dày 2 cm, chiên ở 180°C trong 6 phút, đổ nước ngập 2/3 miếng và thêm 3–4 muỗng canh nước ấm."
        val expected = "Cắt thịt dày 2 cm, chiên ở 180°C trong 6 phút, đổ nước ngập 2/3 miếng và thêm 6–8 muỗng canh nước ấm."
        assertEquals(expected, scaleStepTextAmounts(step, baseServings = 2, targetServings = 4))
    }

    @Test
    fun scalesDownInlineAmountsWhenHalvingServings() {
        val step = "Ướp với 2 muỗng canh nước mắm, 2 tép tỏi và 30 g me chua trong 10 phút."
        val expected = "Ướp với 1 muỗng canh nước mắm, 1 tép tỏi và 15 g me chua trong 10 phút."
        assertEquals(expected, scaleStepTextAmounts(step, baseServings = 2, targetServings = 1))
    }

    @Test
    fun scalesVietnameseBunchAndTofuBlockUnits() {
        val step = "Nhặt 1 bó rau ngót, cắt 3 bìa đậu phụ thành miếng 2 cm và thái 1/2 củ hành tây."
        val expected = "Nhặt 2 bó rau ngót, cắt 6 bìa đậu phụ thành miếng 2 cm và thái 1 củ hành tây."
        assertEquals(expected, scaleStepTextAmounts(step, baseServings = 2, targetServings = 4))
    }

    @Test
    fun scalesHybridBowlMlAndTamarindUnitsAtFourAndSixServings() {
        val soup = "Đun sôi 3 bát con nước (700 ml) trên lửa lớn, lọc 1 vắt me chua nhỏ (30 g) qua rây."
        assertEquals(
            "Đun sôi 6 bát con nước (1400 ml) trên lửa lớn, lọc 2 vắt me chua nhỏ (60 g) qua rây.",
            scaleStepTextAmounts(soup, baseServings = 2, targetServings = 4),
        )
        assertEquals(
            "Đun sôi 9 bát con nước (2100 ml) trên lửa lớn, lọc 3 vắt me chua nhỏ (90 g) qua rây.",
            scaleStepTextAmounts(soup, baseServings = 2, targetServings = 6),
        )
        val deepFry = "Đổ dầu ăn cao 2 cm đáy chảo, chiên 5 phút (chiên từng mẻ nếu làm nhiều)."
        assertEquals(deepFry, scaleStepTextAmounts(deepFry, baseServings = 2, targetServings = 6))
    }

    @Test
    fun keepsStepTextUntouchedWhenServingsUnchangedOrInvalid() {
        val step = "Thêm 1 muỗng canh nước mắm trong 3 phút."
        assertEquals(step, scaleStepTextAmounts(step, baseServings = 2, targetServings = 2))
        assertEquals(step, scaleStepTextAmounts(step, baseServings = 0, targetServings = 4))
        assertEquals(step, scaleStepTextAmounts(step, baseServings = 2, targetServings = 0))
    }
}
