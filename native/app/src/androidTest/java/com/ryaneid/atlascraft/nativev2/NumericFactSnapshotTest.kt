package com.ryaneid.atlascraft.nativev2

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.PracticeLocation
import com.ryaneid.atlascraft.nativev2.domain.SourcedMapGeometry
import com.ryaneid.atlascraft.nativev2.domain.NumericFactOperand
import com.ryaneid.atlascraft.nativev2.domain.PracticeChoice
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeQuestion
import com.ryaneid.atlascraft.nativev2.domain.wdiPopulation2023
import com.ryaneid.atlascraft.nativev2.ui.freezeQuestions
import com.ryaneid.atlascraft.nativev2.ui.restoreQuestions
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NumericFactSnapshotTest {
    private val first = Country("AA", "Alpha", "A", "Europe", "Europe", "", emptyList())
    private val second = Country("BB", "Beta", "B", "Europe", "Europe", "", emptyList())
    private val countries = listOf(first, second)
    private val estimate = PracticeQuestion(
        PracticeMode.ESTIMATE_POPULATION, first, "Estimate Alpha's population.",
        emptyList(), "1000", "1,000", skillId = "country.AA.population", tolerance = 100.0,
        numericFacts = listOf(NumericFactOperand(first.code, first.name, 1000.0, "1,000", wdiPopulation2023)),
    )
    private val comparison = PracticeQuestion(
        PracticeMode.POPULATION, first, "Which is greater?",
        listOf(PracticeChoice("BB", "Beta"), PracticeChoice("AA", "Alpha")),
        "BB", "Beta", skillId = "country.AA.populationComparison",
        numericFacts = estimate.numericFacts + NumericFactOperand(second.code, second.name, 2000.0, "2,000", wdiPopulation2023),
    )

    @Test
    fun namedOperandSnapshotsRoundTripAndLegacyReadsNeverBackfillEvidence() {
        val current = listOf(estimate, comparison)
        val frozen = freezeQuestions(current)
        assertEquals(current, restoreQuestions(frozen, countries))

        val legacyWire = JSONArray(frozen)
        repeat(legacyWire.length()) { legacyWire.getJSONObject(it).remove("numericFacts") }
        val recovered = restoreQuestions(legacyWire.toString(), countries)
        assertEquals(current.map { it.copy(numericFacts = emptyList()) }, recovered)
        assertTrue(recovered[0].accepts("1100"))
        assertFalse(recovered[0].accepts("1101"))
        assertTrue(recovered[1].accepts("BB"))
        assertEquals(comparison.choices, recovered[1].choices)
    }

    @Test
    fun malformedOptionalEvidenceNeverPreventsRoundRestoreOrChangesScoring() {
        val damaged = JSONArray(freezeQuestions(listOf(estimate)))
        damaged.getJSONObject(0).getJSONArray("numericFacts").getJSONObject(0)
            .put("referenceValue", "not-a-number")
        val recovered = restoreQuestions(damaged.toString(), countries).single()
        assertEquals(estimate.copy(numericFacts = emptyList()), recovered)
        assertTrue(recovered.accepts("900"))
        assertFalse(recovered.accepts("899"))
    }

    @Test
    fun offlineRoundRetainsMapAttributionAndStillReadsOldNineFieldLocations() {
        val path = "M10,10L12,10L12,12Z"
        val plain = GeographyShape(MapPoint(10f, 10f), MapFrame(9f, 9f, 4f, 4f), path)
        val attributed = plain.copy(sourcedGeometry = SourcedMapGeometry.PROTECTED_AREA)
        val quiz = PracticeQuestion(
            PracticeMode.FIND_WATERFALL, null, "Find the studied place", emptyList(), "a", "A",
            skillId = "qa.saved-map", locations = listOf(
                PracticeLocation("a", "A", attributed), PracticeLocation("b", "B", plain),
            ),
        )
        val current = freezeQuestions(listOf(quiz))
        val loaded = restoreQuestions(current, emptyList()).single()
        assertEquals(quiz, loaded)
        assertTrue(loaded.locations.first().shape.requiresOsmAttribution)
        assertFalse(loaded.locations.last().shape.requiresOsmAttribution)

        val legacy = JSONArray(current)
        legacy.getJSONObject(0).getJSONArray("locations").getJSONArray(0).remove(9)
        val recovered = restoreQuestions(legacy.toString(), emptyList()).single()
        assertEquals(plain, recovered.locations.first().shape)
        assertEquals("a", recovered.answer)
        assertTrue(recovered.accepts("a"))
    }
}
