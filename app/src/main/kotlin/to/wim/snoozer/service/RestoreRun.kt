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
     * the notification. After a restart it has none of them, yet it still
     * remembers until when each key was snoozed, and silently snoozes the next notification that
     * arrives with that key. Those keys have to wait until that happens: see [Plan.waiting].
     */
    data class Plan(
        /** Held by Android, or about to be: bring back now. */
        val release: Set<String>,
        /** Nothing to bring back yet; try again later. */
        val waiting: Set<String>,
        /** Visible again, or gone for good: forget. */
        val forget: Set<String>,
    )

    /**
     * Released keys are not in [Plan.forget] yet: Android carries a snooze out later and may refuse
     * it without saying so. The next look, with them in [released], tells.
     *
     * @param visible the notifications on screen now (key to group key)
     * @param held what Android holds as snoozed (key to group key), or null when it could not say
     * @param recent keys snoozed so shortly ago that Android may not have hidden them yet
     * @param released keys an earlier look already released
     * @param expired whether the longest snooze has run out, so nothing can still be waiting
     */
    fun plan(
        keys: Set<String>,
        visible: Map<String, String>,
        held: Map<String, String>?,
        recent: Set<String>,
        released: Set<String>,
        expired: Boolean,
    ): Plan {
        val onItsWay = keys intersect recent
        val release =
            if (held == null) {
                // Not knowing what Android holds, trying every key once is the best there is.
                (keys - visible.keys - released) + onItsWay
            } else {
                // Snoozing one notification of a group can hide others of it (all of them with the
                // summary), some before any listener heard of them. They are found by their group,
                // also when the remembered one is visible again already.
                val groups = keys.mapNotNullTo(HashSet()) { held[it] ?: visible[it] }
                held.filterValues { it in groups }.keys + onItsWay
            }
        val gone = if (held == null) emptySet() else keys intersect released
        val waiting = if (expired) emptySet() else keys - release - visible.keys - gone
        return Plan(release = release, waiting = waiting, forget = keys - release - waiting)
    }
}
