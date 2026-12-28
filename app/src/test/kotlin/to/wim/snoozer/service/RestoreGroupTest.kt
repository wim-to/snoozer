package to.wim.snoozer.service

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A large group coming back round by round, against a small model of Android's own code (SnoozeHelper and
 * NotificationManagerService): the first of a group brings its header along, and up to Android 14 the header's old
 * snooze time stays known, so a header that wasn't released is snoozed again with all of its visible group.
 */
class RestoreGroupTest {
    private data class Item(
        val key: String,
        val at: Long,
        val header: Boolean,
    )

    private class AndroidModel(
        val forgetsHeaderTime: Boolean,
    ) {
        val held = LinkedHashMap<String, Pair<Item, Long>>()
        val visible = LinkedHashMap<String, Item>()
        var now = 0L
        private val until = HashMap<String, Long>()

        fun snooze(
            item: Item,
            time: Long,
        ) {
            val along = if (item.header) visible.values.filter { it.key != item.key } else emptyList()
            for (one in along + item) {
                visible.remove(one.key)
                held[one.key] = one to time
                until[one.key] = time
            }
        }

        fun advance(ms: Long) {
            now += ms
            for (item in held.values.filter { it.second <= now }.map { it.first }) {
                if (held.remove(item.key) == null) continue
                until.remove(item.key)
                post(item)
            }
        }

        private fun post(item: Item) {
            val time = until[item.key] ?: 0
            if (time > now) return snooze(item, time)
            visible[item.key] = item
            if (item.header) return
            val header = held.values.firstOrNull { it.first.header }?.first ?: return
            held.remove(header.key)
            if (forgetsHeaderTime) until.remove(header.key)
            post(header)
        }
    }

    private fun visibleAfterRestore(
        forgetsHeaderTime: Boolean,
        children: Int,
        most: Int,
        headerAt: Long,
    ): Int {
        val android = AndroidModel(forgetsHeaderTime)
        val group = listOf(Item("header", headerAt, header = true)) + (1..children).map { Item("$it", it.toLong(), header = false) }
        group.forEach { android.snooze(it, 1_000_000_000) }

        fun posted(item: Item) = RestoreRun.Posted(item.key, "app", item.at, "g", item.header)
        repeat(10) {
            val held = android.held.values.map { posted(it.first) }
            val release = RestoreRun.withRoom(android.held.keys.toSet(), held, android.visible.values.map(::posted), most)
            release.forEach { key -> android.held[key]?.let { android.snooze(it.first, android.now + 1_000) } }
            android.advance(3_000)
        }
        return android.visible.size
    }

    @Test
    fun `as many of a large group as fit come back, on every Android version`() {
        for (forgets in listOf(false, true)) {
            for (headerAt in listOf(0L, 1_000L)) {
                val case = "forgets=$forgets headerAt=$headerAt"
                assertEquals(case, 45, visibleAfterRestore(forgets, children = 60, most = 45, headerAt = headerAt))
                assertEquals(case, 20, visibleAfterRestore(forgets, children = 21, most = 20, headerAt = headerAt))
                assertEquals(case, 41, visibleAfterRestore(forgets, children = 40, most = 45, headerAt = headerAt))
            }
        }
    }
}
