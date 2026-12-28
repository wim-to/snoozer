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

    private fun posted(
        key: String,
        at: Long,
        app: String = "chat",
        group: String? = null,
        header: Boolean = false,
    ) = RestoreRun.Posted(key, app, at, group, header)

    @Test
    fun `of an app with too many the newest come back, the rest waits for room`() {
        val held = listOf(posted("a", 1), posted("b", 3), posted("c", 2), posted("mail", 1, "mail"))
        val release = setOf("a", "b", "c", "mail")
        assertEquals(setOf("b", "c", "mail"), RestoreRun.withRoom(release, held, emptyList(), most = 2))
        assertEquals(setOf("b", "mail"), RestoreRun.withRoom(release, held, listOf(posted("new", 9)), most = 2))
        assertEquals(setOf("mail"), RestoreRun.withRoom(release, held, List(5) { posted("new$it", 9) }, most = 2))
    }

    @Test
    fun `everything comes back when it fits, also what Android said nothing about`() {
        val release = setOf("a", "b", "unknown")
        // "b" is on its way out: visible, but it counts as one that comes back.
        assertEquals(release, RestoreRun.withRoom(release, listOf(posted("a", 1)), listOf(posted("b", 2)), most = 2))
    }

    @Test
    fun `the header of a group comes back with the first of it, however old it is`() {
        val held = listOf(posted("header", 0, group = "g", header = true)) + (1..4).map { posted("$it", it.toLong(), group = "g") }
        val release = held.map { it.key }.toSet()
        assertEquals(setOf("header", "4", "3"), RestoreRun.withRoom(release, held, emptyList(), most = 3))
        assertEquals("it all fits", release, RestoreRun.withRoom(release, held, emptyList(), most = 5))
        assertEquals("only the header fits", emptySet<String>(), RestoreRun.withRoom(release, held, emptyList(), most = 1))
        val shown = listOf(posted("header", 0, group = "g", header = true))
        assertEquals("the header is back already", setOf("4", "3"), RestoreRun.withRoom(release - "header", held.drop(1), shown, most = 3))
    }

    @Test
    fun `every group gets something back before one group gets the rest`() {
        // Up to Android 14 a new notification of a group that waits completely is hidden along with its header.
        val held =
            listOf(posted("ha", 1, group = "a", header = true), posted("hb", 1, group = "b", header = true)) +
                (1..5).map { posted("a$it", 100L + it, group = "a") } + (1..5).map { posted("b$it", it.toLong(), group = "b") }
        val release = held.map { it.key }.toSet()
        assertEquals(setOf("ha", "a5", "a4", "hb", "b5"), RestoreRun.withRoom(release, held, emptyList(), most = 5))
        assertEquals(setOf("ha", "a5", "a4"), RestoreRun.withRoom(release, held, emptyList(), most = 3))
    }

    @Test
    fun `a header without a group, and another group, come back as any other`() {
        val lone = posted("lone", 9, group = "x", header = true)
        val held = listOf(lone, posted("h", 8, group = "y", header = true), posted("y1", 7, group = "y"), posted("old", 1))
        val release = held.map { it.key }.toSet()
        assertEquals(setOf("lone", "h", "y1"), RestoreRun.withRoom(release, held, emptyList(), most = 3))
    }
}
