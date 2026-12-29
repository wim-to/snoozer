package to.wim.snoozer.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToastBurstTest {
    private val burst = ToastBurst()

    @Test
    fun `many notifications plan one toast, with the number of apps`() {
        assertTrue(burst.add("a", "Mail"))
        repeat(10) { assertFalse(burst.add("a", "Mail")) }
        assertFalse(burst.add("b", "Chat"))
        assertEquals(ToastBurst.Apps(2), burst.take())
    }

    @Test
    fun `several notifications of one app name that app`() {
        burst.add("a", "Mail")
        burst.add("a", "Mail")
        assertEquals(ToastBurst.OneApp("Mail"), burst.take())
    }

    @Test
    fun `the next burst starts empty and plans its own toast`() {
        burst.add("a", "Mail")
        burst.take()
        assertNull(burst.take())
        assertTrue(burst.add("b", "Chat"))
        assertEquals(ToastBurst.OneApp("Chat"), burst.take())
    }
}
