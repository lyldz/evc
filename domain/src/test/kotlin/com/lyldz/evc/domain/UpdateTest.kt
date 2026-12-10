package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {

    @Test
    fun `surum sayisal karsilastirilir`() {
        assertTrue(isNewerVersion("100.01", "100.00"))
        assertTrue(isNewerVersion("100.10", "100.09"))
        assertTrue(isNewerVersion("101.00", "100.99"))
        assertFalse(isNewerVersion("100.00", "100.00"))
        assertFalse(isNewerVersion("99.99", "100.00"))
        assertFalse(isNewerVersion("bozuk", "100.00"))
    }

    @Test
    fun `surumlu APK dosyalarinin en yenisi secilir`() {
        // android-latest sürümünde eski APK'lar da birikir.
        val assets = listOf(
            ReleaseAsset("Evc-v100.09.apk", "u9"),
            ReleaseAsset("Evc.apk", "u"),
            ReleaseAsset("Evc-v100.10.apk", "u10"),
            ReleaseAsset("Evc-v100.00.apk", "u0"),
        )
        assertEquals(Update("100.10", "u10"), latestUpdate(assets))
        assertNull(latestUpdate(listOf(ReleaseAsset("Evc.apk", "u"))))
    }
}
