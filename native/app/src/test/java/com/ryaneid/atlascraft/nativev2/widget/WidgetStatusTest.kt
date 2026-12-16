package com.ryaneid.atlascraft.nativev2.widget

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStatusTest {
    @Test
    fun dailyActivityShowsExactlyOneRelevantAction() {
        assertEquals(WidgetPrompt("Start learning", "Daily challenge", WidgetRoute.LESSON),
            widgetPrompt(false, false, false, false))
        assertEquals(WidgetPrompt("Keep learning", "Daily challenge", WidgetRoute.LESSON),
            widgetPrompt(false, true, false, false))
        assertEquals(WidgetPrompt("Play puzzle", "Daily puzzle", WidgetRoute.PUZZLE),
            widgetPrompt(true, false, false, false))
        assertEquals(WidgetPrompt("Keep playing", "Daily puzzle", WidgetRoute.PUZZLE),
            widgetPrompt(true, false, false, true))
        assertEquals(WidgetPrompt("Explore Atlas", "Daily goals done", WidgetRoute.ATLAS),
            widgetPrompt(true, true, true, true))
        assertEquals(WidgetRoute.LESSON, widgetPrompt(false, false, true, false).route)
    }

    @Test
    fun nextReminderUsesLocalWallTimeAfterSpringForward() {
        val zone = TimeZone.getTimeZone("America/New_York")
        val dayBefore = Calendar.getInstance(zone).apply { clear(); set(2026, Calendar.MARCH, 7, 18, 0) }.timeInMillis
        val next = Calendar.getInstance(zone).apply { timeInMillis = nextReminder(dayBefore, 18 * 60, zone) }
        assertEquals(8, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(23L * 60 * 60 * 1000, next.timeInMillis - dayBefore)
    }
}
