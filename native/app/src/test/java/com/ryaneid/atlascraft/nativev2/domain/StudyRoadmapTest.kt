package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.*
import org.junit.Test

class StudyRoadmapTest {
    private fun country(code: String, continent: String, region: String) =
        Country(code, code, "$code capital", continent, region, "", emptyList())

    @Test fun countryChaptersHaveSmallRegionalClustersAndStableIdentity() {
        val roster = listOf("NO", "SE", "FI", "DK", "IS", "EE", "LV", "LT").map { country(it, "Europe", "Northern Europe") } +
            listOf(country("IT", "Europe", "Southern Europe"), country("AU", "Oceania", "Australasia"),
                country("AQ", "Antarctica", "Antarctica"))
        val chapters = countryRoadmap("countries", roster)
        assertEquals(listOf("Europe", "Oceania"), chapters.map { it.title })
        assertEquals(chapters, countryRoadmap("countries", roster.reversed()))
        val levels = chapters.flatMap { it.levels }
        assertEquals(10, levels.flatMap { it.targetIds }.toSet().size)
        assertTrue(levels.all { it.targetIds.size in 1..5 })
        assertTrue(levels.all { level -> roster.filter { it.code in level.targetIds }.map(Country::subregion).distinct().size == 1 })
        assertEquals(levels.first().targetIds, levels.first().practiceConfig().countryCodes)
    }

    @Test fun nextLevelRequiresACompletedRoundAndCompletedLevelsRemainReviewable() {
        val levels = countryRoadmap("countries", listOf(country("FR", "Europe", "Western Europe"),
            country("IT", "Europe", "Southern Europe"))).single().levels
        val empty = StudiedFacts(emptyList())
        val studied = StudiedFacts(levels.first().facts)
        assertEquals(listOf(RoadmapState.READY, RoadmapState.LOCKED), roadmapStates(levels, empty, emptySet()))
        assertEquals(listOf(RoadmapState.PRACTICE, RoadmapState.LOCKED), roadmapStates(levels, studied, emptySet()))
        assertEquals(listOf(RoadmapState.COMPLETE, RoadmapState.READY), roadmapStates(levels, studied, setOf(levels.first().id)))
    }

    @Test fun roomLevelsUseOnlyTheirOwnFactsAndMeaningfulPracticeModes() {
        val roster = listOf(country("LB", "Asia", "West Asia"))
        assertEquals(PracticeMode.FLAG_TO_COUNTRY, countryRoadmap("flags", roster).single().levels.single().mode)
        assertEquals(listOf("country.LB.capital"), countryRoadmap("capitals", roster).single().levels.single().facts)
        assertEquals(listOf("country.LB.population"), countryRoadmap("world-facts", roster, setOf("LB")).single().levels.single().facts)
        assertTrue(countryRoadmap("world-facts", roster).isEmpty())
        val features = listOf(
            GeographyFeature("nile", "Nile", "Rivers", "Egypt", null, null, emptyList(), "Africa"),
            GeographyFeature("everest", "Everest", "Mountain peaks", "Himalayas", 8849, null, emptyList(), "Asia"),
            GeographyFeature("archive", "Archive", "Rivers", "Egypt", null, null, emptyList(), "Africa", catalogOnly = true),
        )
        assertTrue(featureRoadmap("rivers", features).isEmpty())
    }
}
