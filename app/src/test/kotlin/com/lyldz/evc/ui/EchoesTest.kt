package com.lyldz.evc.ui

import com.lyldz.evc.ui.components.Echoes
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EchoesTest {

    @Test
    fun `hizli yazarken geciken yanki yazilani ezmez`() {
        val echoes = Echoes()
        listOf("10", "1", "", "1").forEach(echoes::sent)
        assertTrue(echoes.isEcho("10")) // alan artık "1": eski değer yok sayılır
        assertTrue(echoes.isEcho("")) // atlanan ara değer sorun değil
        assertTrue(echoes.isEcho("1"))
    }

    @Test
    fun `disaridan gelen deger uygulanir`() {
        val echoes = Echoes()
        echoes.sent("100")
        assertTrue(echoes.isEcho("100"))
        assertFalse(echoes.isEcho("102,5")) // + düğmesi
        assertFalse(echoes.isEcho("100"))
    }
}
