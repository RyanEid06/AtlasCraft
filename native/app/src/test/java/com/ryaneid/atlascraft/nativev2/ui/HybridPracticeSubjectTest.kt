package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.physicalQuestions
import com.ryaneid.atlascraft.nativev2.domain.practiceFeatureChoices
import com.ryaneid.atlascraft.nativev2.domain.polarStudyIds
import kotlin.random.Random
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.countryPracticeModes
import com.ryaneid.atlascraft.nativev2.ui.rooms.flags.flagRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.capitals.capitalRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.catalogRoomFor
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.worldFactRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.CountryMeasure
import com.ryaneid.atlascraft.nativev2.domain.CountryStatistics
import com.ryaneid.atlascraft.nativev2.ui.rooms.deckRooms
import com.ryaneid.atlascraft.nativev2.ui.rooms.catalogRooms
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.mountainRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.countryRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.challengeRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.specialChallengeModes
import com.ryaneid.atlascraft.nativev2.ui.rooms.roomDirectory
import com.ryaneid.atlascraft.nativev2.ui.rooms.indexedRoomKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridPracticeSubjectTest {
    @Test
    fun everyOrdinaryModeHasExactlyOneDiscoverableSubject() {
        val groups = ordinaryModes.groupBy(::hybridPracticeSubject)
        assertEquals(PracticeMode.entries.size - 5, groups.values.sumOf { it.size })
        assertEquals(ordinaryModes.toSet(), groups.values.flatten().toSet())
        assertEquals(HybridPracticeSubject.entries.toSet(), groups.keys)
        assertFalse(groups.values.flatten().contains(PracticeMode.DAILY_PUZZLE))
    }

    @Test
    fun genreLabelsKeepPhysicalAndWorldFactsDistinct() {
        assertTrue(physicalModes.all {
            hybridPracticeSubject(it) in setOf(HybridPracticeSubject.PHYSICAL, HybridPracticeSubject.RIVERS, HybridPracticeSubject.MOUNTAINS)
        })
        assertEquals(setOf(PracticeMode.FIND_RIVER, PracticeMode.ESTIMATE_RIVER_LENGTH, PracticeMode.RANK_RIVER_LENGTH),
            ordinaryModes.filter { hybridPracticeSubject(it) == HybridPracticeSubject.RIVERS }.toSet())
        assertEquals(HybridPracticeSubject.MOUNTAINS, hybridPracticeSubject(PracticeMode.FIND_PEAK))
        assertEquals(HybridPracticeSubject.WORLD_FACTS, hybridPracticeSubject(PracticeMode.HIGHER_LOWER))
        assertEquals(HybridPracticeSubject.WORLD_FACTS, hybridPracticeSubject(PracticeMode.RANK_DENSITY))
        assertEquals(HybridPracticeSubject.FLAGS, hybridPracticeSubject(PracticeMode.FLAG_ON_MAP))
        assertEquals(HybridPracticeSubject.CAPITALS, hybridPracticeSubject(PracticeMode.TYPE_ALL_CAPITALS))
        assertEquals(HybridPracticeSubject.CHALLENGES, hybridPracticeSubject(PracticeMode.TIMED))
        assertEquals(HybridPracticeSubject.COUNTRIES, hybridPracticeSubject(PracticeMode.IDENTIFY_REGION))
    }

    @Test
    fun countryRoomHasMapAndBordersButNotFlagsCapitalsOrPhysicalModes() {
        val expected = setOf(PracticeMode.FIND_COUNTRY, PracticeMode.NAME_HIGHLIGHT, PracticeMode.IDENTIFY_REGION,
            PracticeMode.TYPE_HIGHLIGHT, PracticeMode.TYPE_ALL, PracticeMode.SILHOUETTE, PracticeMode.NEIGHBOR, PracticeMode.MYSTERY)
        assertEquals(expected, countryPracticeModes.toSet())
        assertEquals(PracticeMode.FIND_COUNTRY, countryPracticeModes.first())
    }

    @Test
    fun flagRoomCoversEveryFlagModeWithoutAnyCapitalOrPhysicalMode() {
        assertEquals(ordinaryModes.filter { hybridPracticeSubject(it) == HybridPracticeSubject.FLAGS }.toSet(),
            flagRoomSpec.modes.toSet())
        assertEquals(PracticeMode.FLAG_TO_COUNTRY, flagRoomSpec.modes.first())
        assertFalse(flagRoomSpec.previewMap)
    }

    @Test
    fun capitalRoomOwnsEveryCapitalModeAndNoOthers() {
        assertEquals(ordinaryModes.filter { hybridPracticeSubject(it) == HybridPracticeSubject.CAPITALS }.toSet(),
            capitalRoomSpec.modes.toSet())
        assertEquals(PracticeMode.CAPITAL_MATCH, capitalRoomSpec.modes.first())
    }

    @Test
    fun riverRoomGroupsBothCatalogEntriesAndAllThreeRiverModes() {
        val room = requireNotNull(catalogRoomFor("Rivers"))
        assertEquals(room, catalogRoomFor("Major rivers with reference lengths"))
        assertEquals(setOf(PracticeMode.FIND_RIVER, PracticeMode.ESTIMATE_RIVER_LENGTH, PracticeMode.RANK_RIVER_LENGTH),
            room.practice.modes.toSet())
        assertEquals("rivers-c703ffe1ee35", room.featured?.first)
    }

    @Test
    fun physicalItemMenusUseTheSelectedSubjectsAndHideUnusableFacts() {
        fun feature(id: String, category: String) =
            GeographyFeature(id, id, category, null, null, null, emptyList())
        val nile = feature("Nile", "Rivers").copy(lengthKm = 6650)
        val riverWithoutLength = feature("Orontes", "Rivers")
        val peak = feature("Everest", "Mountain peaks").copy(elevationM = 8849, collection = "The 14 eight-thousanders")
        val range = feature("Himalayas", "Mountain ranges")
        val lake = feature("Baikal", "Lakes and reservoirs").copy(mappedAreaKm2 = 31400.0)
        val volcano = feature("Rainier", "Volcanoes")
        val waterfall = feature("Niagara", "Waterfalls")
        val wonder = feature("Baalbek", "Wonders")
        val features = listOf(nile, riverWithoutLength, peak, range, lake, volcano, waterfall, wonder)
        val expected = mapOf(
            PracticeMode.FIND_RIVER to listOf(nile, riverWithoutLength),
            PracticeMode.ESTIMATE_RIVER_LENGTH to listOf(nile),
            PracticeMode.RANK_RIVER_LENGTH to listOf(nile),
            PracticeMode.FIND_PEAK to listOf(peak), PracticeMode.FIND_RANGE to listOf(range),
            PracticeMode.FIND_LAKE to listOf(lake), PracticeMode.ESTIMATE_LAKE_AREA to listOf(lake),
            PracticeMode.FIND_VOLCANO to listOf(volcano), PracticeMode.FIND_WATERFALL to listOf(waterfall),
            PracticeMode.IDENTIFY_WONDER to listOf(wonder),
        )
        for ((mode, allowed) in expected) {
            assertEquals(mode.name, allowed, practiceFeatureChoices(features, setOf(mode), explicitBank = false))
        }
    }

    @Test
    fun lakesRoomOwnsLocationAndMappedAreaWithoutRiverModes() {
        val room = requireNotNull(catalogRoomFor("Lakes and reservoirs"))
        assertEquals(setOf(PracticeMode.FIND_LAKE, PracticeMode.ESTIMATE_LAKE_AREA), room.practice.modes.toSet())
        assertFalse(PracticeMode.FIND_RIVER in room.practice.modes)
    }

    @Test
    fun oceanRoomCannotFallBackToAnotherSubjectOrCatalogOnlyPlaces() {
        fun feature(id: String, category: String, reference: Boolean = false) =
            GeographyFeature(id, id, category, null, null, null, emptyList(), catalogOnly = reference)
        val features = listOf(feature("ocean", "Oceans"), feature("sea", "Seas"),
            feature("river", "Rivers"), feature("reference-sea", "Seas", true))
        val room = requireNotNull(catalogRoomFor("Oceans")).practice
        assertEquals(setOf("ocean", "sea"), room.scopedFeatures(features, emptySet()))
        assertEquals(setOf("sea"), room.scopedFeatures(features, setOf("sea", "river")))
        assertEquals(emptySet<String>(), room.scopedFeatures(features, setOf("river")))
    }

    @Test
    fun polarRunCanAskAntarcticaWithoutGrantingCreditToUnseenPolarChoices() {
        val antarctica = "polar-regions-1159320335"
        val shape = GeographyShape(MapPoint(10f, 20f), MapFrame(5f, 15f, 10f, 10f), "")
        val features = polarStudyIds.map { id ->
            val category = if (id == antarctica) "Polar regions" else if (id.startsWith("oceans")) "Oceans" else "Islands"
            GeographyFeature(id, id, category, null, null, null, listOf(shape, shape))
        }
        val room = requireNotNull(catalogRoomFor("Polar regions")).practice
        val codes = requireNotNull(room.scopedFeatures(features, emptySet()))
        assertEquals(polarStudyIds, codes)
        val config = PracticeConfig(PracticeMode.IDENTIFY_FEATURE, countryCodes = codes)
        assertTrue(physicalQuestions(features, config, Random(0), studied = StudiedFacts(emptyList())).isEmpty())
        val learned = StudiedFacts(listOf("feature.$antarctica.identity"))
        val question = physicalQuestions(features, config, Random(0), studied = learned).single()
        assertEquals(antarctica, question.answer)
        assertEquals(polarStudyIds, question.choices.map { it.value }.toSet())
    }

    @Test
    fun worldFactsOwnEveryNumericCountryModeAndUseLandDensity() {
        assertEquals(ordinaryModes.filter { hybridPracticeSubject(it) == HybridPracticeSubject.WORLD_FACTS }.toSet(),
            worldFactRoom.modes.toSet())
        assertEquals(37.5, CountryMeasure.Density.read(CountryStatistics(300L, 8.0, emptyList())))
        assertEquals(null, CountryMeasure.Density.read(CountryStatistics(300L, 0.0, emptyList())))
    }

    @Test
    fun allPlayableModesAreRepresentedAcrossExactlyFourteenRooms() {
        val rooms = listOf(mountainRoomSpec, countryRoomSpec, worldFactRoom, challengeRoom) +
            deckRooms.map { it.practice } + catalogRooms.map { it.practice }
        assertEquals(14, rooms.map { it.key }.toSet().size)
        assertEquals(roomDirectory.keys, rooms.map { it.key }.toSet())
        assertEquals(roomDirectory.keys, indexedRoomKeys.toSet())
        assertEquals(14, indexedRoomKeys.size)
        assertEquals(42, roomDirectory.values.flatMap { listOf(it.learn, it.practice, it.setup) }.toSet().size)
        val modes = rooms.flatMap { it.modes }
        assertEquals(ordinaryModes.toSet(), modes.toSet())
        assertEquals(setOf(PracticeMode.IDENTIFY_FEATURE), modes.groupingBy { it }.eachCount()
            .filterValues { it > 1 }.keys)
        assertTrue(modes.none { it in specialChallengeModes })
        assertEquals(PracticeMode.entries.toSet(), modes.toSet() + specialChallengeModes)
        assertEquals(47, (modes.toSet() + specialChallengeModes).size)
    }

    @Test
    fun mountainRoomContainsOnlyItsFivePracticeModes() {
        val expected = setOf(PracticeMode.FIND_PEAK, PracticeMode.FIND_RANGE, PracticeMode.ESTIMATE_ELEVATION,
            PracticeMode.RANK_ELEVATION, PracticeMode.COMPARE_ELEVATION)
        assertEquals(expected, ordinaryModes.filter { hybridPracticeSubject(it) == HybridPracticeSubject.MOUNTAINS }.toSet())
        assertFalse(PracticeMode.FIND_RIVER in expected)
        assertFalse(PracticeMode.CAPITAL_MATCH in expected)
    }
}
