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
}
