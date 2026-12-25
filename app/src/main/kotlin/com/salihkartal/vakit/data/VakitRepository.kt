package com.salihkartal.vakit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.vakitDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vakit_state_store",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal object VakitStateCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun decode(raw: String?): VakitState {
        if (raw.isNullOrBlank()) return VakitState()
        return runCatching {
            normalize(json.decodeFromString<VakitState>(raw))
        }.getOrElse {
            VakitState()
        }
    }

    fun encode(state: VakitState): String {
        return json.encodeToString(normalize(state))
    }

    fun normalize(state: VakitState): VakitState {
        val normalizedPool = PrayerType.ordered.associateWith { prayer ->
            (state.qazaPool[prayer] ?: 0).coerceAtLeast(0)
        }
        return state.copy(
            qazaPool = normalizedPool,
            qazaCompletedTodayCount = state.qazaCompletedTodayCount.coerceAtLeast(0),
            totalQazaCompletedAllTime = state.totalQazaCompletedAllTime.coerceAtLeast(0),
            reminderHour = state.reminderHour.coerceIn(0, 23),
            reminderMinute = state.reminderMinute.coerceIn(0, 59),
        )
    }
}

class VakitRepository(private val context: Context) {

    private val stateKey = stringPreferencesKey("vakit_state_json")

    private val safePreferencesFlow: Flow<Preferences> = context.vakitDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val stateFlow: Flow<VakitState> = safePreferencesFlow.map { prefs ->
        VakitStateCodec.decode(prefs[stateKey])
    }

    suspend fun getSnapshot(): VakitState {
        val prefs = safePreferencesFlow.first()
        return VakitStateCodec.decode(prefs[stateKey])
    }

    suspend fun updateState(transform: (VakitState) -> VakitState): VakitState {
        var resultingState = VakitState()
        context.vakitDataStore.edit { prefs ->
            val current = VakitStateCodec.decode(prefs[stateKey])
            resultingState = VakitStateCodec.normalize(transform(current))
            prefs[stateKey] = VakitStateCodec.encode(resultingState)
        }
        return resultingState
    }
}
