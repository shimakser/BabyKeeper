package by.shimakser.babykeeper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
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
import java.util.TimeZone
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

    suspend fun ensureReminders(
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ) {
        dataStore.edit { prefs ->
            val anchored = prefs.toBabyKeeperState().withIntervalAnchor(nowEpochMillis)
            prefs.storeAnchor(anchored.feedingDueAt)
            prefs.storeArmed(armedReminder(anchored, nowEpochMillis, timeZone))
        }
    }

    suspend fun saveFeedingSetup(
        mode: FeedingMode,
        interval: Duration,
        mealMinutes: List<Int>,
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ) {
        val stored = interval.coerceAtLeast(BabyKeeperDefaults.minimumInterval)
        dataStore.edit { prefs ->
            prefs[Keys.interval] = stored.inWholeMilliseconds
            prefs[Keys.feedingMode] = mode.name
            prefs[Keys.mealMinutes] = encodeMealMinutes(mealMinutes)
            val current = prefs.toBabyKeeperState()
            val feedingDueAt = when {
                !current.timerEnabled -> null
                mode == FeedingMode.INTERVAL -> nowEpochMillis + stored.inWholeMilliseconds
                else -> null
            }
            val planned = current.copy(feedingDueAt = feedingDueAt)
            prefs.storeAnchor(feedingDueAt)
            prefs.storeArmed(armedReminder(planned, nowEpochMillis, timeZone))
        }
    }

    suspend fun setFeedingEnabled(
        enabled: Boolean,
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.timerEnabled] = enabled
            val current = prefs.toBabyKeeperState()
            val feedingDueAt = when {
                !enabled -> null
                current.feedingMode == FeedingMode.INTERVAL ->
                    nowEpochMillis + current.interval.inWholeMilliseconds
                else -> null
            }
            val planned = current.copy(feedingDueAt = feedingDueAt)
            prefs.storeAnchor(feedingDueAt)
            prefs.storeArmed(armedReminder(planned, nowEpochMillis, timeZone))
        }
    }

    suspend fun saveSleepPeriods(
        periods: List<SleepPeriod>,
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.sleepPeriods] = encodeSleepPeriods(periods)
            val current = prefs.toBabyKeeperState()
            prefs.storeAnchor(current.feedingDueAt)
            prefs.storeArmed(armedReminder(current, nowEpochMillis, timeZone))
        }
    }

    suspend fun setSleepEnabled(
        enabled: Boolean,
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.sleepEnabled] = enabled
            val current = prefs.toBabyKeeperState()
            prefs.storeAnchor(current.feedingDueAt)
            prefs.storeArmed(armedReminder(current, nowEpochMillis, timeZone))
        }
    }

    suspend fun setAlertStyle(style: AlertStyle) {
        dataStore.edit { prefs ->
            prefs[Keys.alertStyle] = style.name
        }
    }

    suspend fun advanceReminder(
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ReminderKind? {
        var answered: ReminderKind? = null
        dataStore.edit { prefs ->
            val current = prefs.toBabyKeeperState()
            if (!canAnswer(current, nowEpochMillis)) return@edit
            answered = current.dueKind
            val advanced = stateAfterAnswer(current, nowEpochMillis, timeZone)
            prefs.storeAnchor(advanced.feedingDueAt)
            val armed = if (advanced.triggerAtEpochMillis != null && advanced.dueKind != null) {
                ArmedReminder(advanced.dueKind, advanced.triggerAtEpochMillis)
            } else {
                null
            }
            prefs.storeArmed(armed)
        }
        return answered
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
    val remindersReady = booleanPreferencesKey("reminder_plan_ready")
    val feedingMode = stringPreferencesKey("feeding_mode")
    val mealMinutes = stringPreferencesKey("feeding_minutes")
    val feedingDueAt = longPreferencesKey("feeding_due_at")
    val sleepEnabled = booleanPreferencesKey("sleep_enabled")
    val sleepPeriods = stringPreferencesKey("sleep_periods")
    val alertStyle = stringPreferencesKey("alert_style")
    val dueKind = stringPreferencesKey("due_kind")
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
    remindersReady = this[Keys.remindersReady],
    feedingModeName = this[Keys.feedingMode],
    mealMinutesStored = this[Keys.mealMinutes],
    sleepEnabled = this[Keys.sleepEnabled],
    sleepPeriodsStored = this[Keys.sleepPeriods],
    alertStyleName = this[Keys.alertStyle],
    dueKindName = this[Keys.dueKind],
    feedingDueAt = this[Keys.feedingDueAt],
)

private fun MutablePreferences.storeAnchor(feedingDueAt: Long?) {
    this[Keys.remindersReady] = true
    if (feedingDueAt == null) {
        remove(Keys.feedingDueAt)
    } else {
        this[Keys.feedingDueAt] = feedingDueAt
    }
}

private fun MutablePreferences.storeArmed(armed: ArmedReminder?) {
    if (armed == null) {
        remove(Keys.triggerAt)
        remove(Keys.dueKind)
    } else {
        this[Keys.triggerAt] = armed.atEpochMillis
        this[Keys.dueKind] = armed.kind.name
    }
}
