package com.lyldz.evc.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.store by preferencesDataStore(
    name = "evc",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

private val APP_KEY = stringPreferencesKey("app")

/** Tüm tercihler, kurulumlar ve kayıtlar tek bir JSON değeri olarak saklanır. */
class AppRepository(private val context: Context) {

    suspend fun load(): AppData {
        val preferences = context.store.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()
        return AppDataCodec.decode(preferences[APP_KEY])
    }

    suspend fun save(data: AppData) {
        try {
            context.store.edit { it[APP_KEY] = AppDataCodec.encode(data) }
        } catch (_: IOException) {
            // Disk yazılamadı; bir sonraki değişiklikte yeniden denenir.
        }
    }
}
