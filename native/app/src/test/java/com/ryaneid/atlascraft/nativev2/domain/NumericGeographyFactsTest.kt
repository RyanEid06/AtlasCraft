package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericGeographyFactsTest {
    @Test
    fun densityRankingRequiresThreeDifferentDisplayedValues() {
        val countries = listOf("AA", "BB", "CC", "DD").map {
            Country(it, it, "Capital $it", "Europe", "Europe", "", emptyList())
        }
        // AA and BB are numerically different but both display 8.4 people per km².
        val reference = PracticeReference(statistics = mapOf(
            "AA" to CountryStatistics(840, 100.0, emptyList()),
            "BB" to CountryStatistics(841, 100.0, emptyList()),
            "CC" to CountryStatistics(600, 100.0, emptyList()),
            "DD" to CountryStatistics(1200, 100.0, emptyList()),
        ))
        fun rank(pool: List<Country>, seed: Int) =
            advancedQuestion(PracticeMode.RANK_DENSITY, pool[0], pool, pool, reference, Random(seed))

        assertNull(rank(countries.take(3), 1))
        repeat(20) { seed ->
            val rank = requireNotNull(rank(countries, seed))
            assertEquals("DD|AA|CC", rank.answer)
            assertEquals(setOf("DD", "AA", "CC"), rank.choices.map { it.value }.toSet())
        }
    }

    @Test
    fun deadSeaPolygonRemainsVisibleButIsNotANewAreaAnswer() {
        val shape = GeographyShape(MapPoint(0f, 0f), MapFrame(0f, 0f, 1f, 1f), "")
        fun lake(id: String, name: String, area: Double) =
            GeographyFeature(id, name, "Lakes and reservoirs", null, null, area, listOf(shape))
        val deadSea = lake("lakes-and-reservoirs-1159126747", "Dead Sea", 631.0)
        val otherPart = lake("lakes-and-reservoirs-1159126865", "Dead Sea", 156.4)
        val otherLake = lake("another-lake", "Another lake", 235.0)
        val config = PracticeConfig(PracticeMode.ESTIMATE_LAKE_AREA)

        assertTrue(deadSea.mappedLakeAreaSource.contains("not a whole-lake area"))
        assertEquals(631.0, requireNotNull(deadSea.mappedAreaKm2), 0.0)
        assertEquals("another-lake", physicalQuestions(listOf(deadSea, otherPart, otherLake), config, Random(1))
            .single().subjectId)
        assertTrue(physicalQuestions(listOf(deadSea), config, Random(1), targetIds = setOf(deadSea.id)).isEmpty())
    }

    @Test
    fun riverMetadataUsesTheNamedPrimaryArchiveOnlyForItsSixExactReadings() {
        val ids = listOf("c703ffe1ee35", "c9ebf000b546", "42b69224c634", "804fe1fb1e05", "d0f596486373", "9a9d0ef6b139")
        for ((id, km) in ids.zip(listOf(6650, 6436, 6300, 4700, 4350, 2888))) {
            val river = GeographyFeature("rivers-$id", "River", "Rivers", null, null, null, emptyList(), lengthKm = km)
            val source = requireNotNull(river.confirmedRiverLengthSource)
            assertEquals("2024 archive", source.edition)
            assertEquals("km", source.unit)
            assertTrue(source.name.contains("Major rivers"))
            assertTrue(requireNotNull(source.url).contains("loc.gov"))
            assertNull(river.copy(lengthKm = km + 1).confirmedRiverLengthSource)
        }
        assertNull(GeographyFeature("unknown", "River", "Rivers", null, null, null,
            emptyList(), lengthKm = 6650).confirmedRiverLengthSource)
    }

    @Test
    fun summitReferencesDistinguishExactSurveyAndUndatedNamedTableFromMapLayer() {
        val references = mapOf(
            "1159105715" to 8849, "1159105729" to 8611, "1159105823" to 8586,
            "lhotse" to 8516, "makalu" to 8485, "cho-oyu" to 8188, "1159105705" to 8167,
            "manaslu" to 8163, "1159105791" to 8125, "annapurna-i" to 8091,
            "gasherbrum-i" to 8080, "broad-peak" to 8051, "gasherbrum-ii" to 8034, "shishapangma" to 8027,
        )
        for ((id, metres) in references) {
            val peak = GeographyFeature("mountain-peaks-$id", "Mountain", "Mountain peaks",
                null, metres, null, emptyList(), collection = "The 14 eight-thousanders")
            val source = requireNotNull(peak.knownElevationSource)
            assertEquals("m", source.unit)
            if (id == "1159105715") {
                assertEquals("8 December 2020", source.edition)
                assertTrue(source.definition.contains("8,848.86"))
            } else {
                assertTrue(source.name.contains("8000ers.com"))
                assertNull(source.edition)
            }
            assertNull(peak.copy(elevationM = metres + 1).knownElevationSource)
        }
        val mapped = GeographyFeature("mountain-peaks-12", "Point", "Mountain peaks",
            null, 3000, null, emptyList())
        assertEquals("v5.1.2", mapped.knownElevationSource?.edition)
        assertTrue(mapped.elevationSource.contains("Survey date"))
    }

    @Test
    fun nationalIndicatorsAreHistoricalObservationsNotMappedOrLiveEstimates() {
        assertEquals("2023 observations", wdiPopulation2023.edition)
        assertTrue(wdiPopulation2023.definition.contains("SP.POP.TOTL"))
        assertTrue(wdiLand2023.limitation.contains("not an estimate traced from the map outline"))
        assertTrue(wdiDerivedDensity2023.definition.contains("divided"))
        assertNull(wdiDerivedDensity2023.url)
    }

    @Test
    fun generatorsCaptureEachExactOperandOnlyFromNamedReferencesAndDoNotChangeTheQuestion() {
        val countries = listOf("AA", "BB", "CC").map {
            Country(it, it, "Capital $it", "Europe", "Europe", "", emptyList())
        }
        val stats = mapOf("AA" to 1000L, "BB" to 2000L, "CC" to 3000L)
            .mapValues { CountryStatistics(it.value, 50.0, emptyList()) }
        val reference = PracticeReference(statistics = stats, hasBundledWdi = true)
        fun rank(ref: PracticeReference) =
            requireNotNull(advancedQuestion(PracticeMode.RANK_POPULATION, countries[0], countries, countries, ref, Random(8)))
        val ranked = rank(reference)
        assertEquals(listOf("CC", "BB", "AA"), ranked.numericFacts.map { it.subjectId })
        assertEquals(listOf(3000.0, 2000.0, 1000.0), ranked.numericFacts.map { it.referenceValue })
        assertEquals(listOf("3,000", "2,000", "1,000"), ranked.numericFacts.map { it.displayedValue })
        assertEquals(ranked.copy(numericFacts = emptyList()), rank(reference.copy(hasBundledWdi = false)))
        assertTrue(rank(reference.copy(year = 2025)).numericFacts.isEmpty())
        assertTrue(ranked.accepts("CC|BB|AA"))

        val shape = GeographyShape(MapPoint(0f, 0f), MapFrame(0f, 0f, 1f, 1f), "")
        val nile = GeographyFeature("rivers-c703ffe1ee35", "Nile", "Rivers",
            null, null, null, listOf(shape), lengthKm = 6650)
        val estimate = PracticeConfig(PracticeMode.ESTIMATE_RIVER_LENGTH)
        val quiz = physicalQuestions(listOf(nile), estimate, Random(8)).single()
        assertEquals(6650.0, quiz.numericFacts.single().referenceValue, 0.0)
        assertEquals("6650", quiz.answer)
        assertEquals(665.0, requireNotNull(quiz.tolerance), 0.0)
        val mismatched = physicalQuestions(listOf(nile.copy(lengthKm = 6651)), estimate, Random(8)).single()
        assertTrue(mismatched.numericFacts.isEmpty())
        assertEquals("6651", mismatched.answer)
    }
}
