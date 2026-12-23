package to.wim.snoozer.service

/**
 * Keeps what Snoozer leaves alone (a call, a player, navigation) visible when it shares a group
 * with something Snoozer hides: Android hides more of a group than what it was asked to.
 */
internal object SnoozeGroups {
    /** @param live whether this one has to stay visible */
    data class Member(
        val key: String,
        val group: String,
        val summary: Boolean,
        val live: Boolean,
    )

    /**
     * Whether hiding [child] would take a live group summary along. Android hides a summary with
     * the last visible notification of its group; the ones it already holds don't count for it.
     *
     * @param hiding just snoozed: Android hides these a moment later
     */
    fun takesSummaryAlong(
        child: Member,
        visible: List<Member>,
        hiding: Set<String>,
    ): Boolean {
        if (child.summary) return false
        val others = visible.filter { it.group == child.group && it.key != child.key && it.key !in hiding }
        return others.size == 1 && others.single().let { it.summary && it.live }
    }

    /**
     * What Android hid by itself and must come back: up to early Android 14 it hides a whole group again
     * when a notification joins one whose summary is snoozed, also a call. That summary comes back
     * too, or it would take the call along once more.
     */
    fun wronglyHeld(held: List<Member>): List<Member> {
        val groups = held.filter { it.live }.map { it.group }.toSet()
        return held.filter { it.group in groups && (it.live || it.summary) }
    }
}
