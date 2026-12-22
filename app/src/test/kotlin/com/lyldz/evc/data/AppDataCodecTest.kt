package com.lyldz.evc.data

import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Gender
import com.lyldz.evc.domain.Gym
import com.lyldz.evc.domain.History
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.Plate
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.ReleaseAsset
import com.lyldz.evc.domain.Update
import com.lyldz.evc.domain.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppDataCodecTest {

    @Test
    fun `tum alanlar yazilip aynen okunur`() {
        val gym = Gym.default().addSetup("ev", "Ev \"salonu\"", WeightUnit.LB)
        val data = AppData(
            gym = gym.update(gym.active.addBar(33.0).addPlate(55.0).setPairs(45.0, 7).withClip(5.0)),
            history = History()
                .add(Lift.SQUAT, LiftRecord(10, 140.0, 3, 8.5, WeightUnit.KG, 160.4, date = 5))
                .add(Lift.OHP, LiftRecord(11, 135.0, 5, 9.0, WeightUnit.LB, 160.0)),
            formula = Formula.LOMBARDI,
            effortMode = EffortMode.RIR,
            increments = mapOf(WeightUnit.KG to 1.5, WeightUnit.LB to 2.5),
            lift = Lift.BENCH,
            weights = mapOf(WeightUnit.KG to "102,5", WeightUnit.LB to ""),
            reps = 12,
            rpe = 6.5,
            targetReps = 2,
            targetRpe = 9.5,
            plateTargets = mapOf(WeightUnit.KG to "60", WeightUnit.LB to "315"),
            bodyWeightKg = 82.5,
            birthYear = 1995,
            gender = Gender.MALE,
            reverse = true,
            reverseSides = mapOf(WeightUnit.KG to listOf(PlateCount(25.0, 2), PlateCount(1.25, 1))),
            updateCheck = false,
            lastUpdateCheck = 123456789L,
            latestUpdate = Update("100.05", "https://example.invalid/Evc.apk"),
            notifiedVersion = "100.05",
        )
        assertEquals(data, AppDataCodec.decode(AppDataCodec.encode(data)))
    }

    @Test
    fun `kayit yoksa ya da bozuksa varsayilan gelir`() {
        assertEquals(AppData(), AppDataCodec.decode(null))
        assertEquals(AppData(), AppDataCodec.decode("{bozuk"))
        assertEquals(AppData(), AppDataCodec.decode("{}"))
    }

    @Test
    fun `bozuk tek alan digerlerini silmez`() {
        val json = """{"formula":"YOK","reps":99,"rpe":3.3,"effortMode":"RIR","gym":{"setups":[]},"history":7}"""
        val data = AppDataCodec.decode(json)
        assertEquals(EffortMode.RIR, data.effortMode)
        assertEquals(Formula.EPLEY, data.formula)
        assertEquals(15, data.reps)
        assertEquals(8.0, data.rpe, 0.0)
        assertEquals(Gym.default(), data.gym)
        assertEquals(History(), data.history)
    }

    @Test
    fun `GitHub surum yanitindan APK dosyalari okunur`() {
        val json = """{"name":"Evc","assets":[{"name":"Evc.apk","browser_download_url":"u1"},{"name":"x"}]}"""
        assertEquals(listOf(ReleaseAsset("Evc.apk", "u1")), parseReleaseAssets(json))
    }

    @Test
    fun `gecersiz yuvarlama adimi varsayilana doner`() {
        val json = org.json.JSONObject()
            .put("schema", 2)
            .put("increments", org.json.JSONObject().put("KG", 3.0).put("LB", 2.5))
            .toString()
        val data = AppDataCodec.decode(json)
        assertEquals(1.0, data.increments.getValue(WeightUnit.KG), 0.0)
        assertEquals(2.5, data.increments.getValue(WeightUnit.LB), 0.0)
    }

    @Test
    fun `gecersiz profil bilgileri yok sayilir`() {
        val json = org.json.JSONObject()
            .put("schema", 2)
            .put("bodyWeightKg", 5.0)
            .put("birthYear", 1800)
            .put("gender", "YOK")
            .toString()
        val data = AppDataCodec.decode(json)
        assertNull(data.bodyWeightKg)
        assertNull(data.birthYear)
        assertNull(data.gender)
    }

    @Test
    fun `eski kayitta profil alanlari yoksa null kalir`() {
        val json = org.json.JSONObject().put("schema", 2).toString()
        val data = AppDataCodec.decode(json)
        assertNull(data.bodyWeightKg)
        assertNull(data.birthYear)
        assertNull(data.gender)
    }

    @Test
    fun `bozuk gecmis kaydi diger kayitlari silmez`() {
        val good = org.json.JSONObject()
            .put("id", 1).put("w", 100.0).put("reps", 5).put("rpe", 8.0)
            .put("unit", "KG").put("e1rm", 123.0).put("date", 10)
        val negative = org.json.JSONObject()
            .put("id", 2).put("w", -5.0).put("reps", 5).put("rpe", 8.0)
            .put("unit", "KG").put("e1rm", 123.0).put("date", 20)
        val missingUnit = org.json.JSONObject()
            .put("id", 3).put("w", 100.0).put("reps", 5).put("rpe", 8.0)
            .put("e1rm", 123.0).put("date", 30)
        val otherLift = org.json.JSONObject()
            .put("id", 4).put("w", 80.0).put("reps", 5).put("rpe", 8.0)
            .put("unit", "KG").put("e1rm", 100.0).put("date", 40)
        val tooManyReps = org.json.JSONObject()
            .put("id", 5).put("w", 100.0).put("reps", 99).put("rpe", 8.0)
            .put("unit", "KG").put("e1rm", 150.0).put("date", 50)
        val json = org.json.JSONObject()
            .put("schema", 2)
            .put(
                "history",
                org.json.JSONObject()
                    .put("SQUAT", org.json.JSONArray().put(negative).put(good).put(missingUnit).put(tooManyReps))
                    .put("BENCH", "bozuk")
                    .put("DEADLIFT", org.json.JSONArray().put(otherLift)),
            )
            .toString()
        val data = AppDataCodec.decode(json)
        assertEquals(listOf(1L), data.history.of(Lift.SQUAT).map { it.id })
        assertEquals(listOf(4L), data.history.of(Lift.DEADLIFT).map { it.id })
        assertEquals(emptyList<LiftRecord>(), data.history.of(Lift.BENCH))
    }

    @Test
    fun `eski surum kaydi Epley, 1 kg adim ve yeni plaka listesine gecer`() {
        val gym = Gym.default().addSetup("ev", "Ev", WeightUnit.KG).select("olimpik-kg")
        val old = AppData(
            gym = gym.update(gym.active.copy(plates = listOf(Plate(25.0, 4), Plate(1.25, 1)), barWeight = 15.0)),
            formula = Formula.RTS,
            increments = mapOf(WeightUnit.KG to 2.5, WeightUnit.LB to 2.5),
        )
        val json = org.json.JSONObject(AppDataCodec.encode(old)).apply { remove("schema") }.toString()
        val data = AppDataCodec.decode(json)
        assertEquals(Formula.EPLEY, data.formula)
        assertEquals(1.0, data.increments.getValue(WeightUnit.KG), 0.0)
        assertEquals(2.5, data.increments.getValue(WeightUnit.LB), 0.0)
        assertEquals(Gym.default().active.plates, data.gym.active.plates)
        assertEquals(15.0, data.gym.active.barWeight, 0.0)
        assertEquals(old.gym.setups.first { it.id == "ev" }, data.gym.setups.first { it.id == "ev" })
    }
}
