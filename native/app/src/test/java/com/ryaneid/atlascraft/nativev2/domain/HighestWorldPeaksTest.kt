package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HighestWorldPeaksTest {
    @Test fun usesTheSevenHighestRecognizedIndependentSummitsNotOtherMarkers() {
        val main = "The 14 eight-thousanders"
        fun peak(name: String, metres: Int, collection: String?) =
            GeographyFeature(name, name, "Mountain peaks", null, metres, null, emptyList(), collection = collection)
        val expected = listOf("Mount Everest", "K2", "Kangchenjunga", "Lhotse", "Makalu", "Cho Oyu", "Dhaulagiri I")
        val elevations = listOf(8849, 8611, 8586, 8516, 8485, 8188, 8167)
        val input = expected.zip(elevations) { name, metres -> peak(name, metres, main) } +
            listOf(peak("Manaslu", 8163, main), peak("Unverified point", 9000, null))
        assertEquals(expected, highestWorldPeaks(input.reversed()).map(GeographyFeature::name))
    }

    @Test fun merelyKnowingANameDoesNotCompleteThePeakStudyStep() {
        val id = "mountain-peaks-1159105715"
        val identity = "feature.$id.identity"
        val location = "feature.$id.location"
        val height = "feature.$id.elevation"
        assertFalse(hasStudiedPeak(id, StudiedFacts(listOf(identity, height))))
        assertFalse(hasStudiedPeak(id, StudiedFacts(listOf(identity, location))))
        assertTrue(hasStudiedPeak(id, StudiedFacts(listOf(identity, location, height))))
    }
}