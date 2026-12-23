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

    private val groups = mutableMapOf<String, String>()

    private fun held(vararg keys: String) = keys.associateWith { it }

    private fun plan(
        visible: Set<String> = emptySet(),
        held: Map<String, String>? = emptyMap(),
        recent: Set<String> = emptySet(),
        released: Set<String> = emptySet(),
        expired: Boolean = false,
    ) = RestoreRun.plan(keys, visible.associateWith { groups[it] ?: it }, held, recent, released, expired)

    @Test
    fun `what Android holds comes back, what is visible is forgotten`() {
        val plan = plan(visible = setOf("a"), held = held("b", "c", "other"))
        assertEquals(setOf("b", "c"), plan.release)
        assertEquals(setOf("a"), plan.forget)
        assertEquals(emptySet<String>(), plan.waiting)
    }

    @Test
    fun `after a restart a key Android has no notification for waits instead of being forgotten`() {
        val plan = plan(visible = setOf("a"), held = held("b"))
        assertEquals(setOf("b"), plan.release)
        assertEquals(setOf("c"), plan.waiting)
        assertEquals(setOf("a"), plan.forget)
    }

    @Test
    fun `a waiting key is released once Android holds its notification`() {
        assertEquals(setOf("c"), plan(held = held("c")).release)
    }

    @Test
    fun `nothing waits once the longest snooze has run out`() {
        val plan = plan(expired = true)
        assertEquals(emptySet<String>(), plan.waiting)
        assertEquals(keys, plan.forget)
    }

    @Test
    fun `when Android can't say what it holds, every hidden key is tried once and kept`() {
        val first = plan(visible = setOf("a"), held = null)
        assertEquals(setOf("b", "c"), first.release)
        assertEquals(setOf("a"), first.forget)

        val second = plan(visible = setOf("a"), held = null, released = setOf("b", "c"))
        assertEquals(emptySet<String>(), second.release)
        assertEquals(setOf("b", "c"), second.waiting)
    }

    @Test
    fun `the rest of a group Android snoozed along comes back too`() {
        val plan = plan(held = mapOf("a" to "chat", "child" to "chat", "someone else's" to "mail"))
        assertEquals(setOf("a", "child"), plan.release)
    }

    @Test
    fun `the rest of a group comes back when only its summary is visible again`() {
        groups["a"] = "chat"
        val plan = plan(visible = setOf("a"), held = mapOf("child" to "chat", "someone else's" to "mail"))
        assertEquals(setOf("child"), plan.release)
        assertEquals(setOf("a"), plan.forget)
    }

    @Test
    fun `a snooze Android has not carried out yet is released, though still visible`() {
        val plan = plan(visible = setOf("a", "b"), recent = setOf("a", "unknown"))
        assertEquals(setOf("a"), plan.release)
        assertEquals(setOf("b"), plan.forget)
    }

    @Test
    fun `a released key is forgotten only once Android let go of it`() {
        val plan = plan(held = held("a"), released = setOf("a", "b"))
        assertEquals("Android refused this one: again", setOf("a"), plan.release)
        assertEquals(setOf("b"), plan.forget)
        assertEquals(setOf("c"), plan.waiting)
    }
}
