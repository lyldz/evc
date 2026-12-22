package com.lyldz.evc.data

import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Gender
import com.lyldz.evc.domain.Gym
import com.lyldz.evc.domain.History
import com.lyldz.evc.domain.MAX_BIRTH_YEAR
import com.lyldz.evc.domain.MAX_BODY_WEIGHT_KG
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.MIN_BIRTH_YEAR
import com.lyldz.evc.domain.MIN_BODY_WEIGHT_KG
import com.lyldz.evc.domain.MAX_PAIRS
import com.lyldz.evc.domain.MAX_WEIGHT
import com.lyldz.evc.domain.Plate
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.RPE_STEPS
import com.lyldz.evc.domain.Setup
import com.lyldz.evc.domain.Update
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.defaultIncrement
import com.lyldz.evc.domain.roundingSteps
import org.json.JSONArray
import org.json.JSONObject

/** [AppData] <-> JSON. Okuma hoşgörülüdür: bozuk alan yalnız kendisi varsayılana döner. */
object AppDataCodec {

    /** 2: Liftosaur uyumu (Epley, 1 kg adım, yeni kg plaka listesi). */
    private const val SCHEMA = 2

    fun encode(data: AppData): String = JSONObject()
        .put("schema", SCHEMA)
        .put("gym", encodeGym(data.gym))
        .put("history", encodeHistory(data.history))
        .put("formula", data.formula.name)
        .put("effortMode", data.effortMode.name)
        .put("increments", byUnit(data.increments) { it })
        .put("lift", data.lift.name)
        .put("weights", byUnit(data.weights) { it })
        .put("reps", data.reps)
        .put("rpe", data.rpe)
        .put("targetReps", data.targetReps)
        .put("targetRpe", data.targetRpe)
        .put("plateTargets", byUnit(data.plateTargets) { it })
        .put("bodyWeightKg", data.bodyWeightKg)
        .put("birthYear", data.birthYear)
        .put("gender", data.gender?.name)
        .put("reverse", data.reverse)
        .put("reverseSides", byUnit(data.reverseSides) { side ->
            array(side) { JSONObject().put("w", it.weight).put("n", it.count) }
        })
        .put("updateCheck", data.updateCheck)
        .put("lastUpdateCheck", data.lastUpdateCheck)
        .put("latestUpdate", data.latestUpdate?.let { JSONObject().put("version", it.version).put("url", it.url) })
        .put("notifiedVersion", data.notifiedVersion)
        .toString()

    fun decode(json: String?): AppData {
        val default = AppData()
        val root = json?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return default

        fun <T> read(fallback: T, block: () -> T): T = runCatching(block).getOrDefault(fallback)
        fun rpe(key: String, fallback: Double) = read(fallback) { root.getDouble(key).takeIf { it in RPE_STEPS } ?: fallback }
        fun reps(key: String, fallback: Int) = read(fallback) { root.getInt(key).coerceIn(REPS_RANGE) }

        val data = AppData(
            gym = read(default.gym) { decodeGym(root.getJSONObject("gym")) },
            history = read(default.history) { decodeHistory(root.getJSONObject("history")) },
            formula = read(default.formula) { Formula.valueOf(root.getString("formula")) },
            effortMode = read(default.effortMode) { EffortMode.valueOf(root.getString("effortMode")) },
            increments = default.increments + WeightUnit.entries.mapNotNull { unit ->
                read(null) {
                    val value = root.getJSONObject("increments").getDouble(unit.name)
                    require(value in roundingSteps(unit))
                    unit to value
                }
            }.toMap(),
            lift = read(default.lift) { Lift.valueOf(root.getString("lift")) },
            weights = default.weights + read(emptyMap()) { unitMap(root.getJSONObject("weights"), JSONObject::getString) },
            reps = reps("reps", default.reps),
            rpe = rpe("rpe", default.rpe),
            targetReps = reps("targetReps", default.targetReps),
            targetRpe = rpe("targetRpe", default.targetRpe),
            plateTargets = default.plateTargets +
                read(emptyMap()) { unitMap(root.getJSONObject("plateTargets"), JSONObject::getString) },
            bodyWeightKg = read<Double?>(null) {
                root.getDouble("bodyWeightKg").takeIf {
                    it.isFinite() && it in MIN_BODY_WEIGHT_KG..MAX_BODY_WEIGHT_KG
                }
            },
            birthYear = read<Int?>(null) {
                root.getInt("birthYear").takeIf { it in MIN_BIRTH_YEAR..MAX_BIRTH_YEAR }
            },
            gender = read<Gender?>(null) { Gender.valueOf(root.getString("gender")) },
            reverse = root.optBoolean("reverse", default.reverse),
            reverseSides = read(default.reverseSides) {
                unitMap(root.getJSONObject("reverseSides")) { o, key ->
                    o.getJSONArray(key).objects { PlateCount(it.getDouble("w"), it.getInt("n")) }
                }
            },
            updateCheck = root.optBoolean("updateCheck", default.updateCheck),
            lastUpdateCheck = root.optLong("lastUpdateCheck", default.lastUpdateCheck),
            latestUpdate = read(null) {
                root.getJSONObject("latestUpdate").let { Update(it.getString("version"), it.getString("url")) }
            },
            notifiedVersion = root.optString("notifiedVersion", default.notifiedVersion),
        )
        return if (root.optInt("schema", 1) < SCHEMA) upgrade(data) else data
    }

