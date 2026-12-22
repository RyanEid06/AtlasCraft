package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class StudyBeforePracticeTest {
    private val countries = listOf(
        Country("FR", "France", "Paris", "Europe", "Western Europe", "", emptyList()),
        Country("DE", "Germany", "Berlin", "Europe", "Western Europe", "", emptyList()),
        Country("JP", "Japan", "Tokyo", "Asia", "Eastern Asia", "", emptyList()),
    )

    @Test fun freshProfileCannotDrawAnUnstudiedDailyPuzzle() {
        assertTrue(dailyContent(DailyKind.PUZZLE, 500, 1, countries, emptySet(), emptyMap()).questions.isEmpty())
        val taught = setOf("country.FR.location")
        val q = dailyContent(DailyKind.PUZZLE, 500, 1, countries, taught, emptyMap()).questions.single()
        assertEquals("FR", q.answer)
        assertEquals(5, q.guessLimit)
    }

    @Test fun learnedCorrectAnswerMayHaveNewMultipleChoiceDistractors() {
        val q = practiceQuestions(countries, PracticeConfig(PracticeMode.CAPITAL_MATCH), Random(7),
            eligibleSkills = setOf("country.FR.capital")).single()
        assertEquals("FR", q.answer)
        assertTrue(q.choices.any { it.label == "Tokyo" })
    }

    @Test fun countriesInAComparisonAreNotJustWrongAnswerChoices() {
        val ref = PracticeReference(countries.associate { c ->
            c.code to CountryStatistics((c.name.length * 1000).toLong(), 10.0, emptyList())
        })
        val q = practiceQuestions(countries, PracticeConfig(PracticeMode.POPULATION), Random(23), ref,
            eligibleSkills = setOf("country.FR.populationComparison"))
        assertTrue("Comparison must not rely on a second unstudied population", q.isEmpty())
    }

    @Test fun comparisonDoesNotRepeatTheSameCountryPairInReverseOrder() {
        val ref = PracticeReference(mapOf(
            "FR" to CountryStatistics(66_000_000L, 550_000.0, emptyList()),
            "DE" to CountryStatistics(83_000_000L, 350_000.0, emptyList()),
        ))
        val studied = StudiedFacts(setOf("country.FR.population", "country.DE.population"))
        val q = practiceQuestions(countries, PracticeConfig(PracticeMode.POPULATION), Random(0), ref,
            studied = studied).single()
        assertEquals(setOf("FR", "DE"), q.choices.map { it.value }.toSet())
        assertEquals("DE", q.answer)
    }

    @Test fun aGuidedLessonStillTeachesBeforeTesting() {
        val lesson = dailyContent(DailyKind.LESSON, 501, 1, countries, emptySet(), emptyMap())
        assertEquals(1, lesson.introductions.size)
        assertTrue(lesson.questions.isNotEmpty())
        assertTrue(lesson.questions.all { it.skillId in lesson.newSkills })
    }

    @Test fun ordinaryPracticeHasAnAllTimeStudyGateRegardlessOfScope() {
        val config = PracticeConfig(PracticeMode.TYPE_ALL)
        assertTrue(practiceQuestions(countries, config, Random(0), studied = StudiedFacts(emptySet())).isEmpty())
        val ready = practiceQuestions(countries, config, Random(0), studied = StudiedFacts(setOf("country.FR.name")))
        assertEquals(listOf("FR"), ready.map { it.subjectId })
    }

    @Test fun mountainChoicesCanBeNovelButOnlyAStudiedPeakCanBeCorrect() {
        val peaks = listOf("everest", "k2", "agou", "lhotse").mapIndexed { i, id ->
            GeographyFeature(id, id, "Mountain peaks", "Asia", 8500-i*100, null,
                listOf(GeographyShape(MapPoint(i.toFloat(), 0f), MapFrame(0f, 0f, 1f, 1f), "")))
        }
        val q = physicalQuestions(peaks, PracticeConfig(PracticeMode.IDENTIFY_FEATURE), Random(3),
            studied = StudiedFacts(setOf("feature.everest.identity"))).single()
        assertEquals("everest", q.answer)
        assertTrue(q.choices.any { it.value == "agou" })
        assertTrue(physicalQuestions(peaks, PracticeConfig(PracticeMode.COMPARE_ELEVATION), Random(3),
            studied = StudiedFacts(setOf("feature.everest.elevation"))).isEmpty())
        val comparison = physicalQuestions(peaks, PracticeConfig(PracticeMode.COMPARE_ELEVATION), Random(3),
            studied = StudiedFacts(setOf("feature.everest.elevation", "feature.k2.elevation")))
        assertTrue(comparison.isNotEmpty())
        assertTrue(comparison.all { it.choices.all { choice -> choice.value in setOf("everest", "k2") } })
    }

    @Test fun aFlagOnMapQuestionNeedsTheFlagAndLocation() {
        val config = PracticeConfig(PracticeMode.FLAG_ON_MAP)
        val onlyFlag = StudiedFacts(setOf("country.FR.flag"))
        assertTrue(practiceQuestions(countries, config, Random(5), studied = onlyFlag).isEmpty())
        val both = StudiedFacts(setOf("country.FR.flag", "country.FR.location"))
        assertEquals("FR", practiceQuestions(countries, config, Random(5), studied = both).single().answer)
    }

    @Test fun sharedCapitalsRetainTheOneStudiedCountry() {
        val two = listOf(countries[0], countries[1].copy(capital = "Paris"))
        val learned = StudiedFacts(setOf("country.DE.capital"))
        val q = practiceQuestions(two, PracticeConfig(PracticeMode.TYPE_ALL_CAPITALS), Random(3), studied = learned).single()
        assertEquals("DE", q.target?.code)
        assertEquals("Paris", q.answer)
    }
}
