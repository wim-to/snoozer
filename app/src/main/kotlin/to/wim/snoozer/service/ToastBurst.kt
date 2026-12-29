package to.wim.snoozer.service

/** The apps to name in the next toast (see [SnoozeToaster]). */
internal class ToastBurst {
    sealed interface Content

    data class OneApp(
        val name: CharSequence,
    ) : Content

    data class Apps(
        val count: Int,
    ) : Content

    private val names = LinkedHashMap<String, CharSequence>()

    /** Returns whether this is the first of a burst, so a toast has to be planned. */
    fun add(
        packageName: String,
        appName: CharSequence,
    ): Boolean {
        val first = names.isEmpty()
        names[packageName] = appName
        return first
    }

    /** What the burst adds up to, or null when there is nothing to show; the next one starts empty. */
    fun take(): Content? {
        val content =
            when (names.size) {
                0 -> null
                1 -> OneApp(names.values.single())
                else -> Apps(names.size)
            }
        names.clear()
        return content
    }
}
