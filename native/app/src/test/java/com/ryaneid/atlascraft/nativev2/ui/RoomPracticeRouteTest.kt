package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.StudyRegion
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomPracticeRouteTest {
    @Test fun unscopedRoomUsesExistingWorldDefaults() {
        val mode = PracticeMode.FLAG_TO_COUNTRY
        assertEquals(PracticeConfig(mode), scopedPracticeConfig(mode, ""))
        assertEquals(PracticeConfig(mode), scopedPracticeConfig(mode, "   "))
    }

    @Test fun scopedRoomKeepsItsExactContinentOrSubregion() {
        val mode = PracticeMode.IDENTIFY_FEATURE
        val continent = StudyRegion.continent("Africa").key
        val subregion = StudyRegion.subregion("Africa", "North Africa").key
        assertEquals(PracticeConfig(mode, scopes = setOf(continent)), scopedPracticeConfig(mode, continent))
        assertEquals(PracticeConfig(mode, scopes = setOf(subregion)), scopedPracticeConfig(mode, subregion))
    }
}
