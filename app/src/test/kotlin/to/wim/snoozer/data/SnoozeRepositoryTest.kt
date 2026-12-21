package to.wim.snoozer.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SnoozeRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After fun stop() = scope.cancel()

    private fun store(name: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(startOverWhenDamaged(), scope = scope) { folder.root.resolve("$name.preferences_pb") }

    private fun repository() = SnoozeRepository(store("state"), store("settings"), scope)

    private suspend fun SnoozeRepository.awaitSnoozed(expected: Boolean) = withTimeout(5_000) { snoozeEnabled.first { it == expected } }

    @Test
    fun `a damaged file starts over and can be written again`() =
        runBlocking {
            for (name in listOf("state", "settings")) folder.root.resolve("$name.preferences_pb").writeBytes(ByteArray(40) { -1 })
            val repository = repository()

            repository.setSnoozeEnabled(true)
            repository.setModeName("Quiet")

            repository.awaitSnoozed(true)
            assertEquals("Quiet", withTimeout(5_000) { repository.modeName.first { it.isNotEmpty() } })
        }

    @Test
    fun `keys stay until they are forgotten`() =
        runBlocking {
            val repository = repository()
            repository.addSnoozedKeys(setOf("a", "b", "c")) { emptySet() }

            assertEquals(setOf("a", "b", "c"), repository.snoozedKeys())
            repository.forgetSnoozedKeys(setOf("a", "b"))
            assertEquals(setOf("c"), repository.snoozedKeys())
            repository.forgetSnoozedKeys(setOf("c"))
            assertTrue(repository.snoozedKeys().isEmpty())
        }

    @Test
    fun `Bedtime switches snoozing on and off again`() =
        runBlocking {
            val repository = repository()
            repository.onBedtimeReading(active = true)
            repository.awaitSnoozed(true)
            repository.onBedtimeReading(active = false)
            repository.awaitSnoozed(false)
            Unit
        }

    @Test
    fun `a manual unsnooze during Bedtime is respected`() =
        runBlocking {
            val repository = repository()
            repository.onBedtimeReading(active = true)
            repository.setSnoozeEnabled(false)
            repository.onBedtimeReading(active = true)

            assertTrue("toggling must start from off", repository.toggleSnooze())
        }

    @Test
    fun `Bedtime ending leaves a manual snooze on`() =
        runBlocking {
            val repository = repository()
            repository.setSnoozeEnabled(true)
            repository.onBedtimeReading(active = true)
            repository.onBedtimeReading(active = false)

            assertEquals("toggling must start from on", false, repository.toggleSnooze())
        }
}
