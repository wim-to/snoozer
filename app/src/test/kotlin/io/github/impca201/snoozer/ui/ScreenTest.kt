package io.github.impca201.snoozer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTest {
    private val allScreens = Destination.entries.map { Screen(it) } + SettingsPage.entries.map { Screen.page(it) }

    @Test
    fun `every screen comes back from its saved text`() {
        allScreens.forEach { assertEquals(it, Screen.decode(it.encode())) }
    }

    @Test
    fun `every screen is saved under its own text`() {
        val texts = allScreens.map { it.encode() }
        assertEquals(texts.size, texts.toSet().size)
    }

    @Test
    fun `screens saved by earlier versions are still read`() {
        // Up to 1.x the back stack was saved as the names of Destination.
        assertEquals(Screen(Destination.Home), Screen.decode("Home"))
        assertEquals(Screen(Destination.AccessGuide), Screen.decode("AccessGuide"))
        assertEquals(Screen(Destination.Settings), Screen.decode("Settings"))
    }

    @Test
    fun `an unknown text gives no screen`() {
        assertNull(Screen.decode("Gone"))
        assertNull(Screen.decode(""))
        assertNull(Screen.decode("Settings/Gone"))
        assertNull(Screen.decode("Settings/"))
    }

    @Test
    fun `every settings page is found by its name`() {
        SettingsPage.entries.forEach { assertEquals(it, SettingsPage.fromName(it.name)) }
        assertNull(SettingsPage.fromName("Gone"))
    }

    @Test
    fun `a saved back stack comes back in the same order`() {
        val stack = listOf(Screen.Home, Screen.Settings, Screen.page(SettingsPage.Bedtime))
        assertEquals(stack, Screen.decodeStack(stack.map { it.encode() }))
    }

    @Test
    fun `unknown entries are left out of a saved back stack`() {
        assertEquals(
            listOf(Screen.Home, Screen.Settings),
            Screen.decodeStack(listOf("Home", "Settings", "Settings/Gone")),
        )
    }

    @Test
    fun `a back stack that lost its start begins at Home again`() {
        assertEquals(listOf(Screen.Home), Screen.decodeStack(emptyList()))
        assertEquals(listOf(Screen.Home), Screen.decodeStack(listOf("Gone", "Settings")))
    }

    @Test
    fun `a settings page lies deeper than the settings list and every other screen`() {
        val deepest = Destination.entries.maxOf { Screen(it).depth }
        SettingsPage.entries.forEach { assertTrue(Screen.page(it).depth > deepest) }
        assertTrue(Screen.Settings.depth > Screen.Home.depth)
    }
}
