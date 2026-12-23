package to.wim.snoozer.service

import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import to.wim.snoozer.LoggingExceptionHandler
import to.wim.snoozer.bedtime.BedtimeMonitor
import to.wim.snoozer.snoozerApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Snoozes every incoming (and already visible) notification while snoozing is switched on, and
 * brings them all back as soon as it is switched off.
 *
 * The platform has no "snooze forever" or public "unsnooze" call, so:
 *  - notifications are snoozed for [SNOOZE_DURATION_MS] and simply snoozed again if they come
 *    back while snoozing is still on;
 *  - to restore them, each snoozed key is re-snoozed for [RESTORE_DELAY_MS], which makes the
 *    system repost it almost immediately.
 */
class SnoozeListenerService : NotificationListenerService() {
    private val repository get() = snoozerApp.repository

    private var scope: CoroutineScope? = null
    private lateinit var toaster: SnoozeToaster

    private var bedtimeReceiver: BroadcastReceiver? = null
    private var bedtimeCheck: Job? = null

    /** In-memory mirror of the persisted keys; used to avoid repeat toasts on re-snooze. */
    private val trackedKeys = HashSet<String>()

    /** The last write to the persisted keys; each one waits for the one before it. */
    private var keyWrites: Job? = null

    /** One restore at a time: a retry must not run through a restore that is still going. */
    private val restoring = Mutex()

    /** Keys are left after a restore: their notifications may still turn up snoozed. */
    private var keysWaiting = false
    private var waitingCheck: Job? = null

