package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateMathTest {

    private val exact = 1e-9

    private val kg = listOf(
        Plate(25.0, 4), Plate(20.0, 1), Plate(15.0, 1), Plate(10.0, 1),
        Plate(5.0, 1), Plate(2.5, 1), Plate(1.25, 1), Plate(0.5, 0),
    )

    private fun side(vararg entries: Pair<Double, Int>) = entries.map { PlateCount(it.first, it.second) }

    @Test
    fun `tek taraf hedef eksi bar eksi klipsin yarisidir ve agirdan hafife dizilir`() {
        val load = calculateLoad(target = 135.0, bar = 20.0, clip = 5.0, inventory = kg)
        assertEquals(side(25.0 to 2, 5.0 to 1), load.perSide)
        assertEquals(135.0, load.total, exact)
        assertEquals(0.0, load.shortfall, exact)
    }

    @Test
    fun `envanterdeki cift sayisi asilmaz`() {
        val load = calculateLoad(100.0, 20.0, 0.0, listOf(Plate(20.0, 1), Plate(10.0, 5)))
        assertEquals(side(20.0 to 1, 10.0 to 2), load.perSide)
    }

    @Test
    fun `tam olmazsa en yakin alt agirlik ve eksik verilir`() {
        val load = calculateLoad(101.0, 20.0, 0.0, kg)
        assertEquals(100.0, load.total, exact)
        assertEquals(1.0, load.shortfall, exact)
    }

    @Test
    fun `sifir ciftli plaka kullanilmaz`() {
        val load = calculateLoad(21.0, 20.0, 0.0, kg)
        assertTrue(load.perSide.isEmpty())
        assertEquals(1.0, load.shortfall, exact)
    }

    @Test
    fun `acgozlu secim tikaninca tam cozumu yine bulur`() {
        // Tek taraf 30: 20 alınırsa kalan 10 dizilemez; 15+15 tamdır.
        val load = calculateLoad(80.0, 20.0, 0.0, listOf(Plate(20.0, 1), Plate(15.0, 2)))
        assertEquals(side(15.0 to 2), load.perSide)
        assertEquals(0.0, load.shortfall, exact)
    }

    @Test
    fun `envanter yetmezse elde olanin tamami yuklenir`() {
        val load = calculateLoad(1_000_000.0, 20.0, 0.0, listOf(Plate(20.0, 2)))
        assertEquals(side(20.0 to 2), load.perSide)
        assertEquals(100.0, load.total, exact)
        assertEquals(999_900.0, load.shortfall, exact)
    }

    @Test
    fun `lb plakalari ve kucuk ondaliklar kayipsiz hesaplanir`() {
        val lb = listOf(Plate(45.0, 3), Plate(35.0, 1), Plate(25.0, 1), Plate(10.0, 2), Plate(5.0, 1), Plate(2.5, 1), Plate(1.25, 1))
        val load = calculateLoad(227.5, 45.0, 0.0, lb)
        assertEquals(side(45.0 to 2, 1.25 to 1), load.perSide)
        assertEquals(0.0, load.shortfall, exact)

        val micro = calculateLoad(20.25, 20.0, 0.0, listOf(Plate(0.125, 1)))
        assertEquals(side(0.125 to 1), micro.perSide)
    }

    @Test
    fun `hedef bar ve klipsin altindaysa plaka yok ve bayrak kalkar`() {
        val load = calculateLoad(15.0, 20.0, 0.0, kg)
        assertTrue(load.perSide.isEmpty())
        assertTrue(load.belowBar)
        assertEquals(20.0, load.total, exact)
        assertEquals(0.0, load.shortfall, exact)
        assertFalse(calculateLoad(20.0, 20.0, 0.0, kg).belowBar)
    }

    @Test
    fun `tersine modda toplam bar klips ve iki taraf plakadir`() {
        assertEquals(135.0, totalWeight(20.0, 5.0, side(25.0 to 2, 5.0 to 1)), exact)
    }

    @Test
    fun `tersine modda plaka ekleme envanterle sinirlidir ve sirali kalir`() {
        var loaded = addPlate(emptyList(), 10.0, kg)
        loaded = addPlate(loaded, 20.0, kg)
        loaded = addPlate(loaded, 20.0, kg) // yalnız 1 çift var
        loaded = addPlate(loaded, 99.0, kg) // envanterde yok
        assertEquals(side(20.0 to 1, 10.0 to 1), loaded)
    }

    @Test
    fun `tersine modda plaka cikarinca sifirlanan satir silinir`() {
        val loaded = side(25.0 to 2, 5.0 to 1)
        assertEquals(side(25.0 to 1, 5.0 to 1), removePlate(loaded, 25.0))
        assertEquals(side(25.0 to 2), removePlate(loaded, 5.0))
        assertEquals(loaded, removePlate(loaded, 10.0))
    }

    @Test
    fun `isinma setleri yuzde 40 60 80 ve plaka dizilimidir`() {
        val sets = warmupSets(working = 100.0, bar = 20.0, clip = 0.0, inventory = kg, step = 2.5)
        assertEquals(listOf(40, 60, 80), sets.map { it.percent })
        assertEquals(listOf(40.0, 60.0, 80.0), sets.map { it.load.total })
        assertEquals(side(10.0 to 1), sets[0].load.perSide)
    }

    @Test
    fun `isinma agirligi yuvarlanir ve bos barin altina inmez`() {
        val sets = warmupSets(working = 42.5, bar = 20.0, clip = 0.0, inventory = kg, step = 2.5)
        assertEquals(listOf(20.0, 25.0, 32.5), sets.map { it.target })
        assertFalse(sets[0].load.belowBar)
    }

    // Sahibin Liftosaur kurulumu; beklenen değerler Liftosaur'un verdikleri.
    private val own = Gym.default().active.plates

    @Test
    fun `kurulabilen agirliga asagi yuvarlar`() {
        mapOf(77.4 to 77.0, 77.5 to 77.0, 77.9 to 77.0, 78.5 to 78.0, 78.9 to 78.0, 21.9 to 21.0).forEach { (target, total) ->
            assertEquals("$target", total, calculateLoad(target, 20.0, 0.0, own, step = 1.0).total, 0.0)
        }
    }

    @Test
    fun `adim toplami adimin katina indirir`() {
        assertEquals(78.0, calculateLoad(79.0, 20.0, 0.0, own, step = 2.0).total, 0.0)
        assertEquals(78.0, calculateLoad(79.0, 20.0, 0.0, own, step = 1.5).total, 0.0)
        assertEquals(78.0, calculateLoad(78.9, 20.0, 0.0, own, step = 0.5).total, 0.0) // en küçük çift 1 kg
    }

    @Test
    fun `adimin kati kurulamiyorsa en yakin alt dizilim kalir`() {
        // 20,5 kg klipsle tam sayı toplam kurulamaz.
        assertEquals(78.5, calculateLoad(79.0, 20.0, 0.5, own, step = 1.0).total, 0.0)
    }
}
