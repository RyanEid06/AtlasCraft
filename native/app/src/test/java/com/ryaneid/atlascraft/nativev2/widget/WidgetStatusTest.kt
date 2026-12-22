package com.ryaneid.atlascraft.nativev2.widget

import com.ryaneid.atlascraft.nativev2.domain.DailyKind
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
    fun realStudyUpdatesTheSameSingleAction() {
        val before = resolveWidgetPrompt(12, emptyList(), null, 0)
        val after = resolveWidgetPrompt(12, emptyList(), null, 2)
        assertEquals(WidgetRoute.LESSON, after.route)
        assertEquals("Start learning", after.action)
        assertEquals(null, before.progress)
        assertEquals("2 facts studied", after.progress)
    }

    @Test
    fun unfinishedPuzzleCanResumeBeforeAnUnfinishedLesson() {
        val puzzle = WidgetDailyActivity(12, DailyKind.PUZZLE, started = true, finished = false)
        val lesson = WidgetDailyActivity(12, DailyKind.LESSON, started = true, finished = false)
        val activePuzzle = resolveWidgetPrompt(12, listOf(lesson, puzzle), null, 0)
        assertEquals(WidgetRoute.PUZZLE, activePuzzle.route)
        assertEquals("Keep playing", activePuzzle.action)
        val donePuzzle = resolveWidgetPrompt(12, listOf(lesson, puzzle.copy(finished = true)), null, 0)
        assertEquals(WidgetRoute.LESSON, donePuzzle.route)
        assertEquals("Keep learning", donePuzzle.action)
    }

    @Test
    fun resumableRoundLabelAndDestinationMatchTheActualSession() {
        val lesson = WidgetDailyActivity(12, DailyKind.LESSON, true, false, "lesson")
        val puzzle = WidgetDailyActivity(12, DailyKind.PUZZLE, true, false, "puzzle")
        val assignments = listOf(lesson, puzzle)
        val ordinary = resolveWidgetPrompt(12, assignments, null, 3, "ordinary", "Europe")
        assertEquals("Resume practice", ordinary.action)
        assertEquals(WidgetRoute.PRACTICE, ordinary.route)
        assertEquals(WidgetRoute.LESSON, resolveWidgetPrompt(12, assignments, null, 3, "lesson").route)
        assertEquals(WidgetRoute.PUZZLE, resolveWidgetPrompt(12, assignments, null, 3, "puzzle").route)
        assertEquals(WidgetRoute.LESSON, resolveWidgetPrompt(13, assignments, null, 3, "puzzle").route)
    }

    @Test
    fun anUnfinishedCountryStudyRoundOpensItsRestorableView() {
        val finishedPuzzle = WidgetDailyActivity(12, DailyKind.PUZZLE, true, true, "puzzle")
        val resume = resolveWidgetPrompt(12, listOf(finishedPuzzle), null, 3, countryStudyRegion = "Northern Europe")
        assertEquals(WidgetPrompt("Resume study", "Northern Europe", WidgetRoute.COUNTRY_STUDY, "3 facts studied"), resume)
        assertEquals(null, widgetCountryStudyRegion(-1, "Europe", "Northern Europe"))
        assertEquals(null, widgetCountryStudyRegion(-2, "Europe", "Northern Europe"))
        assertEquals("Northern Europe", widgetCountryStudyRegion(2, "Europe", "Northern Europe"))
        assertEquals("Europe", widgetCountryStudyRegion(0, "Europe", ""))
        assertEquals("World", widgetCountryStudyRegion(0, "", ""))
    }

    @Test
    fun dayRolloverClearsPriorDayCompletionButKeepsStudyProgress() {
        val done = DailyKind.entries.map { WidgetDailyActivity(12, it, started = true, finished = true) }
        assertEquals(WidgetRoute.ATLAS, resolveWidgetPrompt(12, done, 12, 1).route)
        val tomorrow = resolveWidgetPrompt(13, done, 12, 1)
        assertEquals(WidgetRoute.LESSON, tomorrow.route)
        assertEquals("Start learning", tomorrow.action)
        assertEquals("1 fact studied", tomorrow.progress)
        assertEquals(WidgetRoute.ATLAS, resolveWidgetPrompt(11, done, 12, 1).route)
    }

    @Test
    fun nextWidgetRefreshTargetsLocalMidnightAcrossDaylightSaving() {
        val zone = TimeZone.getTimeZone("America/New_York")
        val start = Calendar.getInstance(zone).apply { clear(); set(2026, Calendar.MARCH, 8, 0, 0) }.timeInMillis
        val end = nextWidgetRefresh(start, zone)
        val localEnd = Calendar.getInstance(zone).apply { timeInMillis = end }
        assertEquals(9, localEnd.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, localEnd.get(Calendar.HOUR_OF_DAY))
        assertEquals(23L * 60 * 60 * 1000, end - start)
    }


    @Test
    fun changedTimeZoneReschedulesToTheNewLocalMidnight() {
        val utc = TimeZone.getTimeZone("UTC")
        val beirut = TimeZone.getTimeZone("Asia/Beirut")
        val now = Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.DECEMBER, 20, 18, 0) }.timeInMillis
        val local = Calendar.getInstance(beirut).apply { timeInMillis = nextWidgetRefresh(now, beirut) }
        assertEquals(21, local.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, local.get(Calendar.HOUR_OF_DAY))
        assertEquals(2L * 60 * 60 * 1000, nextWidgetRefresh(now, utc) - nextWidgetRefresh(now, beirut))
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
