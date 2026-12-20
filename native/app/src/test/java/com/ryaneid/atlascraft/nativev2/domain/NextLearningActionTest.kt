package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NextLearningActionTest {
    @Test fun pendingWorkHasAStablePriorityAboveTheOptionalPuzzle() {
        val all = LearningActionInputs(true, 2, true, true, true)
        assertEquals(NextLearningAction.RESUME, nextLearningAction(all))
        val noRound = all.copy(activeRound = false)
        assertEquals(NextLearningAction.REVIEW, nextLearningAction(noRound))
        val noReview = noRound.copy(dueSkills = 0)
        assertEquals(NextLearningAction.CONTINUE_LESSON, nextLearningAction(noReview))
        val noLesson = noReview.copy(lessonInProgress = false)
        assertEquals(NextLearningAction.START_PATH, nextLearningAction(noLesson.copy(hasStudied = false)))
        assertEquals(NextLearningAction.DAILY_PUZZLE, nextLearningAction(noLesson))
        assertEquals(NextLearningAction.PRACTICE, nextLearningAction(noLesson.copy(puzzleReady = false)))
    }

    @Test fun reviewSummaryExcludesUnstudiedAndUnscheduledEvidence() {
        val skills = mapOf(
            "country.BR.location" to RecallState(dueDay = 20),
            "country.CA.location" to RecallState(dueDay = 25),
            "country.LB.location" to RecallState(dueDay = 28),
            "country.FR.location" to RecallState(dueDay = 21),
            "country.AR.location" to RecallState(),
        )
        val learned = StudiedFacts(setOf("country.BR.location", "country.CA.location", "country.LB.location", "country.AR.location"))
        assertEquals(ReviewScheduleSummary(1, 25), reviewScheduleSummary(skills, learned, 22))
        assertEquals(ReviewScheduleSummary(0, null), reviewScheduleSummary(skills, StudiedFacts(emptySet()), 22))
    }

    @Test fun evidenceSeparatesExposureFromOnTimeRecallAfterADelay() {
        val state = RecallState()
        assertEquals("Studied", state.reviewEvidenceLabel(10, studied = true))
        assertEquals("Studied", state.answer(RecallOutcome.CORRECT, 10, 900, assisted = true).reviewEvidenceLabel(10, true))
        val initial = state.answer(RecallOutcome.CORRECT, 10, 900)
        assertEquals("Recalled", initial.answer(RecallOutcome.CORRECT, 10, 700).reviewEvidenceLabel(10, true))
        assertEquals("Due for review", initial.reviewEvidenceLabel(11, true))
        assertEquals("Remembered after a delay", initial.answer(RecallOutcome.CORRECT, 11, 700).reviewEvidenceLabel(11, true))
    }
}
