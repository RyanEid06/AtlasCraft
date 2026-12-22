package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericGeographyFactsTest {
    @Test
    fun grandTetonRetainsTheUsGsHeightReference() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159106281", "Grand Teton",
            "Mountain peaks", "North America", 4199, null, listOf(shape))
        val question = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION), Random(3)).single()
        assertEquals("4199", question.answer)
        assertEquals("grand-teton-usgs", question.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("4,199 m"))
        assertEquals("natural-earth-elevation-5.1.2", feature.copy(elevationM = 4198).knownElevationSource?.id)
    }

    @Test
    fun mountBakerKeepsHeightAndUsesOfficialReference() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159106239", "Mount Baker",
            "Mountain peaks", "North America", 3286, null, listOf(shape))
        val question = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION), Random(3)).single()
        assertEquals("3286", question.answer)
        assertEquals("baker-usgs", question.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("3,286 m"))
        assertEquals("natural-earth-elevation-5.1.2", feature.copy(elevationM = 3287).knownElevationSource?.id)
    }

    @Test
    fun mountWhitneyKeepsItsExistingAnswerAndNamedDatum() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159106313", "Mount Whitney",
            "Mountain peaks", "North America", 4421, null, listOf(shape))
        val q = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION), Random(3)).single()
        assertEquals("4421", q.answer)
        assertEquals("whitney-nps", q.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("NAVD88"))
    }

    @Test
    fun mountShastaUsesTheUsGsReferenceWithoutRegradingOldSnapshots() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val old = GeographyFeature("mountain-peaks-1159106277", "Mount Shasta",
            "Mountain peaks", "North America", 4322, null, listOf(shape))
        val updated = old.copy(elevationM = 4317)
        val config = PracticeConfig(PracticeMode.ESTIMATE_ELEVATION)
        val previous = physicalQuestions(listOf(old), config, Random(3)).single()
        val question = physicalQuestions(listOf(updated), config, Random(3)).single()
        assertEquals("4322", previous.answer)
        assertEquals("4317", question.answer)
        assertEquals(previous.skillId, question.skillId)
        assertEquals(previous.locations, question.locations)
        assertEquals("shasta-usgs", question.numericFacts.single().source.id)
        assertTrue(updated.elevationSource.contains("4,317 m"))
        assertEquals("natural-earth-elevation-5.1.2", old.knownElevationSource?.id)
    }

    @Test
    fun monteRosaUsesTheHighestSummitWithoutChangingTheExistingAnswer() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159105985", "Monte Rosa Massif",
            "Mountain peaks", "Europe", 4634, null, listOf(shape))
        val question = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION), Random(3)).single()
        assertEquals("4634", question.answer)
        assertEquals("monte-rosa-sac", question.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("Dufourspitze"))
        assertEquals("natural-earth-elevation-5.1.2", feature.copy(elevationM = 4635).knownElevationSource?.id)
    }

    @Test
    fun matterhornUsesTheSwissSummitWithoutChangingTheAnswer() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159105929", "Matterhorn",
            "Mountain peaks", "Europe", 4478, null, listOf(shape))
        val question = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION), Random(3)).single()
        assertEquals("4478", question.answer)
        assertEquals("matterhorn-sac", question.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("Swiss summit"))
    }

    @Test
    fun mountHoodRetainsItsExistingHeightAndSkill() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159106287", "Mount Hood",
            "Mountain peaks", "North America", 3426, null, listOf(shape))
        val question = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION), Random(3)).single()
        assertEquals("3426", question.answer)
        assertEquals("hood-usgs", question.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("3,426 m"))
    }

    @Test
    fun stanleyUsesMargheritaHeightWithoutRewritingAnOldQuestion() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val old = GeographyFeature("mountain-peaks-1159105299", "Mount Stanley",
            "Mountain peaks", "Africa", 4979, null, listOf(shape))
        val current = old.copy(elevationM = 5109)
        val config = PracticeConfig(PracticeMode.ESTIMATE_ELEVATION)
        val previous = physicalQuestions(listOf(old), config, Random(3)).single()
        val question = physicalQuestions(listOf(current), config, Random(3)).single()
        assertEquals("4979", previous.answer)
        assertEquals("5109", question.answer)
        assertEquals(previous.skillId, question.skillId)
        assertEquals(previous.locations, question.locations)
        assertEquals("stanley-uwa", question.numericFacts.single().source.id)
        assertTrue(current.elevationSource.contains("Margherita"))
        assertEquals("natural-earth-elevation-5.1.2", old.knownElevationSource?.id)
    }

    @Test
    fun mountElbrusRetainsTheWesternSummitAnswer() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val feature = GeographyFeature("mountain-peaks-1159105953", "Mount Elbrus",
            "Mountain peaks", "Europe", 5642, null, listOf(shape))
        val q = physicalQuestions(listOf(feature), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION),
            Random(3)).single()
        assertEquals("5642", q.answer)
        assertEquals("elbrus-nasa-2002", q.numericFacts.single().source.id)
        assertTrue(feature.elevationSource.contains("west summit"))
    }

    @Test
    fun vinsonKeeps4892WithTheDatedGpsReport() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val peak = GeographyFeature("mountain-peaks-1159105413", "Vinson Massif",
            "Mountain peaks", "Antarctica", 4892, null, listOf(shape))
        val question = physicalQuestions(listOf(peak), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION),
            Random(3)).single()
        assertEquals("4892", question.answer)
        assertEquals("vinson-gps-2004", question.numericFacts.single().source.id)
        assertTrue(peak.elevationSource.contains("2004"))
    }

    @Test
    fun toubkalUsesMoroccanPublishedHeightWithoutChangingTheHistoricalSnapshot() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val old = GeographyFeature("mountain-peaks-1159105269", "Jbel Toubkal",
            "Mountain peaks", "Africa", 4165, null, listOf(shape))
        val current = old.copy(elevationM = 4167)
        val question = physicalQuestions(listOf(current), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION),
            Random(3)).single()
        assertEquals("4167", question.answer)
        assertEquals("toubkal-anef-2024", question.numericFacts.single().source.id)
        assertTrue(current.elevationSource.contains("2024"))
        assertEquals("natural-earth-elevation-5.1.2", old.knownElevationSource?.id)
    }

    @Test
    fun denaliUses2015SummitSurveyWithoutReclassifyingAnOldHeight() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val old = GeographyFeature("mountain-peaks-1159106297", "Denali",
            "Mountain peaks", "North America", 6194, null, listOf(shape))
        val surveyed = old.copy(elevationM = 6190)
        val question = physicalQuestions(listOf(surveyed), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION),
            Random(3)).single()
        assertEquals("6190", question.answer)
        assertEquals("denali-usgs-noaa-2015", question.numericFacts.single().source.id)
        assertTrue(surveyed.elevationSource.contains("20,310 ft"))
        assertEquals("natural-earth-elevation-5.1.2", old.knownElevationSource?.id)
    }

    @Test
    fun montBlancRetains4807WithADatedSurveyRatherThanAFixedSnowCap() {
        val shape = GeographyShape(MapPoint(4f, 3f), MapFrame(0f, 0f, 9f, 8f), "")
        val peak = GeographyFeature("mountain-peaks-1159105949", "Mont Blanc",
            "Mountain peaks", "Europe", 4807, null, listOf(shape))
        val question = physicalQuestions(listOf(peak), PracticeConfig(PracticeMode.ESTIMATE_ELEVATION),
            Random(3)).single()
        assertEquals("4807", question.answer)
        assertEquals("mont-blanc-ign-2026", question.numericFacts.single().source.id)
        assertTrue(peak.elevationSource.contains("17 September 2026"))
    }

    @Test
    fun aconcaguaUsesIgnHeightWithoutChangingTheExistingLocationQuestion() {
        val shape = GeographyShape(MapPoint(3f, 4f), MapFrame(0f, 0f, 9f, 8f), "")
        val old = GeographyFeature("mountain-peaks-1159108719", "Aconcagua",
            "Mountain peaks", "South America", 6959, null, listOf(shape))
        val config = PracticeConfig(PracticeMode.ESTIMATE_ELEVATION)
        val previous = physicalQuestions(listOf(old), config, Random(8)).single()
        val updated = physicalQuestions(listOf(old.copy(elevationM = 6961)), config, Random(8)).single()
        assertEquals("6959", previous.answer)
        assertEquals("6961", updated.answer)
        assertEquals(previous.skillId, updated.skillId)
        assertEquals(previous.locations, updated.locations)
        assertEquals("aconcagua-ign-2011-2012", updated.numericFacts.single().source.id)
    }

    @Test
    fun aorakiUsesTheSurveyedHeightForNewQuestionsWithoutChangingTheLocationSkill() {
        val point = MapPoint(3f, 4f)
        val shape = GeographyShape(point, MapFrame(0f, 0f, 10f, 10f), "")
        val oldPeak = GeographyFeature("mountain-peaks-1159107729", "Aoraki / Mount Cook",
            "Mountain peaks", "Oceania", 3754, null, listOf(shape))
        val current = oldPeak.copy(elevationM = 3724)
        val setup = PracticeConfig(PracticeMode.ESTIMATE_ELEVATION)
        val oldRound = physicalQuestions(listOf(oldPeak), setup, Random(8)).single()
        val newRound = physicalQuestions(listOf(current), setup, Random(8)).single()
        assertEquals("3754", oldRound.answer)
        assertEquals("3724", newRound.answer)
        assertEquals(oldRound.skillId, newRound.skillId)
        assertEquals(oldRound.locations, newRound.locations)
        assertEquals("aoraki-survey-2013", newRound.numericFacts.single().source.id)
    }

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
