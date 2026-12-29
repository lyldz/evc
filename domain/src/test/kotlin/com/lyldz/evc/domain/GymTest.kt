package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GymTest {

    private val gym = Gym.default()
    private val kg get() = gym.active

    @Test
    fun `varsayilanda iki kurulum var ve kg etkindir`() {
        assertEquals(listOf("Olimpik Bar (kg)", "Olimpik Bar (lb)"), gym.setups.map { it.name })
        assertEquals(WeightUnit.KG, gym.unit)
        assertEquals(20.0, gym.active.barWeight, 0.0)
        assertEquals(
            listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 2.0, 1.0, 0.5),
            gym.active.plates.map { it.weight },
        )
        val lb = gym.switchUnit(WeightUnit.LB).active
        assertEquals(45.0, lb.barWeight, 0.0)
        assertEquals(listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5, 1.25), lb.plates.map { it.weight })
    }

    @Test
    fun `birim degisince o birimin son kullanilan kurulumuna gecilir`() {
        val changed = gym.addSetup("ev", "Ev", WeightUnit.KG)
            .switchUnit(WeightUnit.LB)
            .switchUnit(WeightUnit.KG)
        assertEquals("ev", changed.active.id)
    }

    @Test
    fun `yeni kurulum secili gelir ve baska birimdeki secim birimi de degistirir`() {
        val added = gym.addSetup("ev", "Ev", WeightUnit.LB)
        assertEquals("ev", added.active.id)
        assertEquals(WeightUnit.LB, added.unit)
        val back = added.select(gym.active.id)
        assertEquals(WeightUnit.KG, back.unit)
    }

    @Test
    fun `ayni kimlikli ya da adsiz kurulum eklenmez`() {
        assertEquals(gym, gym.addSetup(kg.id, "Kopya", WeightUnit.KG))
        assertEquals(gym, gym.addSetup("ev", "   ", WeightUnit.KG))
    }

    @Test
    fun `ad duzenlenir bos ad yok sayilir`() {
        assertEquals("Salon", gym.rename(kg.id, " Salon ").active.name)
        assertEquals(kg.name, gym.rename(kg.id, "  ").active.name)
    }

    @Test
    fun `birimin son kurulumu silinemez`() {
        assertEquals(gym, gym.delete(kg.id))
    }

    @Test
    fun `etkin kurulum silinince ayni birimden biri secilir`() {
        val added = gym.addSetup("ev", "Ev", WeightUnit.KG)
        val deleted = added.delete("ev")
        assertEquals(kg.id, deleted.active.id)
        assertEquals(2, deleted.setups.size)
    }

    @Test
    fun `cift sayisi sifirin altina ve ust sinirin ustune cikmaz`() {
        fun pairs(setup: Setup) = setup.plates.first { it.weight == 25.0 }.pairs
        assertEquals(0, pairs(kg.setPairs(25.0, -1)))
        assertEquals(MAX_PAIRS, pairs(kg.setPairs(25.0, 500)))
    }

    @Test
    fun `ozel plaka eklenir sirali durur ve silinir`() {
        val added = kg.addPlate(0.25)
        assertEquals(Plate(0.25, 1), added.plates.last())
        assertEquals(50.0, kg.addPlate(50.0).plates.first().weight, 0.0)
        assertEquals(kg, added.removePlate(0.25))
    }

    @Test
    fun `gecersiz ya da var olan plaka eklenmez standart plaka silinmez`() {
        assertEquals(kg, kg.addPlate(0.0))
        assertEquals(kg, kg.addPlate(-5.0))
        assertEquals(kg, kg.addPlate(Double.NaN))
        assertEquals(kg, kg.addPlate(25.0))
        assertEquals(kg, kg.removePlate(25.0))
    }

    @Test
    fun `bar cipleri birime gore gelir`() {
        assertEquals(listOf(20.0, 15.0, 10.0, 25.0), kg.bars.map { it.weight })
        assertEquals(listOf("Olimpik", "Kadın", "EZ", "Trap"), kg.bars.map { it.name })
        assertEquals(listOf(45.0, 35.0), gym.switchUnit(WeightUnit.LB).active.bars.map { it.weight })
    }

    @Test
    fun `ozel bar eklenince secilir silinince varsayilana donulur`() {
        val added = kg.addBar(12.0)
        assertEquals(12.0, added.barWeight, 0.0)
        assertNull(added.bars.last().name)
        assertEquals(kg, added.removeBar(12.0))
        assertEquals(15.0, kg.selectBar(15.0).barWeight, 0.0)
        assertEquals(kg, kg.selectBar(33.0))
        assertEquals(kg, kg.removeBar(20.0))
    }

    @Test
    fun `klips agirligi kurulumun parcasidir ve negatif olamaz`() {
        assertEquals(5.0, kg.withClip(5.0).clipWeight, 0.0)
        assertEquals(kg, kg.withClip(-1.0))
        assertEquals(0L, kg.withClip(-0.0).clipWeight.toRawBits())
    }

    @Test
    fun `kurulum guncellenince etkin kurulum degisir`() {
        val updated = gym.update(kg.withClip(5.0))
        assertEquals(5.0, updated.active.clipWeight, 0.0)
    }

    @Test
    fun `etkin kurulum plaka hesabini besler`() {
        val setup = kg.selectBar(15.0).withClip(5.0)
        assertEquals(70.0, setup.load(70.0).total, 0.0)
        assertEquals(listOf(PlateCount(25.0, 1)), setup.load(70.0).perSide)
    }

    @Test
    fun `silinen kurulum geri alininca eski sirasina ve secime doner`() {
        val three = gym.addSetup("ev", "Ev", WeightUnit.KG)
        val deleted = three.delete("ev")
        assertEquals(three, deleted.restore(three.active, 2))
        assertEquals(three, three.restore(three.active, 0))
    }
}
