package com.loitu.yourrefri.feature.pantry.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class NaturalUnitTest {

    @Test
    fun meatAndSeafoodUseMealUnit() {
        assertEquals("bữa", naturalUnitFor("thit-heo", "thit"))
        assertEquals("bữa", naturalUnitFor("tom", "ca"))
    }

    @Test
    fun leafyVegetablesUseBunch() {
        assertEquals("bó", naturalUnitFor("rau-muong", "rau-la"))
    }

    @Test
    fun tofuUsesBlock() {
        assertEquals("bìa", naturalUnitFor("dau-phu", "khac"))
    }

    @Test
    fun milkAndYogurtUseBox() {
        assertEquals("hộp", naturalUnitFor("sua-tuoi", "sua-trung"))
        assertEquals("hộp", naturalUnitFor("sua-chua", "sua-trung"))
    }

    @Test
    fun seasoningUsesBottle() {
        assertEquals("chai", naturalUnitFor("nuoc-mam", "gia-vi"))
    }

    @Test
    fun otherItemsDefaultToPortion() {
        assertEquals("phần", naturalUnitFor("ca-chua", "rau-cu"))
    }

    @Test
    fun formatQuantityWithUnitClampsToAtLeastOne() {
        assertEquals("2 bó", formatQuantityWithUnit(2, "rau-muong", "rau-la"))
        assertEquals("1 bó", formatQuantityWithUnit(0, "rau-muong", "rau-la"))
    }

    @Test
    fun staplesListHasEightFastPickIds() {
        assertEquals(
            listOf("thit-heo", "trung-ga", "ca-chua", "rau-muong", "hanh-la", "dau-phu", "toi", "thit-ga"),
            QUICK_ADD_STAPLE_IDS,
        )
    }
}