    /** Eski kayıt bir kez yeni varsayılanlara geçer; yalnız hazır kg kurulumunun plakaları değişir. */
    private fun upgrade(data: AppData): AppData {
        val fresh = Gym.default()
        val standard = fresh.setups.first { it.unit == WeightUnit.KG }
        return data.copy(
            formula = AppData().formula,
            increments = data.increments + (WeightUnit.KG to defaultIncrement(WeightUnit.KG)),
            gym = data.gym.copy(
                setups = data.gym.setups.map { if (it.id == standard.id) it.copy(plates = standard.plates) else it },
            ),
        )
    }

    private fun encodeGym(gym: Gym) = JSONObject()
        .put("unit", gym.unit.name)
        .put("selected", byUnit(gym.selected) { it })
        .put("setups", array(gym.setups) { setup ->
            JSONObject()
                .put("id", setup.id)
                .put("name", setup.name)
                .put("unit", setup.unit.name)
                .put("bar", setup.barWeight)
                .put("clip", setup.clipWeight)
                .put("customBars", array(setup.customBars) { it })
                .put("plates", array(setup.plates) { JSONObject().put("w", it.weight).put("pairs", it.pairs) })
        })

    private fun decodeGym(json: JSONObject): Gym {
        val setups = json.getJSONArray("setups").objects { s ->
            val bars = s.getJSONArray("customBars")
            Setup(
                id = s.getString("id"),
                name = s.getString("name"),
                unit = WeightUnit.valueOf(s.getString("unit")),
                barWeight = s.getDouble("bar"),
                plates = s.getJSONArray("plates").objects { plate ->
                    Plate(plate.getDouble("w"), plate.getInt("pairs").coerceIn(0, MAX_PAIRS))
                }.filter { it.weight.isFinite() && it.weight > 0 },
                clipWeight = s.getDouble("clip"),
                customBars = List(bars.length()) { bars.getDouble(it) },
            )
        }
        require(WeightUnit.entries.all { unit -> setups.any { it.unit == unit } }) { "Eksik birim" }
        return Gym(
            setups = setups,
            unit = WeightUnit.valueOf(json.getString("unit")),
            selected = unitMap(json.getJSONObject("selected"), JSONObject::getString),
        )
    }

    private fun encodeHistory(history: History) = JSONObject().also { json ->
        history.records.forEach { (lift, records) ->
            json.put(lift.name, array(records) {
                JSONObject()
                    .put("id", it.id)
                    .put("w", it.weight)
                    .put("reps", it.reps)
                    .put("rpe", it.rpe)
                    .put("unit", it.unit.name)
                    .put("e1rm", it.oneRepMax)
                    .put("date", it.date)
            })
        }
    }

    /** Bozuk tek kayıt tüm arşivi silmesin: geçersiz kayıtlar atlanır, diğerleri korunur. */
    private fun decodeHistory(json: JSONObject): History = History(
        Lift.entries.mapNotNull { lift ->
            if (!json.has(lift.name)) return@mapNotNull null
            val array = json.optJSONArray(lift.name) ?: return@mapNotNull null
            val records = (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                runCatching {
                    LiftRecord(
                        id = item.getLong("id"),
                        weight = item.getDouble("w"),
                        reps = item.getInt("reps"),
                        rpe = item.getDouble("rpe"),
                        unit = WeightUnit.valueOf(item.getString("unit")),
                        oneRepMax = item.getDouble("e1rm"),
                        date = item.optLong("date", item.getLong("id")),
                    )
                }.getOrNull()?.takeIf(::isValidRecord)
            }.sortedWith(compareByDescending<LiftRecord> { it.date }.thenByDescending { it.id })
            if (records.isEmpty()) null else lift to records
        }.toMap(),
    )

    private fun isValidRecord(record: LiftRecord): Boolean =
        record.weight.isFinite() && record.weight > 0 && record.weight <= MAX_WEIGHT &&
            record.reps in REPS_RANGE &&
            record.rpe.isFinite() && record.rpe in RPE_STEPS &&
            record.oneRepMax.isFinite() && record.oneRepMax > 0

    private fun <T> array(items: List<T>, encode: (T) -> Any): JSONArray =
        JSONArray().also { array -> items.forEach { array.put(encode(it)) } }

    private fun <T> byUnit(map: Map<WeightUnit, T>, encode: (T) -> Any): JSONObject =
        JSONObject().also { json -> map.forEach { (unit, value) -> json.put(unit.name, encode(value)) } }

    private fun <T> unitMap(json: JSONObject, read: (JSONObject, String) -> T): Map<WeightUnit, T> =
        WeightUnit.entries.filter { json.has(it.name) }.associateWith { read(json, it.name) }
}

internal fun <T> JSONArray.objects(transform: (JSONObject) -> T): List<T> =
    List(length()) { transform(getJSONObject(it)) }
