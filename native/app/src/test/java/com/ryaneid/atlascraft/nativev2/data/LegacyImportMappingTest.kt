package com.ryaneid.atlascraft.nativev2.data

import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegacyImportMappingTest {
    @Test fun exactModesAndUnsupportedPair() {
        assertEquals(PracticeMode.FIND_COUNTRY, legacyMode("countries", "map_find"))
        assertEquals(PracticeMode.NAME_HIGHLIGHT, legacyMode("countries", "map_identify"))
        assertEquals(PracticeMode.CAPITAL_MATCH, legacyMode("capitals", "choice"))
        assertEquals(PracticeMode.FIND_CAPITAL, legacyMode("capitals", "map_find_capital"))
        assertEquals(PracticeMode.FLAG_TO_COUNTRY, legacyMode("flags", "flag_to_country"))
        assertEquals(PracticeMode.COUNTRY_TO_FLAG, legacyMode("flags", "country_to_flag"))
        assertEquals(PracticeMode.FLAG_ON_MAP, legacyMode("flags", "flag_to_map"))
        assertNull(legacyMode("capitals", "flag_to_map"))
        assertNull(legacyMode("flags", null))
    }

    @Test fun explicitNumericIsoPreservesLeadingZerosAndDoesNotGuessMissingRoster() {
        assertEquals("DZ", legacyCountryCode("012", setOf("DZ")))
        assertEquals("LB", legacyCountryCode("422", setOf("LB")))
        assertEquals("PS", legacyCountryCode("275", setOf("PS")))
        assertNull(legacyCountryCode("12", setOf("DZ")))
        assertNull(legacyCountryCode("422", setOf("DZ")))
        assertNull(legacyCountryCode("LB", setOf("LB")))
    }
}
