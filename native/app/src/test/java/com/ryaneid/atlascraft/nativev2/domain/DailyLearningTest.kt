package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyLearningTest {
    private val lebanon = Country("LB", "Lebanon", "Beirut", "Asia", "West Asia", "", emptyList())
    private val japan = Country("JP", "Japan", "Tokyo", "Asia", "East Asia", "", emptyList())
    private val countries = listOf(lebanon, japan)

    @Test
    fun lessonIntroducesUnseenCountriesThenReinforcesAnExhaustedCurriculum() {
        val exposed = setOf("country.LB.capital")
        val lesson = dailyContent(DailyKind.LESSON, 10L, 1, countries, exposed, emptyMap())
        assertEquals(listOf(japan), lesson.introductions)
        assertEquals(setOf("country.JP.location", "country.JP.flag", "country.JP.capital"), lesson.questions.map { it.skillId }.toSet())
        assertEquals(lesson, dailyContent(DailyKind.LESSON, 10L, 1, countries, exposed, emptyMap()))
        val reinforced = dailyContent(DailyKind.LESSON, 11L, 3, countries, exposed + "country.JP.capital", emptyMap())
        assertTrue(reinforced.introductions.isEmpty())
        assertEquals(2, reinforced.questions.size)
    }

    @Test
    fun puzzleOnlyUsesExposedSkillsAndPrefersOverdueRecall() {
        assertTrue(dailyContent(DailyKind.PUZZLE, 10L, 3, countries, emptySet(), emptyMap()).questions.isEmpty())
        val due = "country.JP.capital"
        val exposed = setOf("country.LB.capital", due)
        val puzzle = dailyContent(DailyKind.PUZZLE, 10L, 3, countries, exposed,
            mapOf(due to RecallState(dueDay = 9L)))
        assertEquals(listOf(due, "country.LB.capital"), puzzle.questions.map { it.skillId })
    }

    @Test
    fun streakCountsDistinctActivityDaysAndKeepsYesterdayAlive() {
        val days = listOf(2L, 3L, 4L, 9L, 9L, 10L, 13L)
        assertEquals(Streak(2, 3), activityStreak(days, 11L))
        assertEquals(Streak(0, 3), activityStreak(days, 12L))
        assertEquals(Streak(1, 3), activityStreak(days, 13L))
        assertEquals(Streak(0, 0), activityStreak(emptyList(), 20L))
    }
}
