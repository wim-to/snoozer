package to.wim.snoozer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import java.io.IOException

/**
 * A damaged file (the phone lost power mid-write, for example) starts over empty. Without this,
 * every later change would fail too, and the app would stay stuck until its data was cleared.
 */
internal fun startOverWhenDamaged() = ReplaceFileCorruptionHandler { emptyPreferences() }

/**
 * Reads again after a failed read. Until something was read, a file that keeps failing counts as
 * empty; after that the last values stand, so one hiccup never looks like "snoozing is off".
 */
internal fun Flow<Preferences>.retryingReads(
    waitMs: Long = 1_000,
    emptyAtFirst: Boolean = true,
): Flow<Preferences> =
    flow {
        var seen = false
        emitAll(
            onEach { seen = true }
                .retryWhen { error, _ ->
                    if (error !is IOException) return@retryWhen false
                    if (!seen && emptyAtFirst) emit(emptyPreferences())
                    delay(waitMs)
                    true
                },
        )
    }

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = DataFiles.DEVICE_STATE,
    corruptionHandler = startOverWhenDamaged(),
    // Versions 1.5.1 to 1.5.3 stored "Do later" items here; delete them once.
    produceMigrations = { listOf(RemoveKeysMigration(RemoveKeysMigration.DO_LATER_KEYS)) },
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = DataFiles.BACKED_UP_SETTINGS,
    corruptionHandler = startOverWhenDamaged(),
    // Settings used to live in the device-state file; move them over once.
    produceMigrations = { context -> listOf(MoveKeysMigration(context.dataStore, SnoozeRepository.SETTINGS_KEYS)) },
)

/**
 * Single source of truth for the snooze switch, user settings and the keys of notifications
 * this app has snoozed (needed to bring them back after the process was killed).
 *
 * The settings live in their own file, which Android backs up; the rest stays on this phone
 * (see [DataFiles]).
 */
class SnoozeRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val settingsStore: DataStore<Preferences>,
    scope: CoroutineScope,
) {
    constructor(context: Context, scope: CoroutineScope) :
        this(context.applicationContext.dataStore, context.applicationContext.settingsStore, scope)

    private val preferences: Flow<Preferences> = dataStore.data.retryingReads()
    private val settings: Flow<Preferences> = settingsStore.data.retryingReads()

    /** `null` until the stored value has been read for the first time. */
    val snoozeEnabled: StateFlow<Boolean?> =
        preferences
            .map { it[SNOOZE_ENABLED] ?: false }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, null)

    /** When snoozing was switched on, or null when it is off or that isn't known. */
    val snoozingSince: StateFlow<Long?> =
        preferences
            .map { it[SNOOZING_SINCE] }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, null)

    /** The snoozed keys that were still on the list when snoozing was last switched on. */
    val leftoverKeys: StateFlow<Set<String>> =
        preferences
            .map { it[LEFTOVER_KEYS].orEmpty() }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, emptySet())

    val toastEnabled: StateFlow<Boolean> =
        settings
            .map { it[TOAST_ENABLED] ?: false }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, false)

    /** Whether to show the persistent "Snoozing notifications" notification while snoozing. */
    val indicatorEnabled: StateFlow<Boolean> =
        settings
            .map { it[INDICATOR_ENABLED] ?: false }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, false)

    suspend fun setIndicatorEnabled(enabled: Boolean) {
        settingsStore.edit { it[INDICATOR_ENABLED] = enabled }
    }

    /** Opt-in (Android 15+): turn on Snoozer's own mode (Settings › Modes) while snoozing. */
    val modeEnabled: StateFlow<Boolean> =
        settings
            .map { it[MODE_ENABLED] ?: false }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, false)

    suspend fun setModeEnabled(enabled: Boolean) {
        settingsStore.edit { it[MODE_ENABLED] = enabled }
    }

    /** Custom name for Snoozer's mode; empty means the app name. */
    val modeName: StateFlow<String> =
        settings
            .map { it[MODE_NAME].orEmpty() }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, "")

    data class CueSettings(
        val indicator: Boolean,
        val mode: Boolean,
        val modeName: String,
    )

    /**
     * What to show while snoozing, null until the settings file has been read. What applies it
     * waits for this: acting on the not-yet-loaded "off" would take the persistent notification
     * and the user's mode away for a moment each time the app starts.
     */
    val cueSettings: StateFlow<CueSettings?> =
        settings
            .map { CueSettings(it[INDICATOR_ENABLED] ?: false, it[MODE_ENABLED] ?: false, it[MODE_NAME].orEmpty()) }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun setModeName(name: String) {
        settingsStore.edit { it[MODE_NAME] = name.trim() }
    }

    /** Experimental: snooze while Pixel Bedtime is on (needs adb-granted permissions). */
    val followBedtime: StateFlow<Boolean> =
        preferences
            .map { it[FOLLOW_BEDTIME] ?: false }
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, false)

    suspend fun setFollowBedtime(enabled: Boolean) {
        dataStore.edit {
            it[FOLLOW_BEDTIME] = enabled
            // Start fresh: the first check after enabling counts as a change. A snooze that Bedtime
            // started stays its own, so switched off and on again it still ends with Bedtime.
            it.remove(BEDTIME_LAST_ACTIVE)
        }
    }

    /**
     * Applies a Bedtime reading. Acts only when Bedtime changes, so a manual snooze or
     * unsnooze during Bedtime is respected, and only undoes a snooze the sync started itself.
     */
    suspend fun onBedtimeReading(active: Boolean) {
        dataStore.edit {
            // A reading that was still under way when Follow Bedtime was switched off.
            if (it[FOLLOW_BEDTIME] != true) return@edit
            val last = it[BEDTIME_LAST_ACTIVE]
            it[BEDTIME_LAST_ACTIVE] = active
            if (last == active) return@edit
            val snoozed = it[SNOOZE_ENABLED] ?: false
            if (active && !snoozed) {
                it.setSnooze(true)
                it[BEDTIME_SNOOZED] = true
            } else if (!active) {
                if (it[BEDTIME_SNOOZED] == true && snoozed) it.setSnooze(false)
                it.remove(BEDTIME_SNOOZED)
            }
        }
    }

    /** Snoozing on ends the wait of older keys: the next unsnooze starts it again. */
    private fun MutablePreferences.setSnooze(on: Boolean) {
        if (!on) {
            remove(SNOOZING_SINCE)
            remove(LEFTOVER_KEYS)
        } else if (this[SNOOZE_ENABLED] != true) {
            this[SNOOZING_SINCE] = System.currentTimeMillis()
            this[LEFTOVER_KEYS] = this[SNOOZED_KEYS].orEmpty()
        }
        this[SNOOZE_ENABLED] = on
        if (on) remove(SNOOZED_KEYS_WAIT_UNTIL)
    }

    /** A manual change (app, tile, shortcut, Tasker): the Bedtime sync no longer owns the snooze. */
    suspend fun setSnoozeEnabled(enabled: Boolean) {
        dataStore.edit {
            it.setSnooze(enabled)
            it.remove(BEDTIME_SNOOZED)
        }
    }

    /** Atomically flips the switch and returns the new value. */
    suspend fun toggleSnooze(): Boolean {
        var newValue = false
        dataStore.edit {
            newValue = !(it[SNOOZE_ENABLED] ?: false)
            it.setSnooze(newValue)
            it.remove(BEDTIME_SNOOZED)
        }
        return newValue
    }

    /** Theme settings; `null` until read, so the first frame never shows the wrong theme. */
    val appearance: StateFlow<Appearance?> =
        settings
            .map { p ->
                Appearance(
                    themeMode = ThemeMode.entries.firstOrNull { it.name == p[THEME_MODE] } ?: ThemeMode.System,
                    dynamicColor = p[DYNAMIC_COLOR] ?: false,
                )
            }.distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun setThemeMode(mode: ThemeMode) {
        settingsStore.edit { it[THEME_MODE] = mode.name }
    }

    /** Wallpaper colours (Android 12+) instead of the app's own palette. */
    suspend fun setDynamicColor(enabled: Boolean) {
        settingsStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    suspend fun setToastEnabled(enabled: Boolean) {
        settingsStore.edit { it[TOAST_ENABLED] = enabled }
    }

    /** What is really stored: an empty stand-in here would leave notifications hidden. */
    private suspend fun stored(): Preferences = dataStore.data.retryingReads(emptyAtFirst = false).first()

    suspend fun isSnoozeStored(): Boolean = stored()[SNOOZE_ENABLED] ?: false

    suspend fun snoozedKeys(): Set<String> = stored()[SNOOZED_KEYS].orEmpty()

    /** [stillSnoozed] asks Android what it holds; only called when the list has grown too long. */
    suspend fun addSnoozedKeys(
        keys: Set<String>,
        stillSnoozed: () -> Set<String>,
    ) {
        dataStore.edit {
            it[SNOOZED_KEYS] = SnoozedKeys.add(it[SNOOZED_KEYS].orEmpty(), keys, stillSnoozed)
            // A new snooze runs longer than any earlier one.
            it.remove(SNOOZED_KEYS_WAIT_UNTIL)
        }
    }

    /**
     * Forgets [keys]. Keys that stay are waiting for their notification to come back (see
     * [to.wim.snoozer.service.RestoreRun.plan]); [waitUntil] is when the last of them stops
     * mattering, kept from the first time so waiting never gets longer.
     */
    suspend fun forgetSnoozedKeys(
        keys: Set<String>,
        waitUntil: Long? = null,
    ) {
        dataStore.edit {
            val left = it[SNOOZED_KEYS].orEmpty() - keys
            if (left.isEmpty()) {
                it.remove(SNOOZED_KEYS)
                it.remove(SNOOZED_KEYS_WAIT_UNTIL)
            } else {
                it[SNOOZED_KEYS] = left
                if (waitUntil != null && it[SNOOZED_KEYS_WAIT_UNTIL] == null) it[SNOOZED_KEYS_WAIT_UNTIL] = waitUntil
            }
        }
    }

    /** Whether the keys still remembered have waited past [now]: their snooze has run out. */
    suspend fun snoozedKeysExpired(now: Long): Boolean = stored()[SNOOZED_KEYS_WAIT_UNTIL]?.let { now > it } ?: false

    companion object {
        private val SNOOZE_ENABLED = booleanPreferencesKey("snooze_enabled")
        private val SNOOZING_SINCE = longPreferencesKey("snoozing_since")
        private val LEFTOVER_KEYS = stringSetPreferencesKey("leftover_keys")
        private val TOAST_ENABLED = booleanPreferencesKey("toast_enabled")
        private val INDICATOR_ENABLED = booleanPreferencesKey("indicator_enabled")
        private val MODE_ENABLED = booleanPreferencesKey("dim_enabled") // Historical key name.
        private val MODE_NAME = stringPreferencesKey("mode_name")
        private val FOLLOW_BEDTIME = booleanPreferencesKey("follow_bedtime")
        private val BEDTIME_LAST_ACTIVE = booleanPreferencesKey("bedtime_last_active")
        private val BEDTIME_SNOOZED = booleanPreferencesKey("bedtime_snoozed")
        private val SNOOZED_KEYS = stringSetPreferencesKey("snoozed_keys")
        private val SNOOZED_KEYS_WAIT_UNTIL = longPreferencesKey("snoozed_keys_wait_until")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")

        /** Moved to the backed-up settings file. Follow Bedtime stays: it needs adb set-up per phone. */
        internal val SETTINGS_KEYS: Set<Preferences.Key<*>> =
            setOf(TOAST_ENABLED, INDICATOR_ENABLED, MODE_ENABLED, MODE_NAME, THEME_MODE, DYNAMIC_COLOR)
    }
}
