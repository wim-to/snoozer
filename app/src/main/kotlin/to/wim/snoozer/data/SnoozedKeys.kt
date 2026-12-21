package to.wim.snoozer.data

/** The list of notifications Snoozer put aside, and has to bring back. */
internal object SnoozedKeys {
    /** Android holds fewer snoozed notifications than this per app; a longer list has leftovers. */
    const val TIDY_ABOVE = 1000

    /**
     * Adds [new] to [stored]. A long snooze collects keys of notifications their apps have removed
     * meanwhile, so above [TIDY_ABOVE] the ones Android no longer holds go. A new key is never
     * dropped: its notification would not come back until the snooze runs out days later.
     */
    fun add(
        stored: Set<String>,
        new: Set<String>,
        stillSnoozed: () -> Set<String>,
    ): Set<String> {
        val all = stored + new
        if (all.size <= TIDY_ABOVE) return all
        // Empty also means Android could not say, so then everything stays.
        val held = stillSnoozed().ifEmpty { return all }
        return stored.intersect(held) + new
    }
}
