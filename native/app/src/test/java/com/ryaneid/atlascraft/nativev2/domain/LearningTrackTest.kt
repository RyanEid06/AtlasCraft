package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningTrackTest {
    @Test
    fun clearedUnitIsBasedOnDistinctCorrectSkillsInThatRegion() {
        val region = linkedSetOf("LB", "JO")
        val levels = learningTrack(region, setOf(
            "country.LB.location", "country.JO.location", "country.LB.flag", "country.JP.flag",
        ))
        assertTrue(levels[0].complete)
        assertFalse(levels[1].complete)
        assertEquals(1, levels[1].cleared)
        assertEquals(setOf("JO"), levels[1].toPractice)
        assertEquals(LearningLevel.FLAGS, levels.first { !it.complete }.level)
        assertEquals(0, levels[2].cleared)
    }

    @Test
    fun mixedRequiresAllThreeIndependentSkillsForTheSameCountry() {
        val evidence = setOf("country.LB.location", "country.LB.flag", "country.LB.capital",
            "country.JO.flag", "country.JO.capital", "country.JP.location")
        val mixed = learningTrack(linkedSetOf("LB", "JO"), evidence).last()
        assertEquals(LearningLevel.MIXED, mixed.level)
        assertEquals(1, mixed.cleared)
        assertEquals(setOf("JO"), mixed.toPractice)
        assertFalse(mixed.complete)
        assertTrue(learningTrack(setOf("LB", "JO"), evidence + "country.JO.location").last().complete)
    }
}
