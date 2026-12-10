package com.lyldz.evc.ui

import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppActionsTest {

    private val data = AppData() // 100 kg, 5 tekrar, RPE 8, RTS

    @Test
    fun `1RM gorunumu anlik hesaplanir`() {
        val view = oneRepMaxView(data)
        assertEquals(123.09, view.oneRepMax!!, 0.01)
        assertEquals(11, view.table.size)
        assertEquals(122.5, view.table.first().weight, 0.0)
        // 3 tekrar @ 8 -> x = 4 -> %86,53 -> 106,5 -> 107,5
        assertEquals(107.5, view.targetWeight!!, 0.0)
        assertFalse(view.outsideTable)
    }

    @Test
    fun `gecersiz agirlikta sonuc yok`() {
        listOf("", "0", "abc").forEach {
            val view = oneRepMaxView(data.withWeight(it))
            assertNull(view.oneRepMax)
            assertNull(view.targetWeight)
            assertTrue(view.table.isEmpty())
        }
    }

    @Test
    fun `tablo disi uyarisi yalniz RTS formulunde cikar`() {
        val outside = data.copy(reps = 13)
        assertTrue(oneRepMaxView(outside).outsideTable)
        assertFalse(oneRepMaxView(outside.copy(formula = Formula.EPLEY)).outsideTable)
        assertTrue(oneRepMaxView(data.copy(targetRpe = 5.5)).targetOutsideTable)
    }

    @Test
    fun `hizli kayit secili harekete eklenir ve geri cagrilir`() {
        val saved = data.copy(lift = Lift.BENCH).saveRecord(now = 5)
        val record = saved.history.of(Lift.BENCH).single()
        assertEquals(100.0, record.weight, 0.0)
        assertEquals(123.09, record.oneRepMax, 0.01)

        val changed = saved.withUnit(WeightUnit.LB).withWeight("50").copy(reps = 1, rpe = 10.0)
        val recalled = changed.recall(record)
        assertEquals(WeightUnit.KG, recalled.unit)
        assertEquals("100", recalled.weight)
        assertEquals(5, recalled.reps)
        assertEquals(8.0, recalled.rpe, 0.0)
    }

    @Test
    fun `gecersiz girisle kayit alinmaz`() {
        val empty = data.withWeight("")
        assertEquals(empty, empty.saveRecord(now = 5))
    }

    @Test
    fun `her birimin girisi ayri kalir`() {
        val lb = data.withWeight("80").withUnit(WeightUnit.LB)
        assertEquals("225", lb.weight)
        assertEquals(5.0, lb.increment, 0.0)
        assertEquals("80", lb.withUnit(WeightUnit.KG).weight)
    }

    @Test
    fun `agirlik plakaya aktarilinca tersine mod kapanir`() {
        val sent = data.copy(reverse = true).sendToPlate(107.5)
        assertEquals("107,5", sent.plateTarget)
        assertFalse(sent.reverse)
    }

    @Test
    fun `hedef adimlari sifirin altina inmez`() {
        assertEquals("102,5", data.stepTarget(2.5).plateTarget)
        assertEquals("0", data.copy(plateTargets = mapOf(WeightUnit.KG to "5")).stepTarget(-10.0).plateTarget)
        assertEquals("2,5", data.copy(plateTargets = mapOf(WeightUnit.KG to "")).stepTarget(2.5).plateTarget)
    }

    @Test
    fun `plaka gorunumu etkin kurulumdan hesaplanir`() {
        val view = plateView(data)
        assertEquals(listOf(PlateCount(25.0, 1), PlateCount(15.0, 1)), view.perSide)
        assertEquals(100.0, view.total, 0.0)
        assertEquals(0.0, view.shortfall, 0.0)
        assertEquals(listOf(40, 60, 80), view.warmups.map { it.percent })
    }

    @Test
    fun `tersine mod mevcut dizilimle baslar eklenip cikarilir`() {
        val reverse = data.enterReverse()
        assertEquals(100.0, plateView(reverse).total, 0.0)
        // 15 kg'dan tek çift var; ikincisi eklenmez, 10 kg eklenir.
        assertEquals(100.0, plateView(reverse.addReversePlate(15.0)).total, 0.0)
        assertEquals(120.0, plateView(reverse.addReversePlate(10.0)).total, 0.0)
    }

    @Test
    fun `tersine toplam hedef yapilabilir`() {
        val result = data.enterReverse().removeReversePlate(15.0).useReverseAsTarget()
        assertEquals("70", result.plateTarget) // 20 + 2 × 25
        assertFalse(result.reverse)
    }

    @Test
    fun `envanter azalinca tersine dizilim de kirpilir`() {
        val reverse = data.enterReverse()
        val fewer = reverse.copy(gym = reverse.gym.update(reverse.gym.active.setPairs(25.0, 0)))
        assertEquals(listOf(PlateCount(15.0, 1)), plateView(fewer).perSide)
    }
}
