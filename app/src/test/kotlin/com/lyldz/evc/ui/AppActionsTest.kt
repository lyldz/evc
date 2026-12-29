package com.lyldz.evc.ui

import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.parseWeight
import com.lyldz.evc.ui.components.plateIndexAt
import com.lyldz.evc.ui.components.plateSlots
import com.lyldz.evc.ui.components.weightWheel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppActionsTest {

    private val data = AppData(formula = Formula.RTS) // 100 kg, 5 tekrar, RPE 8, adım 1 kg

    @Test
    fun `1RM gorunumu anlik hesaplanir`() {
        val view = oneRepMaxView(data)
        assertEquals(123.09, view.oneRepMax!!, 0.01)
        assertEquals(11, view.table.size)
        assertEquals(123.0, view.table.first().weight, 0.0)
        // 3 tekrar @ 8 -> x = 4 -> %86,53 -> 106,5 -> aşağı 106
        assertEquals(106.0, view.targetWeight!!, 0.0)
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
    fun `max ustu ve gecersiz agirliklar hedefe guvenle aktarilmaz`() {
        val before = data.copy(plateTargets = mapOf(WeightUnit.KG to "100"))
        assertEquals(before, before.sendToPlate(2500.0))
        assertEquals(before, before.sendToPlate(Double.NaN))
        assertEquals(before, before.sendToPlate(Double.POSITIVE_INFINITY))
        assertEquals(before, before.sendToPlate(-5.0))

        val atMax = data.sendToPlate(2000.0)
        assertEquals("2000", atMax.plateTarget)
        assertFalse(plateView(atMax).belowBar)
    }

    @Test
    fun `tersine toplam max ustundeyse hedefe yazilmaz ve tersine mod korunur`() {
        val heavy = data.copy(
            plateTargets = mapOf(WeightUnit.KG to "0"),
            gym = data.gym.update(data.gym.active.addPlate(990.001)),
        )
        val reverse = heavy.enterReverse().addReversePlate(990.001)
        assertEquals(2000.002, plateView(reverse).total, 1e-9)

        val target = reverse.useReverseAsTarget()
        assertEquals(reverse, target)
        assertEquals("0", target.plateTarget)
        assertNotNull(parseWeight(target.plateTarget))
        assertTrue(target.reverse)
        assertFalse(plateView(target).belowBar)
    }

    @Test
    fun `cozulemeyen hedef sessizce sifir sayilmaz`() {
        val invalid = data.copy(plateTargets = mapOf(WeightUnit.KG to "2001"))
        assertTrue(plateView(invalid).belowBar)
        assertNull(parseWeight("2001"))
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

    @Test
    fun `birim degisince tersine mod kapanir`() {
        val reverse = data.enterReverse()
        assertTrue(reverse.reverse)
        assertTrue(reverse.withUnit(WeightUnit.KG).reverse)
        assertFalse(reverse.withUnit(WeightUnit.LB).reverse)
    }

    @Test
    fun `varsayilan formul Epley ve sonuc adima yuvarlanir`() {
        val view = oneRepMaxView(AppData())
        assertEquals(100 * (1 + 7.0 / 30), view.oneRepMax!!, 0.001) // 5 tekrar + 2 yedek
        assertEquals(123.0, view.shownOneRepMax!!, 0.0)
        assertEquals(123.0, view.oneRepMaxLoad!!, 0.0)
    }

    @Test
    fun `hedef modda bardaki plakaya dokununca plaka iner`() {
        val result = data.removeLoadedPlate(15.0)
        assertTrue(result.reverse)
        assertEquals(listOf(PlateCount(25.0, 1)), plateView(result).perSide)
        assertEquals(70.0, plateView(result).total, 0.0)
        assertEquals(20.0, plateView(result.removeLoadedPlate(25.0)).total, 0.0)
    }

    @Test
    fun `dokunulan konum plakaya cevrilir`() {
        // başlangıç 0, aralık 2: kalın plaka 2..36 (merkez 19), ince 38..47 (merkez 42,5)
        val widths = listOf(34f, 9f)
        fun at(x: Float) = plateIndexAt(x, 0f, widths, 2f, 24f)
        assertEquals(0, at(10f))
        assertEquals(1, at(32f)) // ince plaka komşusundan pay alır
        assertEquals(1, at(52f)) // ve boş mile doğru uzar
        assertNull(at(60f))
        assertNull(at(-1f))
        assertNull(plateIndexAt(10f, 0f, emptyList(), 2f, 24f))
    }

    @Test
    fun `ince plakalar dokunma payi alir ve cizim genisligi degismez`() {
        // Yer bol: ince plakaların payı 24'e çıkar, kalın plaka kendi genişliğinde kalır.
        assertEquals(listOf(36f, 24f, 24f), plateSlots(listOf(34f, 11f, 9f), 2f, 24f, 200f))
        // Yer dar: ortak alt sınır küçülür, toplam sığar, sıra korunur.
        val tight = plateSlots(listOf(34f, 11f, 9f), 2f, 24f, 70f)
        assertEquals(36f, tight[0], 0.01f)
        assertEquals(17f, tight[1], 0.01f)
        assertEquals(17f, tight[2], 0.01f)
    }

    @Test
    fun `agirlik carki yuvarlama adimini izler`() {
        val (values, at) = weightWheel(100.0, 2.5)
        assertEquals(100.0, values[at], 0.0)
        assertEquals(97.5, values[at - 1], 0.0)
        assertEquals(102.5, values[at + 1], 0.0)
        // Elle yazılan ara değer kaybolmaz.
        val (typed, index) = weightWheel(142.5, 1.0)
        assertEquals(listOf(142.0, 142.5, 143.0), typed.subList(index - 1, index + 2))
        assertEquals(0, weightWheel(null, 1.0).second)
        assertEquals(2000.0, weightWheel(2000.0, 1.5).first.last(), 0.0)
    }

    @Test
    fun `elle girilen set Epley ile kaydedilir ve duzenlenir`() {
        // Ayar RTS olsa da geçmiş girişi Epley kullanır.
        val added = data.saveSet(Lift.BENCH, id = 7, date = 3, weight = 100.0, reps = 5, rpe = 10.0, unit = WeightUnit.KG)
        assertEquals(100 * (1 + 5.0 / 30), added.history.of(Lift.BENCH).single().oneRepMax, 0.001)
        assertEquals(3L, added.history.of(Lift.BENCH).single().date)
        val edited = added.saveSet(Lift.OHP, id = 7, date = 3, weight = 60.0, reps = 3, rpe = 10.0, unit = WeightUnit.KG)
        assertTrue(edited.history.of(Lift.BENCH).isEmpty())
        assertEquals(66.0, edited.history.of(Lift.OHP).single().oneRepMax, 0.001)
    }
}
