package com.ryaneid.atlascraft.nativev2

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ryaneid.atlascraft.nativev2.domain.knownElevationSource
import org.json.JSONArray
import org.json.JSONObject
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourcedOutlineTest {
    @Test fun jejuCoastIsPresentInBothProjectionsWithoutChangingItsPinOrUnescoSite() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features
        val jeju = atlas.single { it.id == "wonder-jeju-island" }
        assertEquals(2, jeju.maps.size)
        assertEquals(listOf(832.8f, 398.8f), jeju.maps.map { it.anchor.x })
        assertEquals(listOf(152.4f, 152.4f), jeju.maps.map { it.anchor.y })
        assertTrue("Generalized coastline, not a marker", jeju.maps.all {
            it.path.endsWith("Z") && it.path.count { command -> command == 'L' } >= 50
        })
        assertTrue("Never relabel the whole coast as the UNESCO property's boundaries",
            atlas.single { it.id == "heritage-1264" }.maps.all { it.path.isBlank() })
    }

    @Test fun hallasanAndHallaShareThreeMeasuredContoursWithoutMovingTheirReferencePins() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features
        val mountain = atlas.single { it.id == "mountain-peaks-1159105847" }
        val volcano = atlas.single { it.id == "volcano-306040" }
        assertEquals("Mountain peaks", mountain.category)
        assertEquals("Volcanoes", volcano.category)
        assertEquals(1950, mountain.elevationM)
        assertEquals(1919, volcano.elevationM)
        for (feature in listOf(mountain, volcano)) {
            assertEquals(listOf(832.8f, 398.8f), feature.maps.map { it.anchor.x })
            assertEquals(listOf(152.4f, 152.4f), feature.maps.map { it.anchor.y })
            assertTrue("Draw measured contours as lines, not a filled footprint", feature.maps.all { shape ->
                shape.sectionContours && shape.path.count { it == 'M' } == 3 && shape.path.count { it == 'Z' } == 3
            })
        }
        assertEquals(mountain.maps.map { it.path }, volcano.maps.map { it.path })
    }

    @Test fun snowdonShowsSourcedContoursWithoutChangingTheRegionalTerrainReference() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val peak = app.geography.load().features.single { it.id == "mountain-peaks-1159106827" }
        assertEquals(1085, peak.elevationM)
        assertTrue("Keep the existing regional terrain route", peak.hasRegionalRelief)
        assertEquals(listOf(490.2f, 96.2f), peak.maps.map { it.anchor.x })
        assertEquals(listOf(89.8f, 89.8f), peak.maps.map { it.anchor.y })
        assertTrue("The local 2D contours are not the 3D scene footprint", peak.maps.all {
            it.sectionContours && !it.sectionIsFrame && it.path.count { command -> command == 'Z' } == 3
        })
    }

    @Test fun matchedCatalogSummitsHaveThreeProjectedBandsAndAnIndependentLocalReference() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val raw = JSONObject(app.assets.open("geography.json").bufferedReader().use { it.readText() })
            .getJSONArray("features")
        val originals = (0 until raw.length()).associate { i -> raw.getJSONObject(i).let { it.getString("id") to it } }
        val gnis = "https://edits.nationalmap.gov/"
        val geoNames = "https://www.geonames.org/"
        val qualifiedPeaks = atlas.values.filter { peak ->
            peak.category == "Mountain peaks" &&
                peak.sourcedOutline?.referenceSource?.let { it.startsWith(gnis) || it.startsWith(geoNames) } == true
        }
        assertEquals(23, qualifiedPeaks.count { it.sourcedOutline?.referenceSource.orEmpty().startsWith(gnis) })
        assertEquals(4, qualifiedPeaks.count { it.sourcedOutline?.referenceSource.orEmpty().startsWith(geoNames) })
        for (peak in qualifiedPeaks) {
            val id = peak.id
            assertEquals("Mountain peaks", peak.category)
            assertTrue(peak.hasRegionalRelief)
            val shapes = originals.getValue(id).getJSONArray("maps")
            peak.maps.forEachIndexed { i, shape ->
                val original = shapes.getJSONArray(i)
                assertEquals(original.optDouble(5, original.getDouble(0)).toFloat(), shape.anchor.x)
                assertEquals(original.optDouble(6, original.getDouble(1)).toFloat(), shape.anchor.y)
                assertTrue(shape.sectionContours && !shape.sectionIsFrame)
                assertEquals(3, shape.path.count { it == 'Z' })
                val marker = requireNotNull(shape.studyPoint)
                assertTrue(marker.x in shape.frame.x..(shape.frame.x + shape.frame.width))
                assertTrue(marker.y in shape.frame.y..(shape.frame.y + shape.frame.height))
            }
        }
        val hoverla = atlas.getValue("mountain-peaks-1159106019")
        assertEquals(2061, hoverla.elevationM)
        assertEquals("hoverla-carpathian-national-park", hoverla.knownElevationSource?.id)
        val marcy = atlas.getValue("mountain-peaks-1159106087")
        assertEquals(1629, marcy.elevationM)
        assertEquals("usgs-mt-marcy-1979", marcy.knownElevationSource?.id)
    }

    @Test fun waterfallOutlinesAndCoursesAreSourcedInBothProjectionsWithoutReplacingTheLegacyLocations() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val counts = mapOf(
            "waterfall-niagara" to (3 to 3),
            "waterfall-yosemite" to (1 to 0),
            "waterfall-victoria" to (6 to 0),
            "wonder-iguazu-falls" to (19 to 0),
        )
        assertEquals(setOf("waterfall-niagara", "waterfall-yosemite", "waterfall-victoria"),
            atlas.values.filter { it.category == "Waterfalls" }.map { it.id }.toSet())
        for ((id, count) in counts) {
            val feature = atlas.getValue(id)
            assertEquals("https://www.openstreetmap.org/copyright", feature.sourcedOutline?.source)
            assertEquals(2, feature.maps.size)
            for (shape in feature.maps) {
                assertTrue(shape.sourcedWaterfall)
                assertEquals(count.first, shape.path.count { it == 'M' })
                assertEquals(count.second, shape.path.count { it == 'Z' })
                assertNull("No synthetic marker at the centre of a waterfall", shape.studyPoint)
            }
        }
        val niagara = atlas.getValue("waterfall-niagara")
        assertEquals(listOf(300.2f, 792.9f), niagara.maps.map { it.anchor.x })
        assertEquals(listOf(121.1f, 121.1f), niagara.maps.map { it.anchor.y })
        assertTrue(niagara.hasRegionalRelief)
        for (id in listOf("waterfall-niagara", "waterfall-victoria", "wonder-iguazu-falls")) {
            assertTrue(atlas.getValue(id).maps.all { it.localWaterPath?.contains('Z') == true })
        }
        assertTrue(atlas.getValue("waterfall-yosemite").maps.all { it.localWaterPath == null })
        assertTrue(atlas.getValue("heritage-509").maps.all { it.path.isBlank() })
    }

    @Test fun coreVolcanoLessonsUseSourcedRimsOrTerrainWithoutMergingTheRainierPeak() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val rimCounts = mapOf("volcano-211020" to (1 to 1), "volcano-332010" to (3 to 1), "volcano-321050" to (1 to 0))
        for ((id, count) in rimCounts) {
            val volcano = atlas.getValue(id)
            assertEquals("Volcanoes", volcano.category)
            assertTrue(volcano.maps.all { it.sourcedVolcanicRim && it.requiresOsmAttribution })
            assertTrue(volcano.maps.all { it.path.count { it == 'M' } == count.first })
            assertTrue(volcano.maps.all { it.path.count { it == 'Z' } == count.second })
            assertTrue(volcano.maps.all { !it.sectionIsFrame && it.studyPoint == null })
        }
        val rainier = atlas.getValue("volcano-321030")
        assertEquals("Volcanoes", rainier.category)
        assertTrue(rainier.maps.all { it.sourcedTopographicContours && !it.sectionIsFrame && it.path.count { c -> c == 'Z' } == 3 })
        assertEquals("Mountain peaks", atlas.getValue("mountain-peaks-1159106339").category)
        assertNotEquals(rainier.id, atlas.getValue("mountain-peaks-1159106339").id)
    }

    @Test fun emitActualPackagedAtlasCoverageWithoutCountingLocalDataAsAWorldOutline() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val features = app.geography.load().features.distinctBy { it.id }
        assertTrue(features.isNotEmpty())
        val generateLedger = InstrumentationRegistry.getArguments().getString("atlasCoverageInventory") == "true"
        val ledger = if (generateLedger) StringBuilder(
            "id\tcategory\tname\treferenceOnly\tworldSegments\tpacificSegments\tlocalSegments\ttriage\tsource\n"
        ) else null
        for ((category, rows) in features.groupBy { it.category }.toSortedMap()) {
            val both = rows.count { feature -> feature.maps.size == 2 && feature.maps.all { it.path.isNotBlank() } }
            val local = rows.count { feature ->
                feature.maps.none { it.path.isNotBlank() } && feature.fieldSection?.maps?.any { it.path.isNotBlank() } == true
            }
            val points = rows.count { feature ->
                feature.maps.none { it.path.isNotBlank() } && feature.fieldSection?.maps?.none { it.path.isNotBlank() } != false
            }
            val oneChart = rows.size - both - local - points
            Log.i("AtlasCoverage", "category=$category total=${rows.size} both=$both oneChart=$oneChart " +
                "fieldOnly=$local pointOnly=$points referenceOnly=${rows.count { it.catalogOnly }}")
            assertTrue("Every runtime row belongs to one coverage class", oneChart >= 0)
            if (ledger == null) continue
            for (feature in rows.sortedBy { it.id }) {
                val worldPath = feature.maps.getOrNull(0)?.path.orEmpty()
                val world = worldPath.count { it == 'L' }
                val pacificPath = feature.maps.getOrNull(1)?.path.orEmpty()
                val pacific = pacificPath.count { it == 'L' }
                val field = feature.fieldSection?.maps?.maxOfOrNull { map -> map.path.count { it == 'L' } } ?: 0
                // Conservative review flags, not a claim about visual quality or required vertex counts.
                val coarseThreshold = if (category in setOf("Rivers", "Straits and channels")) 8 else 12
                val hasField = feature.fieldSection?.maps?.any { it.path.isNotBlank() } == true
                val triage = when {
                    worldPath.isBlank() && pacificPath.isBlank() && !hasField -> "missing-place-geometry"
                    worldPath.isBlank() && pacificPath.isBlank() -> "local-only-review"
                    worldPath.isBlank() || pacificPath.isBlank() -> "one-chart-review"
                    feature.sourcedOutline != null -> "sourced-outline-visual-review"
                    minOf(world, pacific) < coarseThreshold ->
                        "possible-coarse-outline-review"
                    else -> "existing-outline-visual-review"
                }
                ledger.append(listOf(feature.id, category, feature.name, feature.catalogOnly, world, pacific,
                    field, triage, feature.sourcedOutline?.source ?: feature.coordinateSource.orEmpty())
                    .joinToString("\t") { it.toString().replace(Regex("[\t\r\n]"), " ") }).append('\n')
            }
        }
        if (ledger != null) {
            assumeTrueQa(app)
            java.io.File(app.cacheDir, "atlas-2d-coverage.tsv").writeText(ledger.toString(), Charsets.UTF_8)
        }
    }

    private fun assumeTrueQa(app: AtlasApplication) {
        org.junit.Assume.assumeTrue(app.packageName.endsWith(".releaseqa"))
    }

    @Test fun baalbekVisitsShareTheMappedSanctuaryAndKeepTheirOriginalRoutes() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val place = atlas.getValue("place-baalbek")
        val heritage = atlas.getValue("heritage-294")
        val original = JSONArray(app.assets.open("places-to-visit.json").bufferedReader().use { it.readText() })
        val pin = (0 until original.length()).map(original::getJSONObject)
            .single { it.optString("focus") == "baalbek" }.getJSONArray("maps")
        assertEquals(place.maps.map { it.path }, heritage.maps.map { it.path })
        assertEquals("Mapped sanctuary outline", place.sourcedOutline?.label)
        assertEquals("https://whc.unesco.org/en/list/294/maps/", place.sourcedOutline?.referenceSource)
        assertTrue(place.sourcedOutline?.note.orEmpty().contains("Mercury"))
        assertTrue(place.sourcedOutline?.note.orEmpty().contains("Not the official UNESCO boundary"))
        for (feature in listOf(place, heritage)) {
            assertEquals(2, feature.maps.size)
            assertTrue(feature.maps.all {
                it.requiresOsmAttribution && it.sourcedProtectedArea && it.path.count { c -> c == 'Z' } == 1 &&
                    it.path.count { c -> c == 'L' } >= 45
            })
        }
        place.maps.forEachIndexed { index, map ->
            assertEquals(pin.getJSONArray(index).getDouble(0).toFloat(), map.anchor.x)
            assertEquals(pin.getJSONArray(index).getDouble(1).toFloat(), map.anchor.y)
        }
    }

    @Test fun machuPicchuCitadelKeepsItsPinAndIsNotTheWiderHistoricSanctuary() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val citadel = atlas.getValue("wonder-machu-picchu")
        val sanctuary = atlas.getValue("heritage-274")
        val raw = JSONArray(app.assets.open("wonders.json").bufferedReader().use { it.readText() })
        val original = (0 until raw.length()).map(raw::getJSONObject)
            .single { it.getString("id") == citadel.id }.getJSONArray("maps")
        assertEquals("Mapped citadel outline", citadel.sourcedOutline?.label)
        assertEquals("https://whc.unesco.org/en/list/274/maps/", citadel.sourcedOutline?.referenceSource)
        assertEquals(2, citadel.maps.size)
        assertNotEquals(citadel.maps.map { it.path }, sanctuary.maps.map { it.path })
        citadel.maps.forEachIndexed { index, map ->
            val pin = original.getJSONArray(index)
            assertEquals(pin.getDouble(0).toFloat(), map.anchor.x)
            assertEquals(pin.getDouble(1).toFloat(), map.anchor.y)
            assertTrue(map.requiresOsmAttribution && map.sourcedArchaeologicalSite &&
                map.path.count { it == 'Z' } == 1 && map.path.count { it == 'L' } >= 95)
        }
    }

    @Test fun naturalWonderMapsReuseSourcedGeometryWithoutChangingTheVisitIds() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val raw = JSONArray(app.assets.open("wonders.json").bufferedReader().use { it.readText() })
        val original = (0 until raw.length()).associate { i -> raw.getJSONObject(i).let { it.getString("id") to it } }
        for (id in listOf("wonder-table-mountain", "wonder-komodo")) {
            val feature = atlas.getValue(id)
            assertEquals("Wonders", feature.category)
            assertEquals(2, feature.maps.size)
            assertTrue("The existing offline terrain entry must survive", feature.hasRegionalRelief)
            val previous = original.getValue(id).getJSONArray("maps")
            for ((index, map) in feature.maps.withIndex()) {
                val previousMap = previous.getJSONArray(index)
                assertEquals(previousMap.getDouble(0).toFloat(), map.anchor.x)
                assertEquals(previousMap.getDouble(1).toFloat(), map.anchor.y)
                assertTrue(map.path.startsWith("M") && map.path.endsWith("Z"))
            }
        }
        val table = atlas.getValue("wonder-table-mountain")
        assertTrue(table.sourcedOutline?.label.orEmpty().contains("750, 875, 1,000 m"))
        assertTrue(table.maps.all { it.sourcedTopographicContours && it.studyPoint != null && it.path.count { c -> c == 'Z' } == 3 })
        val park = atlas.getValue("heritage-609")
        val wonder = atlas.getValue("wonder-komodo")
        assertTrue(wonder.maps.all { it.sourcedProtectedArea && it.requiresOsmAttribution })
        assertEquals(park.maps.map { it.path }, wonder.maps.map { it.path })
    }

    @Test fun englishHeritageShowsOnlyVerifiedCoreAreasWithTheirOwnAttribution() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val original = JSONObject(app.assets.open("world-heritage.json").bufferedReader().use { it.readText() })
            .getJSONArray("features")
        val legacy = (0 until original.length()).associate { i ->
            original.getJSONObject(i).let { it.getString("id") to it.getJSONArray("maps") }
        }
        val confirmed = listOf(370, 371, 425, 488, 496, 426, 795, 373, 1028, 1030, 1084, 428, 1303, 422, 1594)
        for (id in confirmed) {
            val feature = atlas.getValue("heritage-$id")
            assertEquals("World Heritage", feature.category)
            assertEquals("Mapped heritage core area", feature.sourcedOutline?.label)
            val credit = feature.sourcedOutline?.credit.orEmpty()
            assertTrue("Both named sources must retain attribution",
                "Historic England" in credit && "Ordnance Survey" in credit)
            assertTrue(feature.sourcedOutline?.note.orEmpty().contains("not the buffer zone"))
            assertEquals(2, feature.maps.size)
            for ((index, map) in feature.maps.withIndex()) {
                val originalMap = legacy.getValue(feature.id).getJSONArray(index)
                assertEquals(originalMap.optDouble(5, originalMap.getDouble(0)).toFloat(), map.anchor.x)
                assertEquals(originalMap.optDouble(6, originalMap.getDouble(1)).toFloat(), map.anchor.y)
                assertTrue(map.path.startsWith("M") && map.path.endsWith("Z"))
                assertFalse("The government-licensed property shapes are not OSM", map.requiresOsmAttribution)
            }
        }
        for (id in listOf(372, 430, 1029, 1215)) {
            assertTrue("Unqualified geography stays a reference", atlas.getValue("heritage-$id").maps.all { it.path.isBlank() })
        }
    }

    @Test fun validatedHeritageAreasKeepTheirStableReferencesAndShowLicensedOutlines() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val atlas = app.geography.load().features.associateBy { it.id }
        val ids = listOf(
            28, 64, 76, 120, 147, 156, 303, 308,
            150, 153, 159, 195, 274, 284, 333, 337, 355, 380, 419, 447,
            475, 548, 591, 609, 637, 638, 652, 682, 684, 692, 711, 718, 721, 814,
            151, 225, 259,
            8, 24, 25, 39, 63, 71, 100, 111, 136,
            137, 196, 227, 256, 260, 340, 407, 410, 421,
            967, 1013, 1017, 1094, 1138, 1174, 1252, 1258, 1290,
            1410, 1505, 1513, 1526, 1604, 1611, 1653, 1697, 1751,
        )
        val orig = JSONObject(app.assets.open("world-heritage.json").bufferedReader().use { it.readText() })
            .getJSONArray("features")
        val legacy = (0 until orig.length()).associate { i -> orig.getJSONObject(i).let { it.getString("id") to it } }
        for (id in ids) {
            val feature = atlas.getValue("heritage-$id")
            assertEquals("World Heritage", feature.category)
            assertTrue(feature.sourcedOutline?.note.orEmpty().contains("not a surveyed or official UNESCO"))
            assertEquals("https://www.openstreetmap.org/copyright", feature.sourcedOutline?.source)
            val previous = legacy.getValue(feature.id).getJSONArray("maps")
            feature.maps.forEachIndexed { i, shape ->
                val map = previous.getJSONArray(i)
                assertEquals(map.optDouble(5, map.getDouble(0)).toFloat(), shape.anchor.x)
                assertEquals(map.optDouble(6, map.getDouble(1)).toFloat(), shape.anchor.y)
                assertTrue(shape.sourcedProtectedArea && shape.requiresOsmAttribution)
                assertTrue(shape.path.startsWith("M") && shape.path.endsWith("Z"))
            }
        }
        for (id in listOf(9, 289, 369, 452, 608, 719, 998, 1299, 1406, 1742)) {
            assertTrue(atlas.getValue("heritage-$id").maps.all { it.path.isBlank() })
        }
        val brazil = atlas.getValue("heritage-355")
        val argentina = atlas.getValue("heritage-303")
        assertNotEquals(brazil.maps.first().path, argentina.maps.first().path)
        assertNotEquals(brazil.maps.first().anchor, argentina.maps.first().anchor)
    }
}