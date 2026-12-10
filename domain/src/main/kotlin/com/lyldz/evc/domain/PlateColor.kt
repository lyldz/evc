package com.lyldz.evc.domain

/** IPF renk sınıfları; arayüz bunları gerçek renge çevirir. */
enum class PlateColor { RED, BLUE, YELLOW, GREEN, WHITE, DARK, GREY }

/** Her sınıfın alt sınırı, ağırdan hafife. lb sınırları standart lb plaka renklerine denktir. */
private val KG_FLOORS = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5)
private val LB_FLOORS = listOf(55.0, 45.0, 35.0, 25.0, 10.0, 5.0)

fun plateColor(weight: Double, unit: WeightUnit): PlateColor {
    val floors = if (unit == WeightUnit.KG) KG_FLOORS else LB_FLOORS
    val index = floors.indexOfFirst { weight >= it }
    return if (index < 0) PlateColor.GREY else PlateColor.entries[index]
}
