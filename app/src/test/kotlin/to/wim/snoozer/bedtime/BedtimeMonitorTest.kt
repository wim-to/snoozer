package to.wim.snoozer.bedtime

import org.junit.Assert.assertEquals
import org.junit.Test

class BedtimeMonitorTest {
    @Test
    fun `adb commands grant both permissions to the installed package`() {
        assertEquals(
            listOf(
                "adb shell pm grant to.wim.snoozer.debug android.permission.DUMP",
                "adb shell pm grant to.wim.snoozer.debug android.permission.PACKAGE_USAGE_STATS",
            ),
            BedtimeMonitor.adbCommands("to.wim.snoozer.debug"),
        )
    }
}
