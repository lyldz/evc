package com.lyldz.evc.domain

/** Profil alanlarının kabul edilen sınırları. */
const val MIN_AGE = 10
const val MAX_AGE = 100
const val MIN_BODY_WEIGHT_KG = 20.0
const val MAX_BODY_WEIGHT_KG = 500.0

const val MIN_BIRTH_YEAR = 1900
const val MAX_BIRTH_YEAR = 2100

enum class Gender(val label: String) { MALE("Erkek"), FEMALE("Kadın") }

/** Tahmini güç skalası seviyeleri (düşükten yükseğe). */
enum class StrengthLevel(val label: String) {
    BEGINNER("Başlangıç"),
    NOVICE("Acemi"),
    INTERMEDIATE("Orta"),
    ADVANCED("İleri"),
    ELITE("Elit"),
}

/** Güç skalası uygulanan hareketler; [TOTAL] bench + squat + deadlift toplamıdır. */
enum class StrengthLift(val title: String) {
    BENCH("Bench"),
    SQUAT("Squat"),
    DEADLIFT("Deadlift"),
    TOTAL("Toplam"),
}

/** Doğum yılından yaş; makul aralık dışındaysa null. */
fun ageFromBirthYear(birthYear: Int, currentYear: Int): Int? =
    (currentYear.toLong() - birthYear.toLong()).takeIf { it in MIN_AGE..MAX_AGE }?.toInt()

private data class AgePoint(val age: Int, val factor: Double)

// Yaş eğrileri 18-29 yaşını 1.0 kabul eder; ara yaşlar doğrusal enterpolasyonla
// hesaplanır. Böylece 45, 46 gibi aralık ortası yaşlarda boşluk kalmaz.
private val MALE_AGE_CURVE = listOf(
    AgePoint(10, 0.50),
    AgePoint(14, 0.70),
    AgePoint(17, 0.88),
    AgePoint(18, 1.00),
    AgePoint(29, 1.00),
    AgePoint(30, 0.97),
    AgePoint(35, 0.93),
    AgePoint(40, 0.88),
    AgePoint(45, 0.83),
    AgePoint(50, 0.77),
    AgePoint(55, 0.70),
    AgePoint(60, 0.63),
    AgePoint(65, 0.56),
    AgePoint(70, 0.49),
    AgePoint(75, 0.43),
    AgePoint(80, 0.37),
    AgePoint(85, 0.32),
    AgePoint(90, 0.28),
    AgePoint(95, 0.25),
    AgePoint(100, 0.22),
)

private val FEMALE_AGE_CURVE = listOf(
    AgePoint(10, 0.50),
    AgePoint(14, 0.68),
    AgePoint(17, 0.85),
    AgePoint(18, 1.00),
    AgePoint(29, 1.00),
    AgePoint(30, 0.98),
    AgePoint(35, 0.94),
    AgePoint(40, 0.90),
    AgePoint(45, 0.85),
    AgePoint(50, 0.80),
    AgePoint(55, 0.74),
    AgePoint(60, 0.68),
    AgePoint(65, 0.61),
    AgePoint(70, 0.54),
    AgePoint(75, 0.48),
    AgePoint(80, 0.42),
    AgePoint(85, 0.37),
    AgePoint(90, 0.32),
    AgePoint(95, 0.28),
    AgePoint(100, 0.25),
)

private fun interpolateAgeFactor(curve: List<AgePoint>, age: Int): Double {
    if (age <= curve.first().age) return curve.first().factor
    if (age >= curve.last().age) return curve.last().factor
    for (index in 0 until curve.lastIndex) {
        val low = curve[index]
        val high = curve[index + 1]
        if (age in low.age..high.age) {
            val span = high.age - low.age
            if (span == 0) return low.factor
            val progress = (age - low.age).toDouble() / span
            return low.factor + (high.factor - low.factor) * progress
        }
    }
    return curve.last().factor
}

