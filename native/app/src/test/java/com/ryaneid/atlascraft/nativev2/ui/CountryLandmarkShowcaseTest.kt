package com.ryaneid.atlascraft.nativev2.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CountryLandmarkShowcaseTest {
    private fun row(id: String, name: String, aliases: Set<String> = emptySet()) =
        CountryLandmark(id, aliases, name, "Fact", "Source", "https://example.org",
            LandmarkPresentation.MAP, 34.0, 36.0, null)

    @Test fun aliasesAndAccentedTitlesDoNotCreateDuplicateSuggestions() {
        val authored = row("place-baalbek", "Baalbek", setOf("heritage-294"))
        val rows = listOf(authored, row("heritage-294", "Different listing title"),
            row("heritage-295", "Byblós"), row("another-byblos", "BYBLOS"))
        assertEquals(listOf("place-baalbek", "heritage-295"), distinctLandmarks(rows).map { it.id })
    }

    @Test fun shortlistCapsAtSevenAndNeverPadsSparseRows() {
        val small = listOf(row("only", "Only"))
        assertEquals(small, distinctLandmarks(small))
        assertEquals(7, distinctLandmarks(List(12) { row("id-$it", "Place $it") }).size)
        assertEquals(emptyList<CountryLandmark>(), distinctLandmarks(emptyList()))
    }
}
