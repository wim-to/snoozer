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

    private fun plan(
        visible: Set<String> = emptySet(),
        held: Set<String>? = emptySet(),
        remembersRestart: Boolean = true,
        expired: Boolean = false,
    ) = RestoreRun.plan(keys, visible, held, remembersRestart, expired)

    @Test
    fun `what Android holds comes back, what is visible is forgotten`() {
        val plan = plan(visible = setOf("a"), held = setOf("b", "c", "other"))
        assertEquals(setOf("b", "c"), plan.release)
        assertEquals(setOf("a"), plan.forget)
        assertEquals(emptySet<String>(), plan.waiting)
    }

    @Test
    fun `after a restart a key Android has no notification for waits instead of being forgotten`() {
        val plan = plan(visible = setOf("a"), held = setOf("b"))
        assertEquals(setOf("b"), plan.release)
        assertEquals(setOf("c"), plan.waiting)
        assertEquals(setOf("a"), plan.forget)
    }

    @Test
    fun `a waiting key is released once Android holds its notification`() {
        assertEquals(setOf("c"), RestoreRun.plan(setOf("c"), emptySet(), setOf("c"), remembersRestart = true, expired = false).release)
    }

    @Test
    fun `nothing waits once the longest snooze has run out`() {
        val plan = plan(expired = true)
        assertEquals(emptySet<String>(), plan.waiting)
        assertEquals(keys, plan.forget)
    }

    @Test
    fun `before Android 11 nothing survives a restart, so nothing waits`() {
        val plan = plan(remembersRestart = false)
        assertEquals(emptySet<String>(), plan.waiting)
        assertEquals(keys, plan.forget)
    }

    @Test
    fun `when Android can't say what it holds, every hidden key is tried`() {
        val plan = plan(visible = setOf("a"), held = null)
        assertEquals(setOf("b", "c"), plan.release)
        assertEquals(emptySet<String>(), plan.waiting)
    }
}
