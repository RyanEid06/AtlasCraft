package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedPracticeTest {
    private val first = country("AA", "A", "Alpha")
    private val second = country("BB", "B", "Beta")
    private val third = country("CC", "C", "Gamma")
    private val fourth = country("DD", "D", "Delta")
    private val countries = listOf(first, second, third, fourth)
    private val reference = PracticeReference(
        statistics = mapOf(
            "AA" to CountryStatistics(1_000, 30.0, listOf("BB", "CC")),
            "BB" to CountryStatistics(2_000, 20.0, listOf("AA")),
            "CC" to CountryStatistics(3_000, 10.0, listOf("AA")),
            "DD" to CountryStatistics(null, null, emptyList()),
        ),
        outlines = setOf("AA", "BB"),
    )

    @Test
    fun typedCapitalsAcceptVerifiedAlternatesWithoutChangingTheCanonicalAnswer() {
        val southAfrica = country("ZA", "South Africa", "Pretoria").copy(
            alternateCapitals = listOf("Cape Town", "Bloemfontein"),
        )
        val config = PracticeConfig(PracticeMode.TYPE_ALL_CAPITALS)
        val question = practiceQuestions(listOf(southAfrica, first), config, Random(17))
            .single { it.subjectId == "ZA" }
        assertEquals("Pretoria", question.answer)
        assertEquals("country.ZA.capital", question.skillId)
        for (answer in listOf("Pretoria", " cape-town ", "BLOEMFONTEIN")) {
            assertTrue(answer, question.accepts(answer))
        }
        assertFalse(question.accepts("Johannesburg"))
        assertFalse(question.accepts("Cape"))
        val ordinary = practiceQuestions(listOf(first), config, Random(17)).single()
        assertTrue(ordinary.accepts("Alpha"))
        assertFalse(ordinary.accepts("Cape Town"))
    }


    @Test
    fun starterCollectionsUseCuratedIdsAndNeverBroadenAnEmptyCollection() {
        val shape = GeographyShape(MapPoint(10f, 12f), MapFrame(0f, 0f, 20f, 20f), "")
        val features = listOf(
            GeographyFeature("r-1", "Known river", "Rivers", null, null, null, listOf(shape), lengthKm = 50),
            GeographyFeature("r-2", "Unmeasured river", "Rivers", null, null, null, listOf(shape)),
            GeographyFeature("p-1", "Peak", "Mountain peaks", null, 8100, null, listOf(shape), collection = "The 14 eight-thousanders"),
        )
        assertEquals(setOf("c:Europe"), StarterPractice.EUROPE_FLAGS.config(emptyList())?.scopes)
        assertEquals(setOf("r:Asia|Western Asia"), StarterPractice.WESTERN_ASIA.config(emptyList())?.scopes)
        assertEquals(setOf("r-1"), StarterPractice.MAJOR_RIVERS.config(features)?.countryCodes)
        assertEquals(setOf("p-1"), StarterPractice.HIGHEST_PEAKS.config(features)?.countryCodes)
        assertEquals(null, StarterPractice.MAJOR_RIVERS.config(emptyList()))
        assertEquals(PracticeFocus.INCORRECT, StarterPractice.MISSED.config(emptyList())?.focus)
        assertEquals(PracticeFocus.DUE, StarterPractice.DUE.config(emptyList())?.focus)
    }


    @Test
    fun capitalMatchingGradesEachSubmittedPairWithoutCreditingUnansweredPairs() {
        val matching = question(PracticeMode.MATCH_CAPITALS)
        val correct = matching.answer.split('|')
        val selected = listOf(correct[0], correct[0], correct[2]).joinToString("|")
        val pairs = matching.capitalPairResults(selected)
        assertEquals(correct, pairs.map { it.countryCode })
        assertEquals(listOf(true, false, true), pairs.map { it.correct })
        assertEquals("country.${correct[1]}.capitalRecognition", pairs[1].skillId)
        assertTrue(matching.capitalPairResults(null).isEmpty())
        assertTrue(matching.capitalPairResults(correct[0]).isEmpty())
        assertTrue(matching.capitalPairResults("not-a-country|${correct[1]}|${correct[2]}").isEmpty())
        assertTrue(question(PracticeMode.RANK_POPULATION).capitalPairResults(selected).isEmpty())
        val review = skillReviewQuestions(countries, listOf(pairs[0].skillId), 1, Random(11)).single()
        assertEquals(PracticeMode.CAPITAL_TO_COUNTRY, review.mode)
        assertEquals(pairs[0].skillId, review.skillId)
    }


    @Test
    fun guessesAndRankingsExcludeMissingStatistics() {
        val estimate = question(PracticeMode.ESTIMATE_POPULATION)
        assertTrue(estimate.accepts("1,100"))
        assertTrue(estimate.accepts("900"))
        assertFalse(estimate.accepts("899"))
        assertFalse(estimate.accepts("one thousand"))
        val rank = question(PracticeMode.RANK_POPULATION)
        assertEquals(setOf("AA", "BB", "CC"), rank.choices.map { it.value }.toSet())
        assertTrue(rank.accepts("CC|BB|AA"))
        assertFalse(rank.accepts("AA|BB|CC"))
        assertTrue(question(PracticeMode.HIGHER_LOWER).accepts("Lower"))
        assertTrue(question(PracticeMode.AREA).accepts("AA"))
    }

    @Test
    fun neighborsNeverPlaceAnotherTrueNeighborAmongDistractors() {
        val border = question(PracticeMode.NEIGHBOR)
        assertEquals(1, border.choices.count { it.value in setOf("BB", "CC") })
        assertTrue(border.accepts(border.answer))
        assertEquals("AA", border.highlightedCode)
        val outlines = practiceQuestions(countries, PracticeConfig(PracticeMode.SILHOUETTE), Random(23), reference)
        assertEquals(setOf("AA", "BB"), outlines.map { it.subjectId }.toSet())
    }

    @Test
    fun mixedModesReuseSeededQuestionsAndTypeAllUsesDistinctCapitalNames() {
        for (mode in listOf(PracticeMode.MIXED_EXAM, PracticeMode.TIMED, PracticeMode.SURVIVAL)) {
            val round = practiceQuestions(countries, PracticeConfig(mode), Random(5), reference)
            assertEquals(4, round.map { it.subjectId }.distinct().size)
            assertTrue(round.map { it.mode.answerKind }.containsAll(listOf(PracticeAnswerKind.MAP, PracticeAnswerKind.CHOICE)))
            assertEquals(round, practiceQuestions(countries, PracticeConfig(mode), Random(5), reference))
        }
        val bank = countries + country("EE", "E", "alpha")
        val typing = practiceQuestions(bank, PracticeConfig(PracticeMode.TYPE_ALL_CAPITALS, questionCount = 1), Random(5))
        assertEquals(4, typing.size)
        assertTrue(typing.single { it.answerLabel.equals("Alpha", true) }.accepts("  ALPHA  "))
    }

    @Test
    fun physicalMarkersUseDistinctLabeledPositionsAndCanBeReviewed() {
        val features = List(4) { index ->
            val point = MapPoint((index * 30).toFloat(), (index * 32).toFloat())
            val shape = GeographyShape(point, MapFrame(point.x - 5, point.y - 5, 10f, 10f), "M0,0L5,5")
            GeographyFeature("peak-$index", "Peak $index", "Mountain peaks", null, 100 + index, null, listOf(shape, shape))
        }
        val config = PracticeConfig(PracticeMode.FIND_PEAK, questionCount = 2)
        val rounds = physicalQuestions(features, config, Random(20))
        assertEquals(2, rounds.size)
        rounds.forEach { question ->
            assertEquals(listOf("A", "B", "C", "D"), question.locations.map { it.label })
            assertTrue(question.locations.all { it.shape.path.isBlank() })
            assertTrue(question.accepts(question.subjectId))
            val frame = requireNotNull(markerFrame(question.locations))
            assertTrue(question.locations.all { frame.encloses(it.shape.anchor) })
            val review = skillReviewQuestions(countries, listOf(question.skillId), 1, Random(31),
                PracticeReference(features = features)).single()
            assertEquals(question.subjectId, review.subjectId)
            assertEquals(PracticeMode.FIND_PEAK, review.mode)
        }
    }

    @Test
    fun eligibilityMatchesExactSkillsAndCompositeQuestionsKeepSeparateEvidence() {
        val due = setOf("country.AA.flag")
        assertTrue(practiceQuestions(countries, PracticeConfig(PracticeMode.CAPITAL_MATCH), eligibleSkills = due).isEmpty())
        assertEquals(due.single(), practiceQuestions(countries, PracticeConfig(PracticeMode.MIXED_EXAM),
            eligibleSkills = due).single().skillId)
        assertEquals("country.AA.capitalMatching", question(PracticeMode.MATCH_CAPITALS).skillId)
        assertEquals("country.AA.populationComparison", question(PracticeMode.HIGHER_LOWER).skillId)
        assertEquals("country.AA.populationRanking", question(PracticeMode.RANK_POPULATION).skillId)
        assertEquals("country.AA.population", question(PracticeMode.ESTIMATE_POPULATION).skillId)
        assertEquals("country.AA.flagOnMap", practiceQuestion(countries, PracticeConfig(PracticeMode.FLAG_ON_MAP), first).skillId)
    }

    private fun question(mode: PracticeMode) = requireNotNull(advancedQuestion(mode, first, countries, countries, reference, Random(9)))

    private fun country(code: String, name: String, capital: String) =
        Country(code, name, capital, "Asia", "West Asia", "", emptyList())
}
