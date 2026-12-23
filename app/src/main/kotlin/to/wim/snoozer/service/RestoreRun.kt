package to.wim.snoozer.service

/** Brings snoozed notifications back one by one. */
internal object RestoreRun {
    /**
     * Calls [restore] for each of [keys] and returns the ones that are dealt with. When access is
     * taken away halfway, the rest is left out, so it can be restored once access is back.
     */
    fun restoreAll(
        keys: Set<String>,
        restore: (String) -> Unit,
    ): Set<String> {
        val done = HashSet<String>()
        for (key in keys) {
            try {
                restore(key)
            } catch (_: SecurityException) {
                return done
            } catch (_: RuntimeException) {
                // The notification no longer exists; nothing to restore.
            }
            done += key
        }
        return done
    }

    /**
     * What to do with each remembered key when snoozing ends.
     *
     * A restore re-snoozes a notification for a moment, which only works while Android still has
     * the notification. After a restart it has none of them, yet from Android 11 on it still
     * remembers until when each key was snoozed, and silently snoozes the next notification that
     * arrives with that key. Those keys have to wait until that happens: see [Plan.waiting].
     */
    data class Plan(
        /** Held by Android: bring back now. */
        val release: Set<String>,
        /** Nothing to bring back yet; try again later. */
        val waiting: Set<String>,
        /** Visible again, or gone for good: forget. */
        val forget: Set<String>,
    )

    /**
     * @param visible keys of the notifications on screen now
     * @param held keys Android holds as snoozed, or null when it could not say
     * @param remembersRestart whether this Android version keeps snooze times across a restart
     * @param expired whether the longest snooze has run out, so nothing can still be waiting
     */
    fun plan(
        keys: Set<String>,
        visible: Set<String>,
        held: Set<String>?,
        remembersRestart: Boolean,
        expired: Boolean,
    ): Plan {
        val hidden = keys - visible
        // Not knowing what Android holds, trying every key is the best there is.
        if (held == null) return Plan(release = hidden, waiting = emptySet(), forget = keys intersect visible)
        val release = hidden intersect held
        val unknown = hidden - held
        val waiting = if (remembersRestart && !expired) unknown else emptySet()
        return Plan(release = release, waiting = waiting, forget = keys - release - waiting)
    }
}
