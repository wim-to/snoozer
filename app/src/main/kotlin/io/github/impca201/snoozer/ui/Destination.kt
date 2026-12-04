package io.github.impca201.snoozer.ui

/** Screens of the app that can be asked for from outside (tile, shortcut, notification). */
enum class Destination {
    Home,
    AccessGuide,
    Settings,
}

/** The pages of Settings, in the order of the list that opens them. */
enum class SettingsPage {
    Snoozing,
    Mode,
    Bedtime,
    Shortcuts,
    Tasker,
    Appearance,
    ;

    companion object {
        /** The page saved under [name], or null when another version of the app saved a name this one lacks. */
        fun fromName(name: String): SettingsPage? = entries.firstOrNull { it.name == name }
    }
}

/**
 * One entry of the back stack: a [Destination], or one [page] of Settings. Kept as a small list of
 * these; no navigation library needed.
 */
data class Screen(
    val destination: Destination,
    val page: SettingsPage? = null,
) {
    /** How far from Home the screen is. A screen with a higher depth slides in as "forward". */
    val depth: Int get() = if (page != null) Destination.entries.size else destination.ordinal

    /** The text the screen is saved as across rotation and process death. */
    fun encode(): String = if (page != null) "$PAGE_PREFIX${page.name}" else destination.name

    companion object {
        val Home = Screen(Destination.Home)
        val Settings = Screen(Destination.Settings)

        fun page(page: SettingsPage) = Screen(Destination.Settings, page)

        /** The screen saved as [text], or null when the text is not one this version knows. */
        fun decode(text: String): Screen? =
            if (text.startsWith(PAGE_PREFIX)) {
                SettingsPage.fromName(text.removePrefix(PAGE_PREFIX))?.let { page(it) }
            } else {
                Destination.entries.firstOrNull { it.name == text }?.let { Screen(it) }
            }

        /**
         * The back stack saved as [texts]. Entries this version does not know are left out, and a
         * stack that no longer starts at Home starts over at Home.
         */
        fun decodeStack(texts: List<String>): List<Screen> {
            val screens = texts.mapNotNull { decode(it) }
            return if (screens.firstOrNull() == Home) screens else listOf(Home)
        }

        private const val PAGE_PREFIX = "Settings/"
    }
}
