package to.wim.snoozer.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnoozeFilterTest {
    private fun snoozes(
        own: Boolean = false,
        clearable: Boolean = true,
        category: String? = null,
        mediaSession: Boolean = false,
        flags: Int = 0,
    ) = SnoozeFilter.snoozes(own, clearable, category, mediaSession, flags)

    @Test
    fun `an ordinary notification is snoozed`() {
        assertTrue(snoozes())
        assertTrue(snoozes(category = "msg"))
        assertTrue("a missed call is news, not a call", snoozes(category = "missed_call"))
    }

    @Test
    fun `Snoozer's own and ones you can't swipe away are left alone`() {
        assertFalse(snoozes(own = true))
        assertFalse(snoozes(clearable = false))
    }

    @Test
    fun `calls, alarms, media and navigation are left alone, also while they can be swiped away`() {
        for (category in listOf("call", "alarm", "transport", "navigation")) assertFalse(category, snoozes(category = category))
        assertFalse(snoozes(mediaSession = true))
    }

    @Test
    fun `the summary Android makes itself is left alone`() {
        assertFalse(snoozes(flags = 0x200 or 0x400))
        assertTrue("an app's own summary", snoozes(flags = 0x200))
    }
}
