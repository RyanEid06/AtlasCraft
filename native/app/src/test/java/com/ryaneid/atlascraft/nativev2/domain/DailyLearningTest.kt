package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyLearningTest {
    private val lebanon = Country("LB", "Lebanon", "Beirut", "Asia", "West Asia", "", emptyList())
    private val japan = Country("JP", "Japan", "Tokyo", "Asia", "East Asia", "", emptyList())
    private val countries = listOf(lebanon, japan)

    @Test
    fun lessonFillsPartialCountryGapsThenReinforcesAnExhaustedCurriculum() {
        val exposed = setOf("country.LB.capital")
        val lesson = dailyContent(DailyKind.LESSON, 10L, 1, countries, exposed, emptyMap())
        assertEquals(listOf(lebanon), lesson.introductions)
        assertEquals(setOf("country.LB.location", "country.LB.flag"), lesson.questions.map { it.skillId }.toSet())
        assertEquals(lesson.questions.map { it.skillId }.toSet(), lesson.newSkills)
        assertEquals(lesson, dailyContent(DailyKind.LESSON, 10L, 1, countries, exposed, emptyMap()))
        val all = countries.flatMap { country -> countryLessonSkills.map { "country.${country.code}.$it" } }.toSet()
        val reinforced = dailyContent(DailyKind.LESSON, 11L, 3, countries, all, emptyMap())
        assertTrue(reinforced.introductions.isEmpty())
        assertEquals(3, reinforced.questions.size)
    }

    @Test
    fun puzzleAvoidsYesterdayWhenAlternativesExistAndRetainsDueSkills() {
        val bank = List(12) { index -> lebanon.copy(code = "T$index", name = "Country $index", capital = "Capital $index") }
        val exposed = bank.map { "country.${it.code}.flag" }.toSet()
        val before = dailyContent(DailyKind.PUZZLE, 10, 3, bank, exposed, emptyMap()).questions.map { it.skillId }.toSet()
        val due = before.first()
        val next = dailyContent(DailyKind.PUZZLE, 11, 3, bank, exposed,
            mapOf(due to RecallState(dueDay = 11)), previousSkills = before).questions
        assertEquals(setOf(due), next.map { it.skillId }.toSet().intersect(before))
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
