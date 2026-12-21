package to.wim.snoozer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnoozedKeysTest {
    private val full = (1..SnoozedKeys.TIDY_ABOVE).mapTo(HashSet()) { "key$it" }

    @Test
    fun `a short list just grows, without asking Android`() {
        assertEquals(setOf("a", "b"), SnoozedKeys.add(setOf("a"), setOf("b")) { error("not needed") })
    }

    @Test
    fun `a new key is kept when the list is full`() {
        assertTrue("new" in SnoozedKeys.add(full, setOf("new")) { full })
        assertTrue("new" in SnoozedKeys.add(full, setOf("new")) { emptySet() })
    }

    @Test
    fun `a full list drops what Android no longer holds`() {
        assertEquals(setOf("key1", "key2", "new"), SnoozedKeys.add(full, setOf("new")) { setOf("key1", "key2", "other") })
    }

    @Test
    fun `nothing is dropped when Android can't say what it holds`() {
        assertEquals(full + "new", SnoozedKeys.add(full, setOf("new")) { emptySet() })
    }
}
