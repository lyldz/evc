package com.lyldz.evc.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import org.json.JSONException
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

    /** Diske yazıldıysa true; hata olursa false döner ve bir sonraki değişiklikte yeniden denenir. */
    suspend fun save(data: AppData): Boolean =
        try {
            context.store.edit { it[APP_KEY] = AppDataCodec.encode(data) }
            true
        } catch (_: IOException) {
            false
        } catch (_: JSONException) {
            false
        }
}
