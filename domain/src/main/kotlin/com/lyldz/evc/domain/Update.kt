package com.lyldz.evc.domain

data class ReleaseAsset(val name: String, val url: String)

data class Update(val version: String, val url: String)

private val VERSION = Regex("""(\d+)\.(\d+)""")
private val APK_NAME = Regex("""Evc-v(\d+\.\d+)\.apk""")

private fun parseVersion(text: String): Pair<Int, Int>? {
    val match = VERSION.matchEntire(text) ?: return null
    val major = match.groupValues[1].toIntOrNull() ?: return null
    val minor = match.groupValues[2].toIntOrNull() ?: return null
    return major to minor
}

private val versionOrder = compareBy<Pair<Int, Int>>({ it.first }, { it.second })

fun isNewerVersion(candidate: String, current: String): Boolean {
    val new = parseVersion(candidate) ?: return false
    val old = parseVersion(current) ?: return false
    return versionOrder.compare(new, old) > 0
}

/** Yayındaki `Evc-v<sürüm>.apk` dosyalarından en yenisi. */
fun latestUpdate(assets: List<ReleaseAsset>): Update? =
    assets.mapNotNull { asset ->
        val version = APK_NAME.matchEntire(asset.name)?.groupValues?.get(1) ?: return@mapNotNull null
        parseVersion(version)?.let { it to Update(version, asset.url) }
    }.maxWithOrNull(compareBy(versionOrder) { it.first })?.second
