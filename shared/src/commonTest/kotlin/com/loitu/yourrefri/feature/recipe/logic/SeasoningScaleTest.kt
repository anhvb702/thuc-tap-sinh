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
}
