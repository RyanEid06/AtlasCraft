package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.Country
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyPlaceLabelTest {
    private val countries = listOf(Country("LB", "Lebanon", "Beirut", "Asia", "Western Asia", "", emptyList()))

    @Test fun showsOneFlagOnlyForAnExactCountry() {
        assertEquals("🏛 Landmarks: 🇱🇧\u00a0Lebanon", studyPlaceLabel("Landmarks", "Lebanon", countries))
        assertEquals("⛰ Mountain peaks: Europe", studyPlaceLabel("Mountain peaks", "Europe", countries))
        assertEquals("💧 Rivers: Lebanon and Syria", studyPlaceLabel("Rivers", "Lebanon and Syria", countries))
        assertEquals("🌊 Oceans", studyPlaceLabel("Oceans", null, countries))
    }
}
