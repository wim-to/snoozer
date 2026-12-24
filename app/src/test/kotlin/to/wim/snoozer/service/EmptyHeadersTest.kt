package to.wim.snoozer.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import to.wim.snoozer.service.EmptyHeaders.Header
import to.wim.snoozer.service.EmptyHeaders.Shown

class EmptyHeadersTest {
    private val names = setOf("Planner", "Routines")
    private val empty = Header(title = "Routines", more = false, names = names)
    private val header = Shown("header", "g", empty)
    private val child = Shown("child", "g")
    private val released = setOf("header", "child")

    private fun removable(
        vararg visible: Shown,
        held: Set<String>? = emptySet(),
    ) = EmptyHeaders.removable(released, visible.toList(), held)

    @Test
    fun `a header left alone with only a name goes`() {
        assertEquals(setOf("header"), removable(header))
        assertEquals(setOf("header"), removable(header, Shown("other", "h")))
    }

    @Test
    fun `a header with its notification stays`() {
        assertEquals(emptySet<String>(), removable(header, child))
    }

    @Test
    fun `a header stays while Android holds something of its group, or can't say`() {
        assertEquals(emptySet<String>(), removable(header, held = setOf("g")))
        assertEquals(emptySet<String>(), removable(header, held = null))
    }

    @Test
    fun `only what Snoozer brought back, and only headers`() {
        assertEquals(emptySet<String>(), removable(header.copy(key = "someone else's")))
        assertEquals(emptySet<String>(), removable(child))
    }

    @Test
    fun `empty means no title, or only the app's or channel's name`() {
        assertTrue(EmptyHeaders.isEmpty(empty))
        assertTrue(EmptyHeaders.isEmpty(empty.copy(title = " planner ")))
        assertTrue(EmptyHeaders.isEmpty(empty.copy(title = null)))
    }

    @Test
    fun `an app's only notification, posted as a header, stays`() {
        assertFalse(EmptyHeaders.isEmpty(empty.copy(title = "Backup finished")))
        assertFalse(EmptyHeaders.isEmpty(empty.copy(more = true)))
        assertFalse(EmptyHeaders.isEmpty(empty.copy(title = null, more = true)))
        assertEquals(emptySet<String>(), removable(header.copy(header = empty.copy(title = "3 new messages"))))
    }

    @Test
    fun `text, pictures and anything unknown count as content`() {
        assertTrue(EmptyHeaders.showsSomething("android.text", "Take your vitamins"))
        assertTrue(EmptyHeaders.showsSomething("android.textLines", arrayOf<CharSequence>("One")))
        assertTrue(EmptyHeaders.showsSomething("android.progressMax", 100))
        assertTrue(EmptyHeaders.showsSomething("some.app.extra", Any()))
    }

    @Test
    fun `unset values and Android's own bookkeeping don't`() {
        assertFalse(EmptyHeaders.showsSomething("android.text", null))
        assertFalse(EmptyHeaders.showsSomething("android.subText", " "))
        assertFalse(EmptyHeaders.showsSomething("android.progress", 0))
        assertFalse(EmptyHeaders.showsSomething("android.showChronometer", false))
        assertFalse(EmptyHeaders.showsSomething("android.appInfo", Any()))
    }
}
