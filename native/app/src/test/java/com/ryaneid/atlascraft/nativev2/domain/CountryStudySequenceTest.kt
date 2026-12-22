package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CountryStudySequenceTest {
    private val outline = listOf("country.DK.location", "country.EE.location", "country.FI.location", "country.IS.location")

    @Test fun reviewRoundKeepsEveryCountryInOrder() {
        val previouslyStudied = setOf(outline[0], outline[2])
        assertEquals(0, nextCountryStudyPosition(outline, previouslyStudied, from = -1, remainingOnly = false))
        assertEquals(2, nextCountryStudyPosition(outline, previouslyStudied, from = 1, remainingOnly = false))
        assertEquals(COUNTRY_STUDY_FINISHED, nextCountryStudyPosition(outline, previouslyStudied, from = 3, remainingOnly = false))
    }

    @Test fun unstudiedRoundSkipsOnlyAlreadyLearnedLocations() {
        val previouslyStudied = setOf(outline[0], outline[2], "country.EE.capital")
        assertEquals(1, nextCountryStudyPosition(outline, previouslyStudied, from = -1, remainingOnly = true))
        assertEquals(3, nextCountryStudyPosition(outline, previouslyStudied, from = 1, remainingOnly = true))
        // Skipping the last step doesn't quietly credit either skipped location as studied.
        assertEquals(1, nextCountryStudyPosition(outline, previouslyStudied, from = -1, remainingOnly = true))
    }

    @Test fun completeOrEmptyRegionsDoNotInventANextCountry() {
        assertEquals(COUNTRY_STUDY_FINISHED, nextCountryStudyPosition(outline, outline.toSet(), from = -1, remainingOnly = true))
        assertEquals(COUNTRY_STUDY_FINISHED, nextCountryStudyPosition(emptyList(), emptySet(), from = -1, remainingOnly = false))
    }
}
