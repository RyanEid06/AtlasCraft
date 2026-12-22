package com.ryaneid.atlascraft.expedition

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpeditionRequestTest {
    @Test fun measuredGridAllowsPeakAndRangeWhileSummitDetailRemainsPeakOnly() {
        val peak = "mountain-peaks-1159106313"
        val range = "mountain-ranges-1159103951"
        assertTrue(isDetailedFieldRequest("measured-grid", peak))
        assertTrue(isDetailedFieldRequest("measured-grid", range))
        assertTrue(isDetailedFieldRequest("summit-detail", peak))
        assertFalse(isDetailedFieldRequest("summit-detail", range))
    }

    @Test fun malformedAndUnrelatedRequestsAreRejected() {
        for (site in listOf(null, "mountain-peaks-", "mountain-ranges-../bad",
                "mountain-ranges-" + "a".repeat(75), "volcano-322010", "place-baalbek")) {
            assertFalse(isDetailedFieldRequest("measured-grid", site))
            assertFalse(isDetailedFieldRequest("summit-detail", site))
        }
        assertFalse(isDetailedFieldRequest("regional", "mountain-peaks-1159106313"))
    }
}
