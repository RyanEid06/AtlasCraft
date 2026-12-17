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
        val before = dailyPracticeChallenges(10, bank, exposed, emptyMap()).map { it.skillId }.toSet()
        assertEquals(3, before.size)
        val due = before.first()
        val next = dailyPracticeChallenges(11, bank, exposed,
            mapOf(due to RecallState(dueDay = 11)), previousSkills = before)
        assertEquals(setOf(due), next.map { it.skillId }.toSet().intersect(before))
    }

    @Test
    fun puzzleOnlyUsesExposedSkillsAndPrefersOverdueRecall() {
        assertTrue(dailyPracticeChallenges(10L, countries, emptySet(), emptyMap()).isEmpty())
        val due = "country.JP.capital"
        val exposed = setOf("country.LB.capital", due)
        val puzzle = dailyPracticeChallenges(10L, countries, exposed,
            mapOf(due to RecallState(dueDay = 9L)))
        assertEquals(listOf(due, "country.LB.capital"), puzzle.map { it.skillId })
    }

    @Test
    fun featuredPuzzleHasOneStudiedCountryAndFiveTries() {
        val studied = setOf("country.LB.location", "country.JP.location")
        assertTrue(dailyContent(DailyKind.PUZZLE, 10L, 1, countries, emptySet(), emptyMap()).questions.isEmpty())
        val first = dailyContent(DailyKind.PUZZLE, 10L, 10, countries, studied, emptyMap())
        assertEquals(first, dailyContent(DailyKind.PUZZLE, 10L, 1, countries, studied, emptyMap()))
        assertTrue(first.questions.single().skillId in studied)
        assertEquals(PracticeMode.FIND_COUNTRY, first.questions.single().mode)
        assertEquals(5, first.questions.single().guessLimit)
    }

    @Test
    fun countryPuzzleCountsDistinctChoicesAndEndsOnFifthMiss() {
        val used = listOf("LB", "JP", "FR", "IT")
        assertEquals(MapPuzzlePick.IGNORED, classifyMapPuzzlePick(used, "LB", false, 5))
        assertEquals(MapPuzzlePick.SOLVED, classifyMapPuzzlePick(used, "DE", true, 5))
        assertEquals(MapPuzzlePick.FAILED, classifyMapPuzzlePick(used, "DE", false, 5))
        assertEquals(MapPuzzlePick.TRY_AGAIN, classifyMapPuzzlePick(used.take(3), "DE", false, 5))
    }

    @Test
    fun streakCountsDistinctActivityDaysAndKeepsYesterdayAlive() {
        val days = listOf(2L, 3L, 4L, 9L, 9L, 10L, 13L)
        assertEquals(Streak(2, 3), activityStreak(days, 11L))
        assertEquals(Streak(0, 3), activityStreak(days, 12L))
        assertEquals(Streak(1, 3), activityStreak(days, 13L))
        assertEquals(Streak(0, 0), activityStreak(emptyList(), 20L))
    }

    @Test
    fun optionalChallengesUseThreeLearnedSkillsEvenForOneCountry() {
        val studied = countryLessonSkills.map { "country.LB.$it" }.toSet()
        val due = studied.associateWith { RecallState(dueDay = 8L) }
        val questions = dailyPracticeChallenges(10L, countries, studied, due)
        assertEquals(3, questions.size)
        assertEquals(studied, questions.map { it.skillId }.toSet())
        assertTrue(questions.all { it.subjectId == "LB" })
    }
}
