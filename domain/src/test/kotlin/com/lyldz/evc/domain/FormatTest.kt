package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {

    @Test
    fun `virgul ve nokta ondalik kabul edilir`() {
        assertEquals(102.5, parseWeight("102,5")!!, 0.0)
        assertEquals(102.5, parseWeight(" 102.5 ")!!, 0.0)
        assertEquals(100.0, parseWeight("100,")!!, 0.0)
    }

    @Test
    fun `bos negatif sacma ya da asiri buyuk giris reddedilir`() {
        listOf("", "  ", "abc", "-5", "1,2,3", "NaN", "Infinity", "1e9", "2001").forEach {
            assertNull(it, parseWeight(it))
        }
    }

    @Test
    fun `agirlik Turkce virgulle ve gereksiz sifirsiz yazilir`() {
        assertEquals("100", formatWeight(100.0))
        assertEquals("102,5", formatWeight(102.5))
        assertEquals("1,25", formatWeight(1.25))
        assertEquals("0,125", formatWeight(0.125))
        assertEquals("123,1", formatWeight(123.0864, decimals = 1))
    }

    @Test
    fun `tek taraf ozeti`() {
        val side = listOf(PlateCount(20.0, 2), PlateCount(2.5, 1))
        assertEquals("Tek Taraf: 2× 20 kg, 1× 2,5 kg", sideSummary(side, WeightUnit.KG))
        assertEquals("Tek Taraf: plaka yok", sideSummary(emptyList(), WeightUnit.LB))
    }

    @Test
    fun `plaka rengi IPF agirlik sinifindan gelir`() {
        assertEquals(
            listOf(PlateColor.RED, PlateColor.BLUE, PlateColor.YELLOW, PlateColor.GREEN, PlateColor.WHITE, PlateColor.DARK, PlateColor.GREY, PlateColor.GREY),
            listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25, 0.5).map { plateColor(it, WeightUnit.KG) },
        )
        assertEquals(
            listOf(PlateColor.BLUE, PlateColor.YELLOW, PlateColor.GREEN, PlateColor.WHITE, PlateColor.DARK, PlateColor.GREY, PlateColor.GREY),
            listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5, 1.25).map { plateColor(it, WeightUnit.LB) },
        )
    }

    @Test
    fun `takili plakalar envantere sigdirilir`() {
        val loaded = listOf(PlateCount(25.0, 3), PlateCount(10.0, 1), PlateCount(5.0, 1))
        val inventory = listOf(Plate(25.0, 2), Plate(10.0, 0), Plate(5.0, 4))
        assertEquals(listOf(PlateCount(25.0, 2), PlateCount(5.0, 1)), clampToInventory(loaded, inventory))
    }
}
