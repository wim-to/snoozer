package to.wim.snoozer.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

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
    fun `keys that wait expire once, from the first time they were left`() =
        runBlocking {
            val repository = repository()
            repository.addSnoozedKeys(setOf("a", "b")) { emptySet() }
            repository.forgetSnoozedKeys(setOf("a"), waitUntil = 100)
            repository.forgetSnoozedKeys(emptySet(), waitUntil = 500)

            assertEquals(false, repository.snoozedKeysExpired(now = 100))
            assertTrue("the first deadline counts", repository.snoozedKeysExpired(now = 101))
        }

    @Test
    fun `a new snooze or an empty list ends the waiting`() =
        runBlocking {
            val repository = repository()
            repository.addSnoozedKeys(setOf("a", "b")) { emptySet() }
            repository.forgetSnoozedKeys(setOf("a"), waitUntil = 100)
            repository.addSnoozedKeys(setOf("c")) { emptySet() }
            assertEquals(false, repository.snoozedKeysExpired(now = 1_000))

            repository.forgetSnoozedKeys(emptySet(), waitUntil = 100)
            repository.forgetSnoozedKeys(setOf("b", "c"))
            assertTrue(repository.snoozedKeys().isEmpty())
            assertEquals(false, repository.snoozedKeysExpired(now = 1_000))
        }

    @Test
    fun `switching snoozing on ends the waiting`() =
        runBlocking {
            val repository = repository()
            repository.addSnoozedKeys(setOf("a", "b")) { emptySet() }
            repository.forgetSnoozedKeys(setOf("a"), waitUntil = 100)
            repository.setSnoozeEnabled(true)
            assertEquals(false, repository.snoozedKeysExpired(now = 1_000))
        }

    @Test
    fun `the start of a snooze stays when it is switched on again`() =
        runBlocking {
            val repository = repository()

            suspend fun since(known: Boolean) = withTimeout(5_000) { repository.snoozingSince.first { (it != null) == known } }
            repository.setSnoozeEnabled(true)
            val start = since(known = true)
            Thread.sleep(5)
            repository.setSnoozeEnabled(true)
            repository.setToastEnabled(true)
            assertEquals(start, since(known = true))
            repository.setSnoozeEnabled(false)
            assertEquals(null, since(known = false))
        }

    @Test
    fun `keys left when snoozing is switched on are known as leftover, later ones not`() =
        runBlocking {
            val repository = repository()

            suspend fun awaitLeftover(expected: Set<String>) = withTimeout(5_000) { repository.leftoverKeys.first { it == expected } }
            repository.setSnoozeEnabled(true)
            repository.addSnoozedKeys(setOf("a")) { emptySet() }
            repository.setSnoozeEnabled(true)
            repository.awaitSnoozed(true)
            awaitLeftover(emptySet())
            repository.setSnoozeEnabled(false)
            repository.setSnoozeEnabled(true)
            awaitLeftover(setOf("a"))
            repository.addSnoozedKeys(setOf("b")) { emptySet() }
            repository.setSnoozeEnabled(true)
            assertEquals(setOf("a", "b"), repository.snoozedKeys())
            awaitLeftover(setOf("a"))
            Unit
        }

    @Test
    fun `a read that fails once is tried again and keeps what was read before`() =
        runBlocking {
            var reads = 0
            val good = store("state").data.first()
            val flow =
                flow {
                    if (reads++ == 0) {
                        emit(good)
                        throw IOException("once")
                    }
                    emit(good)
                }
            assertEquals(2, flow.retryingReads(waitMs = 1).take(2).toList().size)
            assertEquals(2, reads)
        }

    @Test
    fun `a file that can't be read at all counts as empty`() =
        runBlocking {
            val broken = flow<Preferences> { throw IOException("always") }
            assertTrue(withTimeout(5_000) { broken.retryingReads(waitMs = 1).first() }.asMap().isEmpty())
        }

    @Test
    fun `whoever needs the real values waits for a read that works`() =
        runBlocking {
            var reads = 0
            val flow = flow { if (reads++ < 3) throw IOException("not yet") else emit(emptyPreferences()) }
            withTimeout(5_000) { flow.retryingReads(waitMs = 1, emptyAtFirst = false).first() }
            assertEquals(4, reads)
        }

    @Test
    fun `Bedtime switches snoozing on and off again`() =
        runBlocking {
            val repository = repository()
            repository.setFollowBedtime(true)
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
            repository.setFollowBedtime(true)
            repository.onBedtimeReading(active = true)
            repository.setSnoozeEnabled(false)
            repository.onBedtimeReading(active = true)

            assertTrue("toggling must start from off", repository.toggleSnooze())
        }

    @Test
    fun `Bedtime ending leaves a manual snooze on`() =
        runBlocking {
            val repository = repository()
            repository.setFollowBedtime(true)
            repository.setSnoozeEnabled(true)
            repository.onBedtimeReading(active = true)
            repository.onBedtimeReading(active = false)

            assertEquals("toggling must start from on", false, repository.toggleSnooze())
        }

    @Test
    fun `Follow Bedtime switched off and on during Bedtime still ends its snooze`() =
        runBlocking {
            val repository = repository()
            repository.setFollowBedtime(true)
            repository.onBedtimeReading(active = true)
            repository.awaitSnoozed(true)

            repository.setFollowBedtime(false)
            repository.setFollowBedtime(true)
            repository.onBedtimeReading(active = true)
            repository.onBedtimeReading(active = false)
            repository.awaitSnoozed(false)
            assertEquals(false, repository.isSnoozeStored())
        }

    @Test
    fun `a snooze switched off and on by hand during Bedtime is not Bedtime's any more`() =
        runBlocking {
            val repository = repository()
            repository.setFollowBedtime(true)
            repository.onBedtimeReading(active = true)
            repository.toggleSnooze()
            repository.setSnoozeEnabled(true)
            repository.onBedtimeReading(active = false)
            assertEquals(true, repository.isSnoozeStored())
        }

    @Test
    fun `a Bedtime reading that comes in after switching Follow Bedtime off does nothing`() =
        runBlocking {
            val repository = repository()
            repository.setFollowBedtime(true)
            repository.setFollowBedtime(false)
            repository.onBedtimeReading(active = true)

            assertEquals(false, repository.isSnoozeStored())
        }
}
