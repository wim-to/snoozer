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
    fun `when Android can't say, snoozing goes on`() {
        held = null
        assertTrue(room.take(500, now = 0))
    }
}
