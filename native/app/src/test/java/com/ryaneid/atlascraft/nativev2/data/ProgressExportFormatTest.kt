package com.ryaneid.atlascraft.nativev2.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressExportFormatTest {
    @Test fun neutralizesFormulaTextWithoutChangingNumericValues() {
        assertEquals("\"' =2+2\"", progressCsvCell(" =2+2"))
        assertEquals("\"'\u200b@A1\"", progressCsvCell("\u200b@A1"))
        assertEquals("\"'-4\"", progressCsvCell("-4"))
        assertEquals("-4", progressCsvCell(-4))
        assertEquals("", progressCsvCell(null))
    }

    @Test fun quotesAndPreservesLineBreaksAndRecognizesStableSubjects() {
        assertEquals("\"Paris,\"\" France\nEurope\"", progressCsvCell("Paris,\" France\nEurope"))
        assertEquals("country.FR", progressSubjectId("country.FR.capital"))
        assertEquals("feature.test.part", progressSubjectId("feature.test.part.length"))
        assertNull(progressSubjectId("country.FR"))
        assertNull(progressSubjectId(null))
    }
}
