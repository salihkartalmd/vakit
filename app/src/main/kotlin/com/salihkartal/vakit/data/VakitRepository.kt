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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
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

    private val validPrayerKeys: Set<String> = PrayerType.entries.map { it.name }.toSet()

    fun decode(raw: String?): VakitState {
        if (raw.isNullOrBlank()) return VakitState()
        return runCatching {
            val element = sanitizeLegacyPrayerKeys(json.parseToJsonElement(raw))
            normalize(json.decodeFromJsonElement<VakitState>(element))
        }.getOrElse {
            VakitState()
        }
    }

    /**
     * Drops removed legacy prayer keys (such as VITIR from <= v1.4.1) from persisted JSON
     * before enum deserialization so existing 5-vakit daily logs and qaza counts upgrade
     * cleanly with zero data loss.
     */
    private fun sanitizeLegacyPrayerKeys(element: JsonElement): JsonElement {
        val root = element as? JsonObject ?: return element
        var modified = false
        val updatedRoot = LinkedHashMap<String, JsonElement>(root.size)

        for ((key, value) in root) {
            when {
                key == "qazaPool" && value is JsonObject -> {
                    val filtered = value.filterKeys { it in validPrayerKeys }
                    if (filtered.size != value.size) modified = true
                    updatedRoot[key] = JsonObject(filtered)
                }

                key == "dailyLogs" && value is JsonObject -> {
                    val filteredDays = LinkedHashMap<String, JsonElement>(value.size)
                    for ((dateKey, dayValue) in value) {
                        if (dayValue is JsonObject) {
                            val filteredDay = dayValue.filterKeys { it in validPrayerKeys }
                            if (filteredDay.size != dayValue.size) modified = true
                            if (filteredDay.isNotEmpty()) {
                                filteredDays[dateKey] = JsonObject(filteredDay)
                            } else if (dayValue.isNotEmpty()) {
                                modified = true
                            }
                        } else {
                            filteredDays[dateKey] = dayValue
                        }
                    }
                    updatedRoot[key] = JsonObject(filteredDays)
                }

                else -> updatedRoot[key] = value
            }
        }

        return if (modified) JsonObject(updatedRoot) else element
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
