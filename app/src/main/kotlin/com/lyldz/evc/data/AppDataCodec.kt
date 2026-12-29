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
import java.math.BigDecimal
import java.math.BigInteger

/** [AppData] <-> JSON. Okuma hoşgörülüdür: bozuk alan yalnız kendisi varsayılana döner. */
object AppDataCodec {

    /** 2: Liftosaur uyumu (Epley, 1 kg adım, yeni kg plaka listesi). */
    private const val SCHEMA = 2L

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

        val schema = if (!root.has("schema")) {
            1L
        } else {
            root.strictLong("schema") ?: return default
        }

        fun <T> read(fallback: T, block: () -> T): T = runCatching(block).getOrDefault(fallback)
        fun rpe(key: String, fallback: Double) = read(fallback) {
            root.strictDouble(key)?.takeIf { it in RPE_STEPS } ?: fallback
        }
        fun reps(key: String, fallback: Int) = read(fallback) {
            root.strictInt(key)?.coerceIn(REPS_RANGE) ?: fallback
        }

        val data = AppData(
            gym = read(default.gym) { decodeGym(root.requireObject("gym")) },
            history = read(default.history) { decodeHistory(root.requireObject("history")) },
            formula = read(default.formula) { Formula.valueOf(root.requireStrictString("formula")) },
            effortMode = read(default.effortMode) { EffortMode.valueOf(root.requireStrictString("effortMode")) },
            increments = default.increments + WeightUnit.entries.mapNotNull { unit ->
                read(null) {
                    val increments = root.requireObject("increments")
                    val value = increments.strictDouble(unit.name) ?: throw IllegalArgumentException("increment")
                    require(value in roundingSteps(unit))
                    unit to value
                }
            }.toMap(),
            lift = read(default.lift) { Lift.valueOf(root.requireStrictString("lift")) },
            weights = default.weights + read(emptyMap()) {
                unitMap(root.requireObject("weights")) { o, key -> o.requireStrictString(key) }
            },
            reps = reps("reps", default.reps),
            rpe = rpe("rpe", default.rpe),
            targetReps = reps("targetReps", default.targetReps),
            targetRpe = rpe("targetRpe", default.targetRpe),
            plateTargets = default.plateTargets +
                read(emptyMap()) { unitMap(root.requireObject("plateTargets")) { o, key -> o.requireStrictString(key) } },
            bodyWeightKg = read<Double?>(null) {
                root.strictDouble("bodyWeightKg")?.takeIf { it in MIN_BODY_WEIGHT_KG..MAX_BODY_WEIGHT_KG }
            },
            birthYear = read<Int?>(null) {
                root.strictInt("birthYear")?.takeIf { it in MIN_BIRTH_YEAR..MAX_BIRTH_YEAR }
            },
            gender = read<Gender?>(null) { Gender.valueOf(root.requireStrictString("gender")) },
            reverse = root.strictBoolean("reverse") ?: default.reverse,
            reverseSides = default.reverseSides + read(emptyMap()) {
                val sides = root.requireObject("reverseSides")
                unitMap(sides) { o, key ->
                    val items = o.opt(key) as? JSONArray ?: throw IllegalArgumentException("reverse side")
                    (0 until items.length()).mapNotNull { index ->
                        val item = items.optJSONObject(index) ?: return@mapNotNull null
                        val weight = item.strictDouble("w")
                            ?.takeIf { it > 0.0 && it <= MAX_WEIGHT }
                            ?.let(::normalizeZero)
                            ?: return@mapNotNull null
                        val count = item.strictInt("n")?.coerceIn(0, MAX_PAIRS) ?: return@mapNotNull null
                        PlateCount(weight, count)
                    }
                }
            },
            updateCheck = root.strictBoolean("updateCheck") ?: default.updateCheck,
            lastUpdateCheck = root.strictLong("lastUpdateCheck") ?: default.lastUpdateCheck,
            latestUpdate = read(null) {
                val latest = root.requireObject("latestUpdate")
                Update(latest.requireStrictString("version"), latest.requireStrictString("url"))
            },
            notifiedVersion = root.optStringOrNull("notifiedVersion") ?: default.notifiedVersion,
        )
        return if (schema < SCHEMA) upgrade(data) else data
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
        val setups = json.requireArray("setups").objects { s ->
            val unit = WeightUnit.valueOf(s.requireStrictString("unit"))
            val standardBar = Setup.olympic("", "", unit).barWeight
            val bar = s.strictDouble("bar")
                ?.takeIf { it > 0.0 && it <= MAX_WEIGHT }
                ?.let(::normalizeZero)
                ?: standardBar
            val clip = s.strictDouble("clip")?.takeIf { it >= 0.0 }?.let(::normalizeZero) ?: 0.0
            val bars = s.opt("customBars") as? JSONArray
            val plateArray = s.opt("plates") as? JSONArray
            Setup(
                id = s.requireStrictString("id"),
                name = s.requireStrictString("name"),
                unit = unit,
                barWeight = bar,
                plates = plateArray?.let { list ->
                    (0 until list.length()).mapNotNull { index ->
                        val plate = list.optJSONObject(index) ?: return@mapNotNull null
                        val weight = plate.strictDouble("w")
                            ?.takeIf { it > 0.0 && it <= MAX_WEIGHT }
                            ?.let(::normalizeZero)
                            ?: return@mapNotNull null
                        val pairs = plate.strictInt("pairs")?.coerceIn(0, MAX_PAIRS)
                            ?: return@mapNotNull null
                        Plate(weight, pairs)
                    }
                }.orEmpty(),
                clipWeight = clip,
                customBars = bars?.let { list ->
                    (0 until list.length()).mapNotNull { index ->
                        val value = (list.opt(index) as? Number)?.toDouble() ?: return@mapNotNull null
                        value.takeIf { it.isFinite() && it > 0.0 && it <= MAX_WEIGHT }?.let(::normalizeZero)
                    }
                }.orEmpty(),
            )
        }
        require(WeightUnit.entries.all { unit -> setups.any { it.unit == unit } }) { "Eksik birim" }
        return Gym(
            setups = setups,
            unit = WeightUnit.valueOf(json.requireStrictString("unit")),
            selected = unitMap(json.requireObject("selected")) { o, key -> o.requireStrictString(key) },
        )
    }

    private fun encodeHistory(history: History) = JSONObject().also { json ->
        history.records.forEach { (lift, records) ->
            if (records.isEmpty()) return@forEach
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
                    val id = item.strictLong("id") ?: throw IllegalArgumentException("id")
                    val date = if (item.has("date")) {
                        item.strictLong("date") ?: throw IllegalArgumentException("date")
                    } else {
                        id
                    }
                    LiftRecord(
                        id = id,
                        weight = item.strictDouble("w") ?: throw IllegalArgumentException("w"),
                        reps = item.strictInt("reps") ?: throw IllegalArgumentException("reps"),
                        rpe = item.strictDouble("rpe") ?: throw IllegalArgumentException("rpe"),
                        unit = WeightUnit.valueOf(item.requireStrictString("unit")),
                        oneRepMax = item.strictDouble("e1rm") ?: throw IllegalArgumentException("e1rm"),
                        date = date,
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

    private fun normalizeZero(value: Double): Double = if (value == 0.0) 0.0 else value
}

internal fun <T> JSONArray.objects(transform: (JSONObject) -> T): List<T> =
    List(length()) { transform(getJSONObject(it)) }

/** JSON null / eksik / sayı / boolean değerlerini string'e çevirmeden yalnız gerçek string'i döndürür. */
internal fun JSONObject.optStringOrNull(key: String): String? = opt(key) as? String

private fun JSONObject.requireObject(key: String): JSONObject =
    opt(key) as? JSONObject ?: throw IllegalArgumentException("$key: nesne değil")

private fun JSONObject.requireArray(key: String): JSONArray =
    opt(key) as? JSONArray ?: throw IllegalArgumentException("$key: dizi değil")

private fun JSONObject.requireStrictString(key: String): String =
    optStringOrNull(key) ?: throw IllegalArgumentException("$key: string değil")

private fun JSONObject.strictBoolean(key: String): Boolean? = opt(key) as? Boolean

private fun JSONObject.strictDouble(key: String): Double? =
    (opt(key) as? Number)?.toDouble()?.takeIf { it.isFinite() }

private fun JSONObject.strictLong(key: String): Long? = (opt(key) as? Number)?.strictLongOrNull()

private fun JSONObject.strictInt(key: String): Int? =
    strictLong(key)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

private fun Number.strictLongOrNull(): Long? = when (this) {
    is Int, is Long, is Short, is Byte -> toLong()
    is BigInteger, is BigDecimal -> runCatching { toString().toLong() }.getOrNull()
    else -> {
        val value = toDouble()
        if (!value.isFinite() || value != Math.rint(value) ||
            value < -9223372036854775808.0 || value >= 9223372036854775808.0
        ) {
            null
        } else {
            value.toLong()
        }
    }
}
