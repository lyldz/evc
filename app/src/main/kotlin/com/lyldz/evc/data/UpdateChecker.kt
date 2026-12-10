package com.lyldz.evc.data

import com.lyldz.evc.domain.Update
import com.lyldz.evc.domain.latestUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val LATEST_RELEASE = "https://api.github.com/repos/lyldz/evc/releases/latest"
private const val TIMEOUT_MS = 8_000

/** Uygulamanın internet kullanan tek yeri. */
object UpdateChecker {

    /** Yayındaki en yeni sürüm; ulaşılamazsa ya da okunamazsa null. */
    suspend fun fetchLatest(): Update? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(LATEST_RELEASE).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "Evc-Android")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                latestUpdate(parseReleaseAssets(body))
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        }
    }
}
