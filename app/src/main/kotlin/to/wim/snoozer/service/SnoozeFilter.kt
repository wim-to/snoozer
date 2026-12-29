package to.wim.snoozer.service

/** Which notifications Snoozer puts aside. */
internal object SnoozeFilter {
    /**
     * Calls, alarms, media players and navigation. Usually they can't be swiped away, but some can
     * for a moment (a paused player). Once snoozed, an update only changes the hidden copy, so the
     * player would stay hidden while it plays again.
     */
    private val LIVE_CATEGORIES = setOf("call", "alarm", "transport", "navigation")

    /** Notification.FLAG_AUTOGROUP_SUMMARY (hidden constant): Android adds and removes this one itself. */
    private const val FLAG_AUTOGROUP_SUMMARY = 0x400

    fun snoozes(
        own: Boolean,
        clearable: Boolean,
        category: String?,
        mediaSession: Boolean,
        flags: Int,
    ): Boolean = !own && clearable && !mediaSession && category !in LIVE_CATEGORIES && !isAutogroupSummary(flags)

    /**
     * Hiding this one is no loss: Android makes it itself, and again when needed. Up to Android 13 it is
     * hidden along with its group all the same, and Android then forgets that it made it (see [EmptyHeaders]).
     */
    fun isAutogroupSummary(flags: Int): Boolean = flags and FLAG_AUTOGROUP_SUMMARY != 0
}