    override fun onCreate() {
        super.onCreate()
        toaster = SnoozeToaster(this)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        scope?.cancel()
        // A reconnect starts the Bedtime watch again, so a change missed while away is read now.
        stopBedtimeWatch()
        val connectedScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + LoggingExceptionHandler)
        scope = connectedScope
        connectedScope.launch {
            keyWrites?.join()
            trackedKeys.clear()
            trackedKeys += repository.snoozedKeys()
            repository.snoozeEnabled.filterNotNull().collect { enabled ->
                try {
                    if (enabled) snoozeAllActive() else restoreSnoozed()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: RuntimeException) {
                    // Android or a phone maker's build refused a call; the next change tries again.
                }
            }
        }
        // The app's warning and the tile depend on whether this listener is connected.
        snoozerApp.refreshSnoozeCues()
        connectedScope.launch {
            repository.followBedtime.collect { follow ->
                if (follow) startBedtimeWatch() else stopBedtimeWatch()
            }
        }
    }

    override fun onListenerDisconnected() {
        stopBedtimeWatch()
        scope?.cancel()
        scope = null
        snoozerApp.refreshSnoozeCues()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        stopBedtimeWatch()
        scope?.cancel()
        scope = null
        toaster.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification?,
        rankingMap: RankingMap?,
    ) {
        if (sbn == null || scope == null) return
        if (repository.snoozeEnabled.value == true) remember(setOfNotNull(snooze(sbn))) else checkWaitingKeys()
    }

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        if (bedtimeReceiver != null) scheduleBedtimeCheck()
    }

    /**
     * Follow Bedtime: no polling. The already-running listener re-checks only when Do Not Disturb
     * or a mode changes (including Bedtime starting while DND is already on, which changes the
     * policy), when the screen turns on, and once when watching starts.
     */
    private fun startBedtimeWatch() {
        if (bedtimeReceiver != null) return
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    scheduleBedtimeCheck()
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_CHANGED)
                addAction(ACTION_CONSOLIDATED_POLICY_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
            }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        bedtimeReceiver = receiver
        scheduleBedtimeCheck()
    }

    private fun stopBedtimeWatch() {
        bedtimeCheck?.cancel()
        bedtimeReceiver?.let { runCatching { unregisterReceiver(it) } }
        bedtimeReceiver = null
    }

    /** Debounced: modes change in several steps, so read twice and act only if both agree. */
    private fun scheduleBedtimeCheck() {
        val currentScope = scope ?: return
        bedtimeCheck?.cancel()
        bedtimeCheck =
            currentScope.launch {
                delay(BEDTIME_SETTLE_MS)
                val first = BedtimeMonitor.read(this@SnoozeListenerService)
                if (first != BedtimeMonitor.Status.On && first != BedtimeMonitor.Status.Off) return@launch
                delay(BEDTIME_SETTLE_MS)
                val second = BedtimeMonitor.read(this@SnoozeListenerService)
                if (second == first) repository.onBedtimeReading(active = first == BedtimeMonitor.Status.On)
            }
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification?,
        rankingMap: RankingMap?,
        reason: Int,
    ) {
        if (repository.snoozeEnabled.value == false) checkWaitingKeys()
        if (sbn == null || sbn.packageName != packageName || sbn.id != SnoozeIndicator.NOTIFICATION_ID) return
        // Android 14+ lets users swipe away ongoing notifications. While snoozing, put the
        // indicator straight back; the short delay lets System UI finish its dismiss animation.
        if (reason == REASON_CANCEL || reason == REASON_CANCEL_ALL) {
            scope?.launch {
                delay(REPOST_DELAY_MS)
                snoozerApp.refreshSnoozeCues()
            }
        }
    }

    private fun snoozeAllActive() {
        val active: Array<StatusBarNotification>? =
            try {
                activeNotifications
            } catch (_: RuntimeException) {
                null // Listener not (or no longer) connected, or too much to send over at once.
            }
        remember(active.orEmpty().mapNotNullTo(HashSet(), ::snooze))
    }

    /** Stores the keys of newly snoozed notifications, all in one write. */
    private fun remember(keys: Set<String>) {
        if (keys.isNotEmpty()) writeKeys { repository.addSnoozedKeys(keys, ::keysHeldByAndroid) }
    }

    /** App scope: the write must finish even if the listener disconnects right now. */
    private fun writeKeys(write: suspend () -> Unit) {
        val previous = keyWrites
        keyWrites =
            snoozerApp.appScope.launch {
                previous?.join()
                write()
            }
    }

    private fun keysHeldByAndroid(): Set<String> = keysHeldByAndroidOrNull().orEmpty()

    /** Snoozes [sbn] if it should be; returns its key the first time. */
    private fun snooze(sbn: StatusBarNotification): String? {
        if (!shouldSnooze(sbn)) return null
        val key = sbn.key
        try {
            snoozeNotification(key, SNOOZE_DURATION_MS)
        } catch (_: RuntimeException) {
            // SecurityException when access was just revoked; some OEM builds throw others.
            return null
        }
        if (!trackedKeys.add(key)) return null
        // Group summaries are invisible bookkeeping posted next to the real notification
        // (e.g. one chat message = message + summary); announcing them doubled the count.
        val isGroupSummary = sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (repository.toastEnabled.value && !isGroupSummary) toaster.announce(sbn.packageName, appLabel(sbn))
        return key
    }

    private suspend fun restoreSnoozed() =
        restoring.withLock {
            keyWrites?.join()
            val keys = repository.snoozedKeys() + trackedKeys
            if (keys.isEmpty()) {
                keysWaiting = false
                return@withLock
            }
            // A key can belong to a notification that is visible again (the app cancelled and
            // re-posted it, or the phone restarted). Re-snoozing that one would hide and re-alert it.
            val visible =
                try {
                    activeNotifications?.mapTo(HashSet()) { it.key }.orEmpty()
                } catch (_: RuntimeException) {
                    emptySet()
                }
            val now = System.currentTimeMillis()
            val plan =
                RestoreRun.plan(
                    keys = keys,
                    visible = visible,
                    held = keysHeldByAndroidOrNull(),
                    remembersRestart = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
                    expired = repository.snoozedKeysExpired(now),
                )
            val restored = RestoreRun.restoreAll(plan.release) { snoozeNotification(it, RESTORE_DELAY_MS) }
            // Forgotten only now, so nothing is lost if the app stops halfway. What is left is
            // tried again: when the listener reconnects (access was taken away), or when its
            // notification has arrived and Android snoozed it (after a restart).
            val done = restored + plan.forget
            trackedKeys -= done
            keysWaiting = (keys - done).isNotEmpty()
            val waitUntil = if (plan.waiting.isNotEmpty()) now + SNOOZE_DURATION_MS else null
            if (done.isNotEmpty() || waitUntil != null) writeKeys { repository.forgetSnoozedKeys(done, waitUntil) }
        }

    /**
     * Snoozing is off and keys are left. Android tells nobody when it snoozes an arriving
     * notification on its own, so other notification traffic is the moment to look.
     */
    private fun checkWaitingKeys() {
        if (!keysWaiting || waitingCheck?.isActive == true) return
        waitingCheck =
            scope?.launch {
                delay(WAITING_CHECK_DELAY_MS)
                if (repository.snoozeEnabled.value != false) return@launch
                // The cheap question first: restoring reads every visible notification.
                val held = keysHeldByAndroidOrNull()
                val expired = repository.snoozedKeysExpired(System.currentTimeMillis())
                if (expired || held?.any { it in trackedKeys } == true) {
                    try {
                        restoreSnoozed()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: RuntimeException) {
                        // As in the collector above.
                    }
                }
            }
    }

    private fun keysHeldByAndroidOrNull(): Set<String>? =
        try {
            snoozedNotifications?.mapTo(HashSet()) { it.key }
        } catch (_: RuntimeException) {
            null // Not connected right now, or too many to send over at once.
        }

    /**
     * Ongoing / non-dismissible notifications (calls, media, navigation, alarms, foreground
     * services) are never snoozed: hiding them could hide important controls and the system
     * often refuses anyway. Our own notifications are left alone too.
     */
    private fun shouldSnooze(sbn: StatusBarNotification): Boolean = sbn.packageName != packageName && sbn.isClearable

    private fun appLabel(sbn: StatusBarNotification): CharSequence {
        val pm = packageManager
        return try {
            val info =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(sbn.packageName, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(sbn.packageName, 0)
                }
            pm.getApplicationLabel(info)
        } catch (_: PackageManager.NameNotFoundException) {
            // Package visibility may hide the app; the posting app's info travels with the notification.
            BundleCompat
                .getParcelable(sbn.notification.extras, EXTRA_APP_INFO, ApplicationInfo::class.java)
                ?.loadLabel(pm)
                ?: sbn.packageName
        }
    }

    private companion object {
        /** Re-applied whenever a notification resurfaces while snoozing is on. */
        const val SNOOZE_DURATION_MS = 7L * 24 * 60 * 60 * 1000

        /** Re-snoozing for this short period is how notifications are brought back. */
        const val RESTORE_DELAY_MS = 1_000L

        /** At most one look per this long for notifications Android snoozed on its own. */
        const val WAITING_CHECK_DELAY_MS = 10_000L

        /** Wait between Bedtime readings; mode changes arrive as several quick updates. */
        const val BEDTIME_SETTLE_MS = 1_500L

        /** NotificationManager.ACTION_CONSOLIDATED_NOTIFICATION_POLICY_CHANGED (API 35). */
        const val ACTION_CONSOLIDATED_POLICY_CHANGED = "android.app.action.CONSOLIDATED_NOTIFICATION_POLICY_CHANGED"

        /** Gives System UI time to finish the swipe animation before the indicator returns. */
        const val REPOST_DELAY_MS = 400L

        /** Notification.EXTRA_BUILDER_APPLICATION_INFO (hidden constant). */
        const val EXTRA_APP_INFO = "android.appInfo"
    }
}
