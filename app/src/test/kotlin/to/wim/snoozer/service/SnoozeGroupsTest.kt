package to.wim.snoozer.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import to.wim.snoozer.service.SnoozeGroups.Member

class SnoozeGroupsTest {
    private val child = Member("child", "g", summary = false, live = false)
    private val liveSummary = Member("summary", "g", summary = true, live = true)
    private val summary = liveSummary.copy(live = false)
    private val call = Member("call", "g", summary = false, live = true)

    @Test
    fun `the only child of a live summary stays`() {
        assertTrue(SnoozeGroups.takesSummaryAlong(child, listOf(child, liveSummary), emptySet()))
        // Also before Android lists the child itself.
        assertTrue(SnoozeGroups.takesSummaryAlong(child, listOf(liveSummary), emptySet()))
    }

    @Test
    fun `of several children the last one stays`() {
        val second = child.copy(key = "second")
        val visible = listOf(child, second, liveSummary)
        assertFalse(SnoozeGroups.takesSummaryAlong(child, visible, emptySet()))
        assertTrue("the first is on its way out", SnoozeGroups.takesSummaryAlong(second, visible, setOf("child")))
    }

    @Test
    fun `an ordinary summary, or another group's, may go along`() {
        assertFalse(SnoozeGroups.takesSummaryAlong(child, listOf(child, summary), emptySet()))
        assertFalse(SnoozeGroups.takesSummaryAlong(child, listOf(child, liveSummary.copy(group = "h")), emptySet()))
        assertFalse(SnoozeGroups.takesSummaryAlong(child, listOf(child, call), emptySet()))
    }

    @Test
    fun `a call hidden with its group comes back with the summary, the rest stays hidden`() {
        assertEquals(listOf(summary, call), SnoozeGroups.wronglyHeld(listOf(child, summary, call)))
    }

    @Test
    fun `a call that is the summary itself comes back`() {
        assertEquals(listOf(liveSummary), SnoozeGroups.wronglyHeld(listOf(child, liveSummary)))
    }

    @Test
    fun `a message that became a call comes back without a group`() {
        assertEquals(listOf(call), SnoozeGroups.wronglyHeld(listOf(call, child.copy(group = "h"))))
    }

    @Test
    fun `nothing comes back without a call in the group`() {
        assertEquals(emptyList<Member>(), SnoozeGroups.wronglyHeld(listOf(child, summary)))
    }
}
