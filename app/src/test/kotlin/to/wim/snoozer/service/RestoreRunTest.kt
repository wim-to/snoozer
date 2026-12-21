package to.wim.snoozer.service

import org.junit.Assert.assertEquals
import org.junit.Test

class RestoreRunTest {
    private val keys = linkedSetOf("a", "b", "c")

    @Test
    fun `everything restored is done`() {
        val restored = mutableListOf<String>()
        assertEquals(keys, RestoreRun.restoreAll(keys) { restored += it })
        assertEquals(listOf("a", "b", "c"), restored)
    }

    @Test
    fun `losing access halfway leaves the rest for later`() {
        assertEquals(setOf("a"), RestoreRun.restoreAll(keys) { if (it == "b") throw SecurityException() })
    }

    @Test
    fun `a notification that no longer exists doesn't stop the others`() {
        assertEquals(keys, RestoreRun.restoreAll(keys) { if (it == "b") throw IllegalArgumentException() })
    }
}
