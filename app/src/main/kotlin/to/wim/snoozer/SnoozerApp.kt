package to.wim.snoozer

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ShortcutManager
import android.service.notification.NotificationListenerService
import android.service.quicksettings.TileService
import android.util.Log
import to.wim.snoozer.data.SnoozeRepository
import to.wim.snoozer.service.NotificationAccess
import to.wim.snoozer.service.SnoozeIndicator
import to.wim.snoozer.service.SnoozeListenerService
import to.wim.snoozer.service.SnoozeMode
import to.wim.snoozer.tile.SnoozeTileService
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.io.File

class SnoozerApp : Application() {
    /** Process-wide scope for work that must outlive a single screen, receiver or tile click. */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + LoggingExceptionHandler)

    val repository: SnoozeRepository by lazy { SnoozeRepository(this, appScope) }

    override fun onCreate() {
        super.onCreate()
        SnoozeIndicator.createChannel(this)
        // 1.5.7 published its shortcut from code; without this it would show twice.
        getSystemService(ShortcutManager::class.java)?.removeAllDynamicShortcuts()
        removeDoLaterLeftovers()
        appScope.launch {
            repository.snoozeEnabled.filterNotNull().collect { onSnoozeStateChanged() }
        }
        appScope.launch {
            combine(
                repository.snoozeEnabled.filterNotNull(),
                repository.indicatorEnabled,
                repository.modeSettings.filterNotNull(),
            ) { _, _, _ -> }
                .collect { refreshSnoozeCues() }
        }
    }

    /**
     * Versions 1.5.1 to 1.5.3 had a "Do later" feature. Deleting its notification channel also
     * removes its notifications; its icons lived in the no-backup folder. Its stored items are
     * deleted by [to.wim.snoozer.data.RemoveKeysMigration].
     */
    private fun removeDoLaterLeftovers() {
        runCatching { getSystemService(NotificationManager::class.java)?.deleteNotificationChannel("later") }
        appScope.launch(Dispatchers.IO) { File(noBackupFilesDir, "later_icons").deleteRecursively() }
    }

    /** True while the persistent "Snoozing notifications" notification should be visible. */
    fun indicatorWanted(): Boolean =
        repository.snoozeEnabled.value == true &&
            repository.indicatorEnabled.value &&
            NotificationAccess.isGranted(this)

    /**
     * Shows or hides the persistent notification and the optional Snoozer mode. Also called when the app resumes, because
     * notification permission or access may have changed in Settings meanwhile.
     */
    @Synchronized // Called from several threads: the last one in must act on the newest state.
    fun refreshSnoozeCues() {
        // Not read yet is not "off": acting on it would take the notification away for a moment.
        if (repository.snoozeEnabled.value == null) return
        SnoozeIndicator.update(this, indicatorWanted())
        // Until the settings are read, leave the mode as it is (see SnoozeRepository.modeSettings).
        val (modeEnabled, modeName) = repository.modeSettings.value ?: return
        SnoozeMode.apply(
            this,
            enabled = modeEnabled,
            active = repository.snoozeEnabled.value == true && NotificationAccess.isGranted(this),
            name = modeName,
        )
    }

    /** Keeps every surface (tile, listener) in sync no matter where the toggle came from. */
    private fun onSnoozeStateChanged() {
        runCatching {
            TileService.requestListeningState(
                this,
                ComponentName(this, SnoozeTileService::class.java),
            )
        }
        if (NotificationAccess.isGranted(this)) {
            // No-op when the listener is already bound; revives it if the system dropped it.
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(this, SnoozeListenerService::class.java),
                )
            }
        }
    }
}

/**
 * Background work here is best effort (a failed preference write must not crash the app, e.g.
 * when storage is full), so failures are logged instead of propagated.
 */
val LoggingExceptionHandler =
    CoroutineExceptionHandler { _, error ->
        Log.w("Snoozer", "Background task failed", error)
    }

val Context.snoozerApp: SnoozerApp
    get() = applicationContext as SnoozerApp
