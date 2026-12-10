package com.lyldz.evc.domain

/** Arayüzde seçilebilen RPE değerleri: 5.0–10.0, 0.5 adım (RIR 0–5). */
val RPE_STEPS: List<Double> = (10..20).map { it / 2.0 }

fun rirFromRpe(rpe: Double): Double = 10 - rpe

fun rpeFromRir(rir: Double): Double = 10 - rir
