package to.wim.snoozer.tasker

import to.wim.snoozer.tasker.TaskerContract.Command
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskerContractTest {
    @Test
    fun `every command round-trips through its id`() {
        Command.entries.forEach { command ->
            assertEquals(command, Command.fromId(command.id))
        }
    }

    @Test
    fun `ids are stable because Tasker stores them in user tasks`() {
        assertEquals("snooze", Command.SNOOZE.id)
        assertEquals("unsnooze", Command.UNSNOOZE.id)
        assertEquals("toggle", Command.TOGGLE.id)
    }

    @Test
    fun `unknown or missing ids are rejected`() {
        assertNull(Command.fromId(null))
        assertNull(Command.fromId(""))
        assertNull(Command.fromId("SNOOZE"))
        assertNull(Command.fromId("delete-everything"))
    }

    @Test
    fun `with notification access every command runs as asked`() {
        for (command in Command.entries) assertEquals(command, TaskerContract.possible(command, hasAccess = true))
    }

    @Test
    fun `without notification access snoozing can only be switched off`() {
        assertNull(TaskerContract.possible(Command.SNOOZE, hasAccess = false))
        assertEquals(Command.UNSNOOZE, TaskerContract.possible(Command.UNSNOOZE, hasAccess = false))
        assertEquals(Command.UNSNOOZE, TaskerContract.possible(Command.TOGGLE, hasAccess = false))
    }
}
