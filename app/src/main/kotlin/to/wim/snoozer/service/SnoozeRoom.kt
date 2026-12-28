package to.wim.snoozer.service

/**
 * Keeps Snoozer below Android's limit of 500 snoozed notifications. At the limit Android silently
 * refuses every snooze, also the short one that brings a notification back, so everything would
 * stay hidden for days. Above [MOST_HELD] new notifications simply stay visible.
 *
 * @param heldByAndroid how many places are taken ([places]), or null when Android can't say
 */
internal class SnoozeRoom(
    private val heldByAndroid: () -> Int?,
) {
    private var left = 0
    private var fullSince: Long? = null

    /** Whether one more may be snoozed, with [remembered] keys on the list, at [now] (ms). */
    fun take(
        remembered: Int,
        now: Long,
    ): Boolean {
        if (remembered < ASK_ABOVE) return true
        if (left == 0) {
            fullSince?.let { if (now - it in 0 until ASK_AGAIN_MS) return false }
            left = heldByAndroid()?.let { (MOST_HELD - it).coerceAtLeast(0) } ?: 1
            fullSince = if (left == 0) now else null
            if (left == 0) return false
        }
        left--
        return true
    }

    /** Snoozing starts afresh: what was full may have emptied. */
    fun reset() {
        left = 0
        fullSince = null
    }

    companion object {
        const val MOST_HELD = 400

        /** Fewer remembered keys than this can't be near the limit; asking is not free. */
        const val ASK_ABOVE = 200

        const val ASK_AGAIN_MS = 30_000L

        /**
         * How many of Android's places are taken. After a phone restart Android holds nothing, but newer versions still
         * count every snooze they remember from before, until that runs out. No app can see those, so the [remembered]
         * keys stand for them. Not the [leftover] ones of before this snooze: those can be weeks old and would keep a
         * place for good. In a snooze that has been on longer than one snooze lasts, many of the others have
         * run out too, so then only what is [held] counts.
         */
        fun places(
            held: Set<String>,
            remembered: Set<String>,
            leftover: Set<String>,
            snoozingSince: Long?,
            now: Long,
            snoozeLasts: Long,
        ): Int = if (snoozingSince != null && now - snoozingSince in 0 until snoozeLasts) (held + (remembered - leftover)).size else held.size
    }
}
