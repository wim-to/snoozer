package to.wim.snoozer.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnoozeRoomTest {
    private var held: Int? = 0
    private var asked = 0
    private val room =
        SnoozeRoom {
            asked++
            held
        }

    @Test
    fun `Android is not asked while few are remembered`() {
        assertTrue(room.take(remembered = 100, now = 0))
        assertEquals(0, asked)
    }

    @Test
    fun `snoozing stops before Android's own limit, so releasing still works`() {
        held = SnoozeRoom.MOST_HELD - 2
        assertTrue(room.take(500, now = 0))
        assertTrue(room.take(500, now = 0))
        assertEquals(1, asked)
        held = SnoozeRoom.MOST_HELD
        assertFalse(room.take(500, now = 60_000))
    }

    @Test
    fun `when full, Android is asked again after a while, not for each notification`() {
        held = SnoozeRoom.MOST_HELD
        repeat(50) { assertFalse(room.take(500, now = 1_000)) }
        assertEquals(1, asked)
        held = 10
        assertTrue(room.take(500, now = 1_000 + SnoozeRoom.ASK_AGAIN_MS))
    }

    @Test
    fun `switching on again asks at once`() {
        held = SnoozeRoom.MOST_HELD
        assertFalse(room.take(500, now = 0))
        held = 0
        room.reset()
        assertTrue(room.take(500, now = 1))
    }

    @Test
    fun `after a phone restart the snoozes from before still take their places`() {
        val before = (1..380).map { "before$it" }.toSet()
        val held = (1..20).map { "new$it" }.toSet()

        fun places(
            since: Long?,
            now: Long,
            leftover: Set<String> = emptySet(),
        ) = SnoozeRoom.places(held, before + held, leftover, since, now, snoozeLasts = 1_000)
        assertEquals(400, places(since = 0, now = 999))
        assertEquals("run out by now", 20, places(since = 0, now = 1_000))
        assertEquals("left from an earlier snooze", 20, places(since = 0, now = 5, leftover = before))
        assertEquals("held again", 400, places(since = 0, now = 5, leftover = held))
        assertEquals("not known", 20, places(since = null, now = 5))
        assertEquals("the clock went back", 20, places(since = 10, now = 5))
    }

    @Test
    fun `when Android can't say, snoozing goes on`() {
        held = null
        assertTrue(room.take(500, now = 0))
    }
}
