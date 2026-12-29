package to.wim.snoozer.service

/**
 * Finds the group headers (summaries) that came back with nothing under them: their notifications
 * were taken away by their app while Snoozer held them. Without Snoozer, Android removes such a
 * header itself. Some apps post their only notification as a header, so any doubt means it stays.
 */
internal object EmptyHeaders {
    /** A visible notification. [header] is null when it isn't a group header Snoozer may remove. */
    data class Shown(
        val key: String,
        val group: String,
        val header: Header? = null,
    )

    /**
     * @param more whether it holds anything besides a title: text, a picture, buttons, or something unknown
     * @param names what the app and the notification's channel are called
     */
    data class Header(
        val title: String?,
        val more: Boolean,
        val names: Set<String>,
    )

    /**
     * The summary Android makes itself for an app's loose notifications: never anything but an icon. For
     * this one the groups are Android's own, because its notifications have no group from their app.
     */
    val MADE_BY_ANDROID = Header(title = null, more = false, names = emptySet())

    /** Only a title that says no more than the app's or channel's name, or no title at all. */
    fun isEmpty(header: Header): Boolean {
        val title = header.title?.trim().orEmpty()
        return !header.more && (title.isEmpty() || header.names.any { it.trim().equals(title, ignoreCase = true) })
    }

    /**
     * The headers to remove: brought back by Snoozer ([released]), empty, and alone in their group.
     *
     * @param heldGroups the groups Android still holds something of, or null when it can't say
     */
    fun removable(
        released: Set<String>,
        visible: List<Shown>,
        heldGroups: Set<String>?,
    ): Set<String> {
        if (heldGroups == null) return emptySet()
        return visible
            .filter { it.key in released && it.header != null && isEmpty(it.header) }
            .filter { header -> header.group !in heldGroups && visible.none { it.group == header.group && it.key != header.key } }
            .map { it.key }
            .toSet()
    }

    /** Extras every notification can have that show nothing by themselves. */
    private val SILENT_EXTRAS =
        setOf(
            "android.title", // Judged by itself, see [isEmpty].
            "android.appInfo",
            "android.reduced.images",
            "android.showWhen",
            "android.app.preferSmallIcon",
        )

    /** Whether the extra [key] may show something. Unset values don't; an unknown one does. */
    fun showsSomething(
        key: String,
        value: Any?,
    ): Boolean =
        when {
            key in SILENT_EXTRAS -> false
            value == null || value == false || value == 0 -> false
            value is CharSequence -> value.isNotBlank()
            else -> true
        }
}
