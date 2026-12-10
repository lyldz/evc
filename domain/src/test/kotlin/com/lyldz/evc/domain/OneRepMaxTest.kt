package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRepMaxTest {

    private val exact = 1e-9

    @Test
    fun `tek tekrar RPE 10 her formulde yuzde yuzdur`() {
        Formula.entries.forEach { assertEquals(it.name, 1.0, rpeMultiplier(1, 10.0, it), exact) }
    }

    @Test
    fun `tekrar 1-30 araligina ve RPE en fazla 10 a sikistirilir`() {
        Formula.entries.forEach {
            assertEquals(rpeMultiplier(1, 8.0, it), rpeMultiplier(0, 8.0, it), exact)
            assertEquals(rpeMultiplier(30, 8.0, it), rpeMultiplier(45, 8.0, it), exact)
            assertEquals(rpeMultiplier(5, 10.0, it), rpeMultiplier(5, 11.0, it), exact)
        }
    }

    @Test
    fun `Epley efektif tekrari kullanir`() {
        // 5 tekrar RPE 8 -> efektif 7
        assertEquals(1 / (1 + 7 / 30.0), rpeMultiplier(5, 8.0, Formula.EPLEY), exact)
    }

    @Test
    fun `Brzycki efektif tekrari 30 da keser`() {
        assertEquals((37 - 7) / 36.0, rpeMultiplier(5, 8.0, Formula.BRZYCKI), exact)
        assertEquals(7 / 36.0, rpeMultiplier(30, 5.0, Formula.BRZYCKI), exact)
    }

    @Test
    fun `Lombardi efektif tekrarin eksi 0,1 kuvvetidir`() {
        assertEquals(Math.pow(7.5, -0.1), rpeMultiplier(5, 7.5, Formula.LOMBARDI), exact)
    }

    @Test
    fun `RTS egrisi iki parcalidir`() {
        // x = 1 -> ikinci dereceden parça
        assertEquals((0.347619 - 4.60714 + 99.9667) / 100, rpeMultiplier(2, 10.0, Formula.RTS), exact)
        // x = 5 -> doğrusal parça
        assertEquals((-2.64249 * 5 + 97.0955) / 100, rpeMultiplier(5, 9.0, Formula.RTS), exact)
    }

    @Test
    fun `RTS x 16 ve ustunde Epley uzantisina gecer`() {
        val fit16 = (-2.64249 * 16 + 97.0955) / 100
        assertEquals(fit16, rpeMultiplier(17, 10.0, Formula.RTS), exact)
        // x = 20
        assertEquals(fit16 * 47 / 51, rpeMultiplier(21, 10.0, Formula.RTS), exact)
    }

    @Test
    fun `RTS egrisi klasik tabloya 1 puan icinde uyar`() {
        RTS_TABLE.forEach { (rpe, row) ->
            row.forEachIndexed { index, percent ->
                val reps = index + 1
                assertEquals("RPE $rpe, $reps tekrar", percent, rpeMultiplier(reps, rpe, Formula.RTS) * 100, 1.0)
            }
        }
    }

    @Test
    fun `katsayi tekrar arttikca ve RPE dustukce artmaz`() {
        Formula.entries.forEach { formula ->
            for (reps in 2..29) {
                // Brzycki efektif tekrarı 30'da kestiği için uçta eşitlik olabilir.
                assertTrue(rpeMultiplier(reps + 1, 8.0, formula) <= rpeMultiplier(reps, 8.0, formula))
                assertTrue(rpeMultiplier(reps, 7.5, formula) <= rpeMultiplier(reps, 8.0, formula))
            }
            for (reps in 2..12) {
                assertTrue(rpeMultiplier(reps + 1, 8.0, formula) < rpeMultiplier(reps, 8.0, formula))
                assertTrue(rpeMultiplier(reps, 7.5, formula) < rpeMultiplier(reps, 8.0, formula))
            }
        }
    }

    @Test
    fun `e1RM agirligin katsayiya bolumudur ve hedef set bunun tersidir`() {
        val e1rm = estimateOneRepMax(100.0, 5, 8.0, Formula.EPLEY)
        assertEquals(100.0 * (1 + 7 / 30.0), e1rm, 1e-9)
        assertEquals(100.0, targetWeight(e1rm, 5, 8.0, Formula.EPLEY), 1e-9)
    }

    @Test
    fun `tablo disi uyarisi tekrar 12 ustu veya RPE 6 altinda cikar`() {
        assertFalse(isOutsideRtsTable(12, 6.0))
        assertTrue(isOutsideRtsTable(13, 8.0))
        assertTrue(isOutsideRtsTable(5, 5.5))
    }

    @Test
    fun `yuzde tablosu 100 den 50 ye 5 er adimdir ve yuvarlanir`() {
        val table = percentTable(143.0) { roundToIncrement(it, 2.5) }
        assertEquals((100 downTo 50 step 5).toList(), table.map { it.percent })
        assertEquals(142.5, table.first().weight, exact)
        assertEquals(72.5, table.last().weight, exact) // 71.5 -> 72.5
    }

    @Test
    fun `onizleme 5 10 15 tekrarin RPE 10 yuzdelerini verir`() {
        val preview = formulaPreview(Formula.EPLEY)
        assertEquals(listOf(5, 10, 15), preview.map { it.reps })
        assertEquals(100 / (1 + 5 / 30.0), preview[0].percent, 1e-9)
        assertEquals(100 / 1.5, preview[2].percent, 1e-9)
    }

    private companion object {
        /** Klasik RTS tablosu: RPE -> 1..12 tekrar için 1RM yüzdesi. */
        val RTS_TABLE = mapOf(
            10.0 to listOf(100.0, 95.5, 92.2, 89.2, 86.3, 83.7, 81.1, 78.6, 76.2, 73.9, 70.7, 68.0),
            9.5 to listOf(97.8, 93.9, 90.7, 87.8, 85.0, 82.4, 79.9, 77.4, 75.1, 72.3, 69.4, 66.7),
            9.0 to listOf(95.5, 92.2, 89.2, 86.3, 83.7, 81.1, 78.6, 76.2, 73.9, 70.7, 68.0, 65.3),
            8.5 to listOf(93.9, 90.7, 87.8, 85.0, 82.4, 79.9, 77.4, 75.1, 72.3, 69.4, 66.7, 64.0),
            8.0 to listOf(92.2, 89.2, 86.3, 83.7, 81.1, 78.6, 76.2, 73.9, 70.7, 68.0, 65.3, 62.6),
            7.5 to listOf(90.7, 87.8, 85.0, 82.4, 79.9, 77.4, 75.1, 72.3, 69.4, 66.7, 64.0, 61.3),
            7.0 to listOf(89.2, 86.3, 83.7, 81.1, 78.6, 76.2, 73.9, 70.7, 68.0, 65.3, 62.6, 59.9),
            6.5 to listOf(87.8, 85.0, 82.4, 79.9, 77.4, 75.1, 72.3, 69.4, 66.7, 64.0, 61.3, 58.6),
            6.0 to listOf(86.3, 83.7, 81.1, 78.6, 76.2, 73.9, 70.7, 68.0, 65.3, 62.6, 59.9, 57.4),
        )
    }
}
