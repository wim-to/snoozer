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
import android.os.SystemClock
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

    /** Released, but not yet seen to be let go by Android; also the rest of a group. */
    private val releasedKeys = HashSet<String>()
    private var confirmCheck: Job? = null
    private var confirmsLeft = 0

    /** When each key was last snoozed (elapsed time): Android hides it a moment later. */
    private val snoozedAt = HashMap<String, Long>()

    /** Groups of which something was just snoozed, to see what Android hid along with it. */
    private val groupsToRecord = HashSet<String>()
    private var groupCheck: Job? = null

    private var leftCheck: Job? = null

    private val room = SnoozeRoom { heldByAndroid()?.size }

    /** The screen turning on: on a quiet phone the only moment to look for waiting keys. */
    private var screenReceiver: BroadcastReceiver? = null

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
                    confirmsLeft = MOST_CONFIRMS
                    if (enabled) {
                        room.reset()
                        snoozeAllActive()
                    } else {
                        restoreSnoozed()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: RuntimeException) {
                    // Android or a phone maker's build refused a call: look again later.
                    keysWaiting = true
                }
            }
        }
        startScreenWatch()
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
        stopScreenWatch()
        scope?.cancel()
        scope = null
        snoozerApp.refreshSnoozeCues()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        stopBedtimeWatch()
        stopScreenWatch()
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
        if (repository.snoozeEnabled.value == true) {
            remember(setOfNotNull(snooze(sbn)))
        } else {
            forgetReturned(sbn.key)
            checkWaitingKeys()
        }
    }

    /** Visible while snoozing is off: this key is back, whatever happens to it next is not ours. */
    private fun forgetReturned(key: String) {
        // Released keys come back all at once and are forgotten together, in one write (see
        // confirmReleased). Just snoozed: this may be its last update before Android hides it.
        if (repository.snoozeEnabled.value != false || key in releasedKeys || key in recentKeys()) return
        if (trackedKeys.remove(key)) writeKeys { repository.forgetSnoozedKeys(setOf(key)) }
    }

    private fun startScreenWatch() {
        if (screenReceiver != null) return
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) = checkWaitingKeys()
            }
        ContextCompat.registerReceiver(this, receiver, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiver = receiver
    }

    private fun stopScreenWatch() {
        screenReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenReceiver = null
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
        if (repository.snoozeEnabled.value == false) {
            checkWaitingKeys()
        } else if (sbn != null && sbn.isGroup && !shouldSnooze(sbn)) {
            snoozeWhatWasLeft()
        }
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

    /** A call or player ended: the group summary that was left visible for it can go now. */
    private fun snoozeWhatWasLeft() {
        if (leftCheck?.isActive == true) return
        leftCheck =
            scope?.launch {
                delay(LEFT_CHECK_DELAY_MS)
                if (repository.snoozeEnabled.value == true) snoozeAllActive()
            }
    }

    private fun snoozeAllActive() {
        val active: Array<StatusBarNotification>? =
            try {
                activeNotifications
            } catch (_: RuntimeException) {
                null // Listener not (or no longer) connected, or too much to send over at once.
            }
        remember(active.orEmpty().mapNotNullTo(HashSet()) { snooze(it, active) })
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

    private fun keysHeldByAndroid(): Set<String> = heldByAndroid()?.keys.orEmpty()

    /** Keys snoozed so shortly ago that Android may still have to hide them. */
    private fun recentKeys(): Set<String> {
        val now = SystemClock.elapsedRealtime()
        snoozedAt.values.removeAll { now - it > SNOOZE_SETTLE_MS }
        return snoozedAt.keys.toSet()
    }

    /** Snoozes [sbn] if it should be; returns its key the first time. */
    private fun snooze(
        sbn: StatusBarNotification,
        active: Array<StatusBarNotification>? = null,
    ): String? {
        if (!shouldSnooze(sbn)) return null
        val isGroupSummary = sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        // Snoozing a summary hides its whole group, so not when a call or player is part of it.
        if (isGroupSummary && groupHasLeftAlone(sbn.groupKey, active)) return null
        val key = sbn.key
        val now = SystemClock.elapsedRealtime()
        if (!room.take(trackedKeys.size, now)) return null
        try {
            snoozeNotification(key, SNOOZE_DURATION_MS)
        } catch (_: RuntimeException) {
            // SecurityException when access was just revoked; some OEM builds throw others.
            return null
        }
        recentKeys() // Tidies the list.
        snoozedAt[key] = now
        releasedKeys -= key
        if (sbn.isGroup) recordGroup(sbn.groupKey)
        if (!trackedKeys.add(key)) return null
        // Group summaries are invisible bookkeeping posted next to the real notification
        // (e.g. one chat message = message + summary); announcing them doubled the count.
        if (repository.toastEnabled.value && !isGroupSummary) toaster.announce(sbn.packageName, appLabel(sbn))
        return key
    }

    /**
     * Remembers what Android hid along with a notification of [groupKey], a moment later: those
     * may never have reached this listener, and would be lost if the app stops.
     */
    private fun recordGroup(groupKey: String) {
        groupsToRecord += groupKey
        if (groupCheck?.isActive == true) return
        groupCheck =
            scope?.launch {
                // A group that comes in while waiting gets its own full wait.
                while (groupsToRecord.isNotEmpty()) {
                    val groups = groupsToRecord.toSet()
                    groupsToRecord.clear()
                    delay(GROUP_CHECK_DELAY_MS)
                    // Switched off meanwhile: the restore finds them itself.
                    if (repository.snoozeEnabled.value != true) continue
                    val hidden = heldByAndroid().orEmpty().filterValues { it in groups }.keys - trackedKeys
                    trackedKeys += hidden
                    remember(hidden)
                }
            }
    }

    private suspend fun restoreSnoozed() =
        restoring.withLock {
            keyWrites?.join()
            val now = System.currentTimeMillis()
            val expired = repository.snoozedKeysExpired(now)
            // A first read that failed looks like "off" for a moment; what is stored decides.
            val stillOn = repository.isSnoozeStored()
            val keys = repository.snoozedKeys() + trackedKeys + releasedKeys
            // Switched on again while reading: the collector snoozes everything next. From here
            // on nothing suspends, so what is read below stays true.
            if (stillOn || repository.snoozeEnabled.value != false) return@withLock
            if (keys.isEmpty()) {
                keysWaiting = false
                return@withLock
            }
            // A key can belong to a notification that is visible again (the app cancelled and
            // re-posted it, or the phone restarted). Re-snoozing that one would hide and re-alert it.
            val visible =
                try {
                    activeNotifications?.associate { it.key to it.groupKey }.orEmpty()
                } catch (_: RuntimeException) {
                    emptyMap()
                }
            val plan = RestoreRun.plan(keys, visible, heldByAndroid(), recentKeys(), releasedKeys, expired)
            val restored = RestoreRun.restoreAll(plan.release) { snoozeNotification(it, RESTORE_DELAY_MS) }
            // Forgotten only once seen back or gone, so nothing is lost if the app stops halfway
            // or Android refuses. What is left is tried again: shortly after, when the listener
            // reconnects (access was taken away), or when its notification has arrived and
            // Android snoozed it (after a restart).
            snoozedAt -= restored
            releasedKeys += restored
            releasedKeys -= plan.forget
            trackedKeys -= plan.forget
            keysWaiting = plan.release.isNotEmpty() || plan.waiting.isNotEmpty()
            val waitUntil = if (plan.waiting.isNotEmpty()) now + SNOOZE_DURATION_MS else null
            if (plan.forget.isNotEmpty() || waitUntil != null) writeKeys { repository.forgetSnoozedKeys(plan.forget, waitUntil) }
            if (restored.isNotEmpty()) confirmReleased()
        }

    /** Looks once Android had time to act: what it still holds is released again, a few times. */
    private fun confirmReleased() {
        if (confirmsLeft <= 0) return
        confirmsLeft--
        confirmCheck?.cancel()
        confirmCheck =
            scope?.launch {
                delay(CONFIRM_DELAY_MS)
                tryRestore()
            }
    }

    private suspend fun tryRestore() {
        try {
            restoreSnoozed()
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            keysWaiting = true // As in the collector above.
        }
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
                val held = heldByAndroid()?.keys
                val expired = repository.snoozedKeysExpired(System.currentTimeMillis())
                if (releasedKeys.isNotEmpty() || expired || held?.any { it in trackedKeys } == true) {
                    confirmsLeft = MOST_CONFIRMS
                    tryRestore()
                }
            }
    }

    /** What Android holds as snoozed, with each one's group, or null when it can't say. */
    private fun heldByAndroid(): Map<String, String>? =
        try {
            snoozedNotifications?.associate { it.key to it.groupKey }
        } catch (_: RuntimeException) {
            null // Not connected right now, or too many to send over at once.
        }

    /**
     * Ongoing / non-dismissible notifications (calls, media, navigation, alarms, foreground
     * services) are never snoozed: hiding them could hide important controls and the system
     * often refuses anyway. Our own notifications are left alone too.
     */
    private fun shouldSnooze(sbn: StatusBarNotification): Boolean =
        SnoozeFilter.snoozes(
            own = sbn.packageName == packageName,
            clearable = sbn.isClearable,
            category = sbn.notification.category,
            mediaSession = sbn.notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true,
            flags = sbn.notification.flags,
        )

    private fun groupHasLeftAlone(
        groupKey: String,
        active: Array<StatusBarNotification>?,
    ): Boolean =
        try {
            (active ?: activeNotifications).orEmpty().any { it.groupKey == groupKey && !shouldSnooze(it) }
        } catch (_: RuntimeException) {
            false
        }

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

        /** Android hides a notification shortly after the call, from its own queue. */
        const val SNOOZE_SETTLE_MS = 3_000L

        const val GROUP_CHECK_DELAY_MS = 2_000L

        const val LEFT_CHECK_DELAY_MS = 500L

        /** Long enough for a release to have happened. */
        const val CONFIRM_DELAY_MS = 3_000L
        const val MOST_CONFIRMS = 3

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
