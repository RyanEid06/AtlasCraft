package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeDiscoveryTest {
    @Test fun exactAliasOutranksSubstringAndEveryOrdinaryModeIsAvailable() {
        assertEquals(42, searchPracticeModes("") { "" }.size)
        assertEquals(PracticeMode.ESTIMATE_RIVER_LENGTH, searchPracticeModes("river length") { "" }.first())
        assertEquals(PracticeMode.FIND_RANGE, searchPracticeModes("mountain ranges") { "" }.first())
        assertEquals(PracticeMode.FIND_CAPITAL, searchPracticeModes("find capitals") { "" }.first())
        assertTrue(searchPracticeModes("flag") { "" }.contains(PracticeMode.FLAG_ON_MAP))
    }

    @Test fun missingFactsAreCanonicalAndExcludeMcqDecoys() {
        val question = PracticeQuestion(
            PracticeMode.FLAG_TO_COUNTRY, null, "Name the country", listOf(PracticeChoice("FR", "France")),
            "LB", "Lebanon", skillId = "country.LB.flag",
        )
        assertEquals(setOf("country.LB.flag"), StudiedFacts(emptyList()).missingFacts(question))
        assertTrue(StudiedFacts(listOf("country.LB.flag")).allows(question))
    }

    @Test fun rankingRequiresEveryOperandEvenWhenTheTargetIsStudied() {
        val question = PracticeQuestion(
            PracticeMode.RANK_RIVER_LENGTH, null, "Order the rivers",
            listOf("nile", "amazon", "yangtze").map { PracticeChoice(it, it) },
            "", "", skillId = "feature.nile.lengthRanking",
        )
        val factSet = StudiedFacts(listOf("feature.nile.length", "feature.amazon.length"))
        assertEquals(setOf("feature.yangtze.length"), factSet.missingFacts(question))
        assertFalse(factSet.allows(question))
    }
}
