package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.*
import org.junit.Test

class LearningInsightsTest {
    private fun evidence(day: Long, outcome: RecallOutcome, mode: String = "TYPE_ALL_CAPITALS",
        skill: String = "country.ZA.capital", answer: String = "Lisbon", offset: Long = 0) =
        StudyEvidence(skill, day, day * 86_400_000 + offset, outcome, "Pretoria", answer, mode, null)

    @Test fun retentionCountsTheFirstRecallNotCorrectedRetryOrRecognition() {
        val sample = listOf(
            evidence(1, RecallOutcome.CORRECT),
            evidence(8, RecallOutcome.INCORRECT, mode = "CAPITAL_MATCH"),
            evidence(8, RecallOutcome.INCORRECT, offset = 1),
            evidence(8, RecallOutcome.CORRECT, offset = 2),
            evidence(9, RecallOutcome.CORRECT),
        )
        assertEquals(DelayedRecall(7, 0, 1, 8, 8), delayedRecall(sample, 7, 0))
        assertEquals(0, delayedRecall(sample, 30, 0).total)
    }

    @Test fun recoveryNeedsIndependentRecallOnTwoLaterLocalDays() {
        val fail = evidence(2, RecallOutcome.INCORRECT)
        val guess = evidence(3, RecallOutcome.CORRECT, mode = "CAPITAL_MATCH")
        val recall = evidence(4, RecallOutcome.CORRECT)
        assertFalse(mistakes(listOf(fail, guess, recall, recall.copy(answeredAt = recall.answeredAt + 1))).single().recovered)
        assertTrue(mistakes(listOf(fail, recall, evidence(5, RecallOutcome.CORRECT))).single().recovered)
    }

    @Test fun recognitionAloneIsNotIndependentMastery() {
        val state = RecallState(correct = 8, streak = 8, intervalStep = 4, dueDay = 91)
        assertEquals(MasteryLevel.LEARNING, masteryLevel(state, false, false, 90))
        assertEquals(MasteryLevel.MASTERED, masteryLevel(state, false, true, 90))
        assertEquals(MasteryLevel.LEARNING, masteryLevel(state, false, true, 91))
    }

    @Test fun aliasNormalizationPreventsFalseOrDuplicateConfusions() {
        val za = Country("ZA", "South Africa", "Pretoria", "Africa", "", "", emptyList(), listOf("Cape Town"))
        val pt = Country("PT", "Portugal", "Lisbon", "Europe", "", "", emptyList())
        val rows = listOf(evidence(1, RecallOutcome.INCORRECT, answer = "Cape Town"),
            evidence(2, RecallOutcome.INCORRECT, answer = " Lísbón "),
            evidence(3, RecallOutcome.INCORRECT, answer = "Lisbon"))
        assertEquals(listOf(Confusion("PT", "ZA", "capital", 2)), confusions(listOf(za,pt),rows))
    }

    @Test fun sparseAndLongGapsHaveNoMadeUpRetention() {
        val evidence = listOf(evidence(1, RecallOutcome.CORRECT), evidence(365, RecallOutcome.INCORRECT))
        for (horizon in listOf(7, 30, 90)) assertEquals(0, delayedRecall(evidence, horizon, 0).total)
    }
}
