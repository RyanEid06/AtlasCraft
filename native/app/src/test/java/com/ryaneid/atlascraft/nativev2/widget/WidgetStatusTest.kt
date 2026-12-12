package com.ryaneid.atlascraft.nativev2.widget

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStatusTest {
    @Test
    fun switchesMascotAcrossTheDayAndPrioritizesStreakRisk() {
        fun mood(hour: Int, streak: Int = 0) = widgetStatus("Ryan", hour, streak, false, false, false, false, 0).mood
        val moods = listOf(MascotMood.SLEEPING, MascotMood.HAPPY, MascotMood.CURIOUS,
            MascotMood.ENCOURAGING, MascotMood.IMPATIENT)
        assertEquals(moods, listOf(5, 8, 12, 15, 18).map { mood(it) })
        assertEquals(listOf(MascotMood.WORRIED, MascotMood.ANGRY, MascotMood.PANICKING), listOf(19, 21, 23).map { mood(it, 3) })
        assertEquals(MascotMood.SAD, widgetStatus("Ryan", 10, 0, false, true, false, false, 0).mood)
    }

    @Test
    fun completionSelectsPersonalizedMilestonesAndTheNextRelevantAction() {
        val milestone = widgetStatus("Ryan", 20, 30, true, false, true, false, 2)
        assertEquals(MascotMood.MILESTONE, milestone.mood)
        assertEquals(WidgetRoute.REVIEW, milestone.primary)
        assertTrue(milestone.message.contains("30") && milestone.message.contains("Ryan"))
        assertEquals(MascotMood.PROUD, widgetStatus("Ryan", 13, 1, true, false, true, false, 0).mood)
        assertEquals(MascotMood.EXCITED, widgetStatus("Ryan", 13, 1, true, false, false, true, 0).mood)
        assertEquals(WidgetRoute.HOME, widgetStatus("Ryan", 13, 1, true, false, true, true, 0).primary)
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
