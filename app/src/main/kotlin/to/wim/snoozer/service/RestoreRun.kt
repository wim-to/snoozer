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

    /**
     * A notification of [app] (with its user), posted [at] this time. [group] is the group Android
     * has it in, null without one; [header] says it is that group's summary.
     */
    data class Posted(
        val key: String,
        val app: String,
        val at: Long,
        val group: String? = null,
        val header: Boolean = false,
    )

    /**
     * The part of [release] that fits: at most [most] visible per app, the newest first. Android drops
     * what an app has too much of, so the rest has to wait until others are gone.
     *
     * A group's header comes back with the first of its group. Android does that itself too, but up to
     * Android 14 it still knows until when the header was snoozed: it then snoozes it again at once,
     * with all of its group that is visible. So a header never stays behind when some of its group comes back.
     * Android does the same with a new notification of a group that waits completely, unseen by any app. So each
     * group first gets its header and newest one back, and only then come the rest.
     */
    fun withRoom(
        release: Set<String>,
        held: List<Posted>,
        visible: List<Posted>,
        most: Int,
    ): Set<String> {
        val shown = visible.filter { it.key !in release }.groupingBy { it.app }.eachCount()
        val tooMany =
            (held + visible).filter { it.key in release }.distinctBy { it.key }.groupBy { it.app }.flatMap { (app, posted) ->
                leftOut(posted, (most - (shown[app] ?: 0)).coerceAtLeast(0))
            }
        return release - tooMany.toSet()
    }

    /** The keys of [posted], all of one app, that don't fit in [room]. */
    private fun leftOut(
        posted: List<Posted>,
        room: Int,
    ): Set<String> {
        val members = posted.filter { it.group != null && !it.header }.groupBy { it.group }
        val headers = posted.filter { it.header && it.group in members }
        val headerOf = headers.associateBy { it.group }
        val out = HashSet<String>()
        val newestFirst = (posted - headers.toSet()).sortedByDescending { it.at }
        // The first of a group takes a place for the header too.
        val firsts = newestFirst.filter { it.group in headerOf }.distinctBy { it.group }
        val opened = firsts.take(room / 2)
        val shut = (firsts - opened.toSet()).mapTo(HashSet()) { it.group }
        var left = room - 2 * opened.size
        for (one in newestFirst - opened.toSet()) {
            if (left == 0 || one.group in shut) out += one.key else left--
        }
        headers.filter { header -> members.getValue(header.group).all { it.key in out } }.forEach { out += it.key }
        return out
    }
}
