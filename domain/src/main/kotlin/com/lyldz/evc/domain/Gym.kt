package com.lyldz.evc.domain

/** Bir plakadan envanterde tutulabilecek en çok çift sayısı. */
const val MAX_PAIRS = 20

/** Bar seçeneği; özel barların adı yoktur. */
data class Bar(val weight: Double, val name: String?)

private val STANDARD_BARS = mapOf(
    WeightUnit.KG to listOf(Bar(20.0, "Olimpik"), Bar(15.0, "Kadın"), Bar(10.0, "EZ"), Bar(25.0, "Trap")),
    WeightUnit.LB to listOf(Bar(45.0, "Olimpik"), Bar(35.0, "Kadın")),
)

private val STANDARD_PLATES = mapOf(
    WeightUnit.KG to listOf(
        Plate(25.0, 1), Plate(20.0, 1), Plate(15.0, 1), Plate(10.0, 1), Plate(5.0, 2),
        Plate(2.5, 1), Plate(2.0, 1), Plate(1.0, 1), Plate(0.5, 1),
    ),
    WeightUnit.LB to listOf(
        Plate(45.0, 4), Plate(35.0, 1), Plate(25.0, 1), Plate(10.0, 2),
        Plate(5.0, 1), Plate(2.5, 1), Plate(1.25, 1),
    ),
)

private fun Double.isUsableWeight() = isFinite() && this > 0

/** "Salonum" kurulumu: bir bar, plaka envanteri ve klips. */
data class Setup(
    val id: String,
    val name: String,
    val unit: WeightUnit,
    val barWeight: Double,
    val plates: List<Plate>,
    val clipWeight: Double = 0.0,
    val customBars: List<Double> = emptyList(),
) {
    val bars: List<Bar>
        get() = STANDARD_BARS.getValue(unit) + customBars.map { Bar(it, null) }

    fun setPairs(weight: Double, pairs: Int): Setup =
        copy(plates = plates.map { if (it.weight == weight) it.copy(pairs = pairs.coerceIn(0, MAX_PAIRS)) else it })

    fun addPlate(weight: Double): Setup {
        if (!weight.isUsableWeight() || plates.any { it.weight == weight }) return this
        return copy(plates = (plates + Plate(weight, 1)).sortedByDescending { it.weight })
    }

    /** Yalnız özel plakalar silinir; standartlar 0 çift yapılarak kapatılır. */
    fun removePlate(weight: Double): Setup {
        if (STANDARD_PLATES.getValue(unit).any { it.weight == weight }) return this
        return copy(plates = plates.filterNot { it.weight == weight })
    }

    fun selectBar(weight: Double): Setup =
        if (bars.any { it.weight == weight }) copy(barWeight = weight) else this

    fun addBar(weight: Double): Setup {
        if (!weight.isUsableWeight()) return this
        if (bars.any { it.weight == weight }) return selectBar(weight)
        return copy(barWeight = weight, customBars = customBars + weight)
    }

    fun removeBar(weight: Double): Setup {
        if (weight !in customBars) return this
        val fallback = STANDARD_BARS.getValue(unit).first().weight
        return copy(
            barWeight = if (barWeight == weight) fallback else barWeight,
            customBars = customBars - weight,
        )
    }

    /** [weight] iki klipsin toplamıdır. */
    fun withClip(weight: Double): Setup =
        if (weight.isFinite() && weight >= 0) {
            copy(clipWeight = if (weight == 0.0) 0.0 else weight)
        } else {
            this
        }

    fun load(target: Double, step: Double? = null): PlateLoad =
        calculateLoad(target, barWeight, clipWeight, plates, step)

    companion object {
        fun olympic(id: String, name: String, unit: WeightUnit): Setup = Setup(
            id = id,
            name = name,
            unit = unit,
            barWeight = STANDARD_BARS.getValue(unit).first().weight,
            plates = STANDARD_PLATES.getValue(unit),
        )
    }
}

/**
 * Tüm kurulumlar. Her birim için en az bir kurulum vardır.
 *
 * @property unit etkin birim
 * @property selected her birimde son kullanılan kurulumun kimliği
 */
data class Gym(
    val setups: List<Setup>,
    val unit: WeightUnit,
    val selected: Map<WeightUnit, String>,
) {
    val active: Setup
        get() = setups.firstOrNull { it.id == selected[unit] } ?: setups.first { it.unit == unit }

    fun switchUnit(unit: WeightUnit): Gym = copy(unit = unit)

    fun select(id: String): Gym {
        val setup = setups.firstOrNull { it.id == id } ?: return this
        return copy(unit = setup.unit, selected = selected + (setup.unit to id))
    }

    fun addSetup(id: String, name: String, unit: WeightUnit): Gym {
        if (name.isBlank() || setups.any { it.id == id }) return this
        return copy(setups = setups + Setup.olympic(id, name.trim(), unit)).select(id)
    }

    fun rename(id: String, name: String): Gym {
        if (name.isBlank()) return this
        return copy(setups = setups.map { if (it.id == id) it.copy(name = name.trim()) else it })
    }

    /** Bir birimin son kurulumu silinemez; yoksa o birime geçilemezdi. */
    fun delete(id: String): Gym {
        val setup = setups.firstOrNull { it.id == id } ?: return this
        if (setups.count { it.unit == setup.unit } == 1) return this
        val remaining = setups - setup
        val replacement = remaining.first { it.unit == setup.unit }.id
        return copy(
            setups = remaining,
            selected = if (selected[setup.unit] == id) selected + (setup.unit to replacement) else selected,
        )
    }

    /** Silinen kurulumu eski sırasına koyar ve seçer. */
    fun restore(setup: Setup, index: Int): Gym {
        if (setups.any { it.id == setup.id }) return this
        val restored = setups.toMutableList().apply { add(index.coerceIn(0, size), setup) }
        return copy(setups = restored).select(setup.id)
    }

    fun update(setup: Setup): Gym = copy(setups = setups.map { if (it.id == setup.id) setup else it })

    companion object {
        private const val DEFAULT_KG = "olimpik-kg"
        private const val DEFAULT_LB = "olimpik-lb"

        fun default(): Gym = Gym(
            setups = listOf(
                Setup.olympic(DEFAULT_KG, "Olimpik Bar (kg)", WeightUnit.KG),
                Setup.olympic(DEFAULT_LB, "Olimpik Bar (lb)", WeightUnit.LB),
            ),
            unit = WeightUnit.KG,
            selected = mapOf(WeightUnit.KG to DEFAULT_KG, WeightUnit.LB to DEFAULT_LB),
        )
    }
}
