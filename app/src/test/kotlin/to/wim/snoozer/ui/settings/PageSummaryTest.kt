package to.wim.snoozer.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import to.wim.snoozer.data.ThemeMode

class PageSummaryTest {
    @Test
    fun snoozingIsOffWhenNothingIsOn() {
        assertEquals(PageSummary.Off, PageSummary.forSnoozing(toastEnabled = false, indicatorEnabled = false))
    }

    @Test
    fun snoozingCountsTheSwitchesThatAreOn() {
        assertEquals(PageSummary.Count(1, 2), PageSummary.forSnoozing(toastEnabled = true, indicatorEnabled = false))
        assertEquals(PageSummary.Count(1, 2), PageSummary.forSnoozing(toastEnabled = false, indicatorEnabled = true))
        assertEquals(PageSummary.Count(2, 2), PageSummary.forSnoozing(toastEnabled = true, indicatorEnabled = true))
    }

    @Test
    fun modeShowsUnsupportedBeforeItsSwitch() {
        assertEquals(PageSummary.Unsupported, PageSummary.forMode(supported = false, enabled = true))
        assertEquals(PageSummary.On, PageSummary.forMode(supported = true, enabled = true))
        assertEquals(PageSummary.Off, PageSummary.forMode(supported = true, enabled = false))
    }

    @Test
    fun bedtimeFollowsItsSwitch() {
        assertEquals(PageSummary.On, PageSummary.forBedtime(true))
        assertEquals(PageSummary.Off, PageSummary.forBedtime(false))
    }

    @Test
    fun appearanceShowsTheTheme() {
        assertEquals(PageSummary.Theme(ThemeMode.Dark), PageSummary.forAppearance(ThemeMode.Dark))
    }

    @Test
    fun aPageThatIsOnButBlockedNeedsSetup() {
        assertEquals(PageSummary.SetupNeeded, PageSummary.forSnoozing(toastEnabled = true, indicatorEnabled = true, indicatorBlocked = true))
        assertEquals(PageSummary.SetupNeeded, PageSummary.forMode(supported = true, enabled = true, blocked = true))
        assertEquals(PageSummary.Unsupported, PageSummary.forMode(supported = false, enabled = true, blocked = true))
        assertEquals(PageSummary.SetupNeeded, PageSummary.forBedtime(follow = true, ready = false))
        assertEquals(PageSummary.Off, PageSummary.forBedtime(follow = false, ready = false))
    }
}
