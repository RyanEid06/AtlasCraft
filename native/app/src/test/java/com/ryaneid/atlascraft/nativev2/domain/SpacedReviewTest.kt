package com.ryaneid.atlascraft.nativev2.domain

import java.util.TimeZone
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedReviewTest {
    @Test
    fun progressesAtAllSevenDueIntervalsAndNeverOnEarlyOrSameDayRecall() {
        val schedule = listOf(1L, 3L, 7L, 14L, 30L, 60L, 90L)
        var day = 10L
        var recall = RecallState()
        schedule.forEachIndexed { step, interval ->
            recall = recall.answer(RecallOutcome.CORRECT, day, 200L)
            assertEquals(interval, recall.intervalDays)
            assertEquals(day + interval, recall.dueDay)
            assertEquals(step, recall.intervalStep)
            assertEquals(step, recall.answer(RecallOutcome.CORRECT, day, 10L).intervalStep)
            assertEquals(step, recall.answer(RecallOutcome.CORRECT, day + interval - 1, 10L).intervalStep)
            day += interval
        }
        assertEquals(7, recall.correct)
        assertEquals(1_400L, recall.responseTotalMs)
        assertEquals(LearningStatus.MASTERED, recall.status(day - 1, introduced = true))
        assertEquals(LearningStatus.NEEDS_REVIEW, recall.status(day, introduced = true))
    }

    @Test
    fun missesShortenTheIntervalAndHintedOrOmittedAnswersDoNotProgress() {
        val initial = RecallState()
        assertEquals(LearningStatus.UNSEEN, initial.status(5L, introduced = false))
        assertEquals(LearningStatus.INTRODUCED, initial.status(5L, introduced = true))
        assertEquals(initial, initial.answer(RecallOutcome.CORRECT, 5L, 50L, assisted = true))
        assertEquals(initial, initial.answer(RecallOutcome.OMITTED, 5L, 50L))
        val learning = initial.answer(RecallOutcome.CORRECT, 5L, 100L)
        assertEquals(LearningStatus.LEARNING, learning.status(5L, introduced = true))
        val familiar = learning.answer(RecallOutcome.CORRECT, 6L, 100L).answer(RecallOutcome.CORRECT, 9L, 100L)
        assertEquals(LearningStatus.FAMILIAR, familiar.status(9L, introduced = true))
        val miss = familiar.answer(RecallOutcome.INCORRECT, 16L, 100L)
        assertEquals(1L, miss.intervalDays)
        assertEquals(17L, miss.dueDay)
        assertEquals(0, miss.streak)
        assertEquals(1, miss.incorrect)
        assertEquals(0, miss.answer(RecallOutcome.CORRECT, 15L, 100L).intervalStep)
    }

    @Test
    fun ranksOverdueSkillsFirstAndUsesCorrectSkillIdsForMixedQuestions() {
        val location = "country.LB.location"
        val flag = "country.LB.flag"
        val capital = "country.LB.capital"
        val progress = mapOf(
            flag to RecallState(correct = 3, dueDay = 3L),
            location to RecallState(incorrect = 2, dueDay = 5L),
        )
        val all = exposedSkills(listOf(capital), progress.keys)
        assertEquals(listOf(flag, location, capital), prioritizeReview(all, progress, 5L))
        val country = Country("LB", "Lebanon", "Beirut", "Asia", "West Asia", "", emptyList())
        val questions = skillReviewQuestions(listOf(country), listOf(flag, location, capital), 3, Random(2))
        assertEquals(listOf(flag, location, capital), questions.map { it.skillId })
        assertEquals(listOf(PracticeMode.FLAG_TO_COUNTRY, PracticeMode.FIND_COUNTRY, PracticeMode.CAPITAL_MATCH),
            questions.map { it.mode })
        assertTrue(skillReviewQuestions(listOf(country), listOf("country.XX.flag"), 3, Random(2)).isEmpty())
    }

    @Test
    fun usesTheLocalCalendarDayAcrossMidnightAndTimezoneChanges() {
        assertEquals(-1L, localReviewDay(0L, TimeZone.getTimeZone("GMT-02:00")))
        assertEquals(0L, localReviewDay(0L, TimeZone.getTimeZone("GMT+02:00")))
        assertEquals(1L, localReviewDay(22L * 60 * 60 * 1_000, TimeZone.getTimeZone("GMT+02:00")))
    }
}
