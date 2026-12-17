package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridPracticeSubjectTest {
    @Test
    fun everyOrdinaryModeHasExactlyOneDiscoverableSubject() {
        val groups = ordinaryModes.groupBy(::hybridPracticeSubject)
        assertEquals(PracticeMode.entries.size - 5, groups.values.sumOf { it.size })
        assertEquals(ordinaryModes.toSet(), groups.values.flatten().toSet())
        assertEquals(HybridPracticeSubject.entries.toSet(), groups.keys)
        assertFalse(groups.values.flatten().contains(PracticeMode.DAILY_PUZZLE))
    }

    @Test
    fun genreLabelsKeepPhysicalAndWorldFactsDistinct() {
        assertTrue(physicalModes.all { hybridPracticeSubject(it) == HybridPracticeSubject.PHYSICAL })
        assertEquals(HybridPracticeSubject.WORLD_FACTS, hybridPracticeSubject(PracticeMode.HIGHER_LOWER))
        assertEquals(HybridPracticeSubject.WORLD_FACTS, hybridPracticeSubject(PracticeMode.RANK_DENSITY))
        assertEquals(HybridPracticeSubject.FLAGS, hybridPracticeSubject(PracticeMode.FLAG_ON_MAP))
        assertEquals(HybridPracticeSubject.CAPITALS, hybridPracticeSubject(PracticeMode.TYPE_ALL_CAPITALS))
        assertEquals(HybridPracticeSubject.CHALLENGES, hybridPracticeSubject(PracticeMode.TIMED))
        assertEquals(HybridPracticeSubject.COUNTRIES, hybridPracticeSubject(PracticeMode.IDENTIFY_REGION))
    }
}
