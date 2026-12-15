package to.wim.snoozer.ui.settings

import to.wim.snoozer.data.ThemeMode

/** The state line under a row of the settings list (pages without a single state have none). */
sealed interface PageSummary {
    data object On : PageSummary

    data object Off : PageSummary

    /** Something on the page is on but Android doesn't allow it yet (the page says what to do). */
    data object SetupNeeded : PageSummary

    /** The mode switch is unavailable on this Android version. */
    data object Unsupported : PageSummary

    /** [on] of [total] switches on. */
    data class Count(
        val on: Int,
        val total: Int,
    ) : PageSummary

    data class Theme(
        val mode: ThemeMode,
    ) : PageSummary

    companion object {
        fun forSnoozing(
            toastEnabled: Boolean,
            indicatorEnabled: Boolean,
            indicatorBlocked: Boolean = false,
        ): PageSummary {
            if (indicatorBlocked) return SetupNeeded
            val on = listOf(toastEnabled, indicatorEnabled).count { it }
            return if (on == 0) Off else Count(on = on, total = 2)
        }

        fun forMode(
            supported: Boolean,
            enabled: Boolean,
            blocked: Boolean = false,
        ): PageSummary =
            when {
                !supported -> Unsupported
                enabled && blocked -> SetupNeeded
                enabled -> On
                else -> Off
            }

        fun forBedtime(
            follow: Boolean,
            ready: Boolean = true,
        ): PageSummary =
            when {
                follow && !ready -> SetupNeeded
                follow -> On
                else -> Off
            }

        fun forAppearance(mode: ThemeMode): PageSummary = Theme(mode)
    }
}
