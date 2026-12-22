package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class StudyRegionTest {
    private val world = listOf(
        Country("EG", "Egypt", "Cairo", "Africa", "North Africa", "", emptyList()),
        Country("GH", "Ghana", "Accra", "Africa", "West Africa", "", emptyList()),
        Country("ET", "Ethiopia", "Addis Ababa", "Africa", "East Africa", "", emptyList()),
        Country("JP", "Japan", "Tokyo", "Asia", "East Asia", "", emptyList()),
        Country("LB", "Lebanon", "Beirut", "Asia", "West Asia", "", emptyList()),
    )

    @Test fun everyRosterContinentAndSubregionCanBePicked() {
        world.forEach { country ->
            val continent = StudyRegion.continent(country.continent)
            val subregion = StudyRegion.subregion(country.continent, country.subregion)
            assertEquals(continent, StudyRegion.fromKey(continent.key))
            assertEquals(subregion, StudyRegion.fromKey(subregion.key))
            assertTrue(continent.contains(country))
            assertTrue(subregion.contains(country))
        }
        val westAfrica = StudyRegion.subregion("Africa", "West Africa")
        assertEquals(listOf("GH"), world.filter(westAfrica::contains).map(Country::code))
    }

    @Test fun namedTransboundaryPlacesAreAvailableInTheirRelatedChunks() {
        val nile = feature("nile", "Nile", "Egypt and Ethiopia")
        assertTrue(FeatureRegionCoverage(world, setOf("r:Africa|North Africa"), null).contains(nile))
        assertTrue(FeatureRegionCoverage(world, setOf("r:Africa|East Africa"), null).contains(nile))
        assertFalse(FeatureRegionCoverage(world, setOf("r:Africa|West Africa"), null).contains(nile))
        assertFalse(FeatureRegionCoverage(world, setOf("r:Asia|East Asia"), null).contains(nile))
        assertFalse(FeatureRegionCoverage(world, setOf("c:Unknown"), null).contains(nile))
    }

    @Test fun physicalQuestionUsesIdenticalRegionalTargetGateButCanHaveUnseenDistractors() {
        val features = listOf(feature("nile", "Nile", "Egypt"),
            feature("volta", "Volta", "Ghana"), feature("omo", "Omo", "Ethiopia"))
        val scope = setOf("r:Africa|North Africa")
        val coverage = FeatureRegionCoverage(world, scope, null)
        val targets = features.filter(coverage::contains).mapTo(hashSetOf(), GeographyFeature::id)
        assertEquals(setOf("nile"), targets)
        val educated = StudiedFacts(setOf("feature.nile.identity", "feature.volta.identity"))
        val q = physicalQuestions(features, PracticeConfig(PracticeMode.IDENTIFY_FEATURE, scope), Random(6),
            countries = world, studied = educated, coveredTargets = targets).single()
        assertEquals("nile", q.answer)
        assertTrue(q.choices.any { it.value == "omo" })
    }

    @Test fun comparisonCannotBorrowAnOutsideRegionOperand() {
        val stats = PracticeReference(mapOf(
            "EG" to CountryStatistics(100L, 10.0, emptyList()),
            "GH" to CountryStatistics(40L, 10.0, emptyList()),
            "ET" to CountryStatistics(70L, 10.0, emptyList()),
            "JP" to CountryStatistics(200L, 10.0, emptyList()),
        ))
        val taught = StudiedFacts(setOf("country.EG.population", "country.JP.population"))
        assertTrue(practiceQuestions(world, PracticeConfig(PracticeMode.POPULATION, setOf("c:Africa")),
            Random(2), stats, studied = taught).isEmpty())
    }

    @Test fun southAmericaHasTwoStudyChunksAndDoesNotZoomToTheWorld() {
        val roster = listOf(
            Country("BR", "Brazil", "Brasilia", "South America", "South America", "", emptyList()),
            Country("AR", "Argentina", "Buenos Aires", "South America", "South America", "", emptyList()),
            Country("CO", "Colombia", "Bogota", "South America", "South America", "", emptyList()),
        )
        val southern = StudyRegion.subregion("South America", "Brazil & Southern Cone")
        val northern = StudyRegion.subregion("South America", "Northern & western South America")
        assertEquals(listOf("BR", "AR"), roster.filter(southern::contains).map(Country::code))
        assertEquals(listOf("CO"), roster.filter(northern::contains).map(Country::code))
        assertEquals(roster.size, roster.count(StudyRegion.subregion("South America", "South America")::contains))
        val scene = MapScene(listOf(
            MapCountry("BR", null, MapPoint(300f, 260f), 2f),
            MapCountry("AR", null, MapPoint(240f, 330f), 2f),
            MapCountry("CO", null, MapPoint(100f, 130f), 2f),
        ), emptyList())
        val worldFrame = MapFrame(0f, 0f, 1000f, 480f)
        val map = AtlasGeometry(scene, scene, mapOf("" to worldFrame))
        val narrowed = map.frameWithRegionalTargets(setOf(southern.key), setOf("BR", "AR"))
        assertTrue(narrowed.encloses(MapPoint(300f, 260f)))
        assertFalse(narrowed.encloses(MapPoint(100f, 130f)))
        assertTrue(narrowed.width < worldFrame.width / 2)
    }

    private fun feature(id: String, name: String, region: String): GeographyFeature {
        val shape = GeographyShape(MapPoint(30f, 20f), MapFrame(25f, 15f, 10f, 10f), "")
        return GeographyFeature(id, name, "Rivers", region, null, null, listOf(shape, shape))
    }
}