/**
 * Görece güç yaş katsayısı: 18-29 yaş referans alınır.
 * Cinsiyet verilmezse erkek/kadın eğrilerinin ortalaması kullanılır.
 * Katsayı yalnızca tahmini karşılaştırma içindir, resmi bir standart değildir.
 */
fun relativeStrengthAgeFactor(age: Int, gender: Gender? = null): Double? {
    if (age !in MIN_AGE..MAX_AGE) return null
    val male = interpolateAgeFactor(MALE_AGE_CURVE, age)
    val female = interpolateAgeFactor(FEMALE_AGE_CURVE, age)
    return when (gender) {
        Gender.MALE -> male
        Gender.FEMALE -> female
        null -> (male + female) / 2.0
    }
}

/** En iyi 1RM'nin vücut ağırlığına oranı (vücut ağırlığı başına kat). */
fun relativeStrength(oneRepMaxKg: Double, bodyWeightKg: Double): Double? {
    if (!oneRepMaxKg.isFinite() || oneRepMaxKg <= 0) return null
    if (!bodyWeightKg.isFinite() || bodyWeightKg !in MIN_BODY_WEIGHT_KG..MAX_BODY_WEIGHT_KG) return null
    return oneRepMaxKg / bodyWeightKg
}

/** Yaşa ve cinsiyete göre düzeltilmiş görece güç oranı. */
fun ageAdjustedRelativeStrength(ratio: Double, age: Int, gender: Gender? = null): Double? {
    if (!ratio.isFinite() || ratio <= 0) return null
    val factor = relativeStrengthAgeFactor(age, gender) ?: return null
    return ratio / factor
}

private val STRENGTH_THRESHOLDS: Map<Gender, Map<StrengthLift, List<Double>>> = mapOf(
    Gender.MALE to mapOf(
        StrengthLift.BENCH to listOf(0.50, 0.75, 1.00, 1.35, 1.70),
        StrengthLift.SQUAT to listOf(0.75, 1.00, 1.50, 2.00, 2.50),
        StrengthLift.DEADLIFT to listOf(1.00, 1.25, 1.75, 2.35, 2.90),
        StrengthLift.TOTAL to listOf(2.25, 3.00, 4.25, 5.70, 7.10),
    ),
    Gender.FEMALE to mapOf(
        StrengthLift.BENCH to listOf(0.30, 0.45, 0.65, 0.90, 1.15),
        StrengthLift.SQUAT to listOf(0.50, 0.75, 1.10, 1.50, 1.90),
        StrengthLift.DEADLIFT to listOf(0.65, 0.90, 1.30, 1.75, 2.20),
        StrengthLift.TOTAL to listOf(1.45, 2.10, 3.05, 4.15, 5.25),
    ),
)

/** [Lift] hareketini güç skalası hareketine çevirir; OHP skalada yoktur. */
fun Lift.toStrengthLift(): StrengthLift? = when (this) {
    Lift.BENCH -> StrengthLift.BENCH
    Lift.SQUAT -> StrengthLift.SQUAT
    Lift.DEADLIFT -> StrengthLift.DEADLIFT
    Lift.OHP -> null
}

/**
 * Vücut ağırlığı başına orana ([ratio]) göre tahmini güç seviyesi.
 * Oran önce cinsiyet ve yaşa göre düzeltilir; ilk eşiğin altı [StrengthLevel.BEGINNER] sayılır.
 * Eşikler tahmini karşılaştırma içindir, resmi bir standart değildir.
 */
fun strengthLevel(ratio: Double, lift: StrengthLift, age: Int, gender: Gender): StrengthLevel? {
    if (!ratio.isFinite() || ratio <= 0) return null
    val factor = relativeStrengthAgeFactor(age, gender) ?: return null
    val adjusted = ratio / factor
    val thresholds = STRENGTH_THRESHOLDS.getValue(gender).getValue(lift)
    val index = thresholds.indexOfLast { adjusted >= it }
    return StrengthLevel.entries[index.coerceAtLeast(0)]
}
