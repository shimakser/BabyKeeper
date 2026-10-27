package by.shimakser.babykeeper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

val Context.babyKeeperDataStore: DataStore<Preferences> by preferencesDataStore(name = "baby_keeper")

class BabyKeeperRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val state: Flow<BabyKeeperState> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences -> preferences.toBabyKeeperState() }

    suspend fun ensureTimerStarted(nowEpochMillis: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            if (prefs[Keys.timerEnabled] == false) {
                prefs.remove(Keys.triggerAt)
                return@edit
            }
            if (prefs[Keys.triggerAt] == null) {
                val interval = storedInterval(prefs[Keys.interval])
                prefs[Keys.triggerAt] = nowEpochMillis + interval.inWholeMilliseconds
            }
        }
    }

    suspend fun startTimer(nowEpochMillis: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            val interval = storedInterval(prefs[Keys.interval])
            prefs[Keys.timerEnabled] = true
            prefs[Keys.triggerAt] = nowEpochMillis + interval.inWholeMilliseconds
        }
    }

    suspend fun stopTimer() {
        dataStore.edit { prefs ->
            prefs[Keys.timerEnabled] = false
            prefs.remove(Keys.triggerAt)
        }
    }

    suspend fun setInterval(interval: Duration) {
        val stored = interval.coerceAtLeast(BabyKeeperDefaults.minimumInterval)
        dataStore.edit { prefs ->
            prefs[Keys.interval] = stored.inWholeMilliseconds
        }
    }

    suspend fun setIntervalAndRestart(
        interval: Duration,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ) {
        val stored = interval.coerceAtLeast(BabyKeeperDefaults.minimumInterval)
        dataStore.edit { prefs ->
            prefs[Keys.interval] = stored.inWholeMilliseconds
            if (prefs[Keys.timerEnabled] == false) {
                prefs.remove(Keys.triggerAt)
            } else {
                prefs[Keys.triggerAt] = nowEpochMillis + stored.inWholeMilliseconds
            }
        }
    }

    suspend fun setTriggerAtEpochMillis(triggerAtEpochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.triggerAt] = triggerAtEpochMillis
        }
    }

    suspend fun setSound(sound: AmbientSound?) {
        dataStore.edit { prefs ->
            if (sound == null) {
                prefs.remove(Keys.sound)
            } else {
                prefs[Keys.sound] = sound.name
            }
        }
    }

    suspend fun setVolume(volume: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.volume] = sanitizeFraction(volume, BabyKeeperDefaults.volume)
        }
    }

    suspend fun setNightColorArgb(colorArgb: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.nightColor] = colorArgb
        }
    }

    suspend fun setNightBrightness(brightness: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.nightBrightness] = storedNightBrightness(brightness)
        }
    }

    suspend fun setNightLight(colorArgb: Int, brightness: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.nightColor] = colorArgb
            prefs[Keys.nightBrightness] = storedNightBrightness(brightness)
        }
    }

    val events: Flow<List<CareEvent>> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences -> decodeCareEvents(preferences[Keys.careEvents]) }

    suspend fun markFed(nowEpochMillis: Long = System.currentTimeMillis()) {
        updateEvents(nowEpochMillis) { events, now ->
            applyFed(events, now, nextEventId(events, now))
        }
    }

    suspend fun markAsleep(nowEpochMillis: Long = System.currentTimeMillis()) {
        updateEvents(nowEpochMillis) { events, now ->
            applyAsleep(events, now, nextEventId(events, now))
        }
    }

    suspend fun markAwake(nowEpochMillis: Long = System.currentTimeMillis()) {
        updateEvents(nowEpochMillis) { events, now ->
            applyAwake(events, now)
        }
    }

    suspend fun saveFeeding(id: Long?, atEpochMillis: Long, nowEpochMillis: Long = System.currentTimeMillis()) {
        updateEvents(nowEpochMillis) { events, now ->
            applyFeedingEdit(events, id, atEpochMillis, nextEventId(events, now))
        }
    }

    suspend fun saveSleep(
        id: Long?,
        startEpochMillis: Long,
        endEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ) {
        updateEvents(nowEpochMillis) { events, now ->
            applySleepEdit(events, id, startEpochMillis, endEpochMillis, nextEventId(events, now))
        }
    }

    suspend fun deleteEvent(id: Long) {
        dataStore.edit { prefs ->
            val events = decodeCareEvents(prefs[Keys.careEvents])
            prefs[Keys.careEvents] = encodeCareEvents(withoutEvent(events, id))
        }
    }

    private suspend fun updateEvents(
        nowEpochMillis: Long,
        transform: (List<CareEvent>, Long) -> List<CareEvent>,
    ) {
        dataStore.edit { prefs ->
            val events = decodeCareEvents(prefs[Keys.careEvents])
            prefs[Keys.careEvents] = encodeCareEvents(transform(events, nowEpochMillis))
        }
    }
}

private object Keys {
    val interval = longPreferencesKey("interval_millis")
    val timerEnabled = booleanPreferencesKey("timer_enabled")
    val triggerAt = longPreferencesKey("trigger_at_epoch_millis")
    val sound = stringPreferencesKey("sound")
    val volume = floatPreferencesKey("volume")
    val nightColor = intPreferencesKey("night_color_argb")
    val nightBrightness = floatPreferencesKey("night_brightness")
    val careEvents = stringPreferencesKey("care_events")
}

private fun Preferences.toBabyKeeperState(): BabyKeeperState = babyKeeperStateFromStored(
    intervalMillis = this[Keys.interval],
    timerEnabled = this[Keys.timerEnabled],
    triggerAtEpochMillis = this[Keys.triggerAt],
    soundName = this[Keys.sound],
    volume = this[Keys.volume],
    nightColorArgb = this[Keys.nightColor],
    nightBrightness = this[Keys.nightBrightness],
)
