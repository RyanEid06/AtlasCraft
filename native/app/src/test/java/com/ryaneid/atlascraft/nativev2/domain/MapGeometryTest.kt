package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapGeometryTest {
    @Test
    fun viewportCullKeepsTouchingOutlineAndOnlyRejectsDefinitelyOffscreenShapes() {
        val viewport = MapFrame(10f, 10f, 10f, 20f)
        assertTrue(viewport.overlaps(MapFrame(20f, 12f, 2f, 2f)))
        assertTrue(viewport.overlaps(MapFrame(20.2f, 12f, 2f, 2f), padding = 0.3f))
        assertFalse(viewport.overlaps(MapFrame(21f, 12f, 2f, 2f), padding = 0.3f))
        assertFalse(viewport.overlaps(MapFrame(16f, 31f, 2f, 2f), padding = 0.3f))
        assertTrue(viewport.overlaps(MapFrame(9f, 9f, 20f, 22f)))
    }

    @Test
    fun implicitCountrySetsUseTheirRegionWithoutChangingExplicitOrPhysicalScopes() {
        val countries = listOf(
            Country("FR", "France", "Paris", "Europe", "Western Europe", "", emptyList()),
            Country("ES", "Spain", "Madrid", "Europe", "Southern Europe", "", emptyList()),
            Country("LB", "Lebanon", "Beirut", "Asia", "Western Asia", "", emptyList()),
        )
        assertEquals(setOf("c:Europe"), practiceMapScope(emptySet(), countries, setOf("FR","ES")))
        assertEquals(emptySet<String>(), practiceMapScope(emptySet(), countries, setOf("FR","LB")))
        assertEquals(emptySet<String>(), practiceMapScope(emptySet(), countries, setOf("rivers-123")))
        assertEquals(setOf("r:Europe|Western Europe"), practiceMapScope(setOf("r:Europe|Western Europe"), countries, setOf("FR")))
    }


    @Test
    fun fittingKeepsCenterAndZoomKeepsPointerAnchor() {
        val source = MapFrame(-39.7f, -10.2f, 1079.3f, 472.7f)
        val fit = source.fit(4f / 3f)
        assertEquals(4f / 3f, fit.width / fit.height, 0.0001f)
        assertEquals(source.at(0.5f, 0.5f).x, fit.at(0.5f, 0.5f).x, 0.0001f)
        assertEquals(source.at(0.5f, 0.5f).y, fit.at(0.5f, 0.5f).y, 0.0001f)
        val zoom = fit.zoom(0.6f, 0.3f, 0.7f)
        assertEquals(fit.at(0.3f, 0.7f).x, zoom.at(0.3f, 0.7f).x, 0.0001f)
        assertEquals(fit.at(0.3f, 0.7f).y, zoom.at(0.3f, 0.7f).y, 0.0001f)
        assertEquals(6f, zoom.zoom(0.001f, 0.5f, 0.5f).width, 0f)
        assertEquals(2400f, zoom.zoom(100f, 0.5f, 0.5f).width, 0f)
        assertEquals(zoom.x - zoom.width * 0.25f, zoom.pan(0.25f, 0f).x, 0f)
    }

    @Test
    fun svgWindingExcludesHolesAndIncludesDisconnectedIslands() {
        val path = MapPolygon.fromReferencePath("M0,0L10,0L10,10L0,10ZM3,3L3,7L7,7L7,3ZM20,20L24,20L24,24L20,24Z")
        assertTrue(path.contains(MapPoint(1f, 1f)))
        assertFalse(path.contains(MapPoint(5f, 5f)))
        assertTrue(path.contains(MapPoint(21f, 22f)))
        assertFalse(path.contains(MapPoint(15f, 15f)))
    }

    @Test
    fun focusedSelectionIncludesDetachedIslandsAndDotTargets() {
        val polygon = MapPolygon.fromReferencePath("M4,4L10,4L10,8ZM60,50L64,50L64,54Z")
        val countries = listOf(
            MapCountry("AA", polygon, MapPoint(6f, 5f), 20f),
            MapCountry("BB", null, MapPoint(35f, 25f), 0f),
            MapCountry("CC", null, MapPoint(300f, 300f), 0f),
        )
        val scene = MapScene(countries, emptyList())
        assertNull(scene.focusedFrame(emptySet()))
        val frame = requireNotNull(scene.focusedFrame(setOf("AA", "BB")))
        assertTrue(frame.encloses(MapPoint(64f, 54f)))
        assertFalse(frame.encloses(MapPoint(300f, 300f)))
        val portrait = frame.fit(0.66f)
        val landscape = frame.fit(2.05f)
        for (viewport in listOf(portrait, landscape)) {
            val original = MapPoint(35f, 25f)
            val x = (original.x - viewport.x) / viewport.width
            val y = (original.y - viewport.y) / viewport.height
            assertEquals("BB", scene.hit(viewport.at(x, y), 1f, setOf("AA", "BB")))
        }
    }

    @Test
    fun explicitlyMarkedIslandsRetainRealAreaAndUseTheSharedHitPath() {
        val island = MapPolygon.fromReferencePath("M10,10L15,10L15,14L10,14Z")
        val original = MapCountry("SB", island, MapPoint(12f, 12f), 20f)
        val marked = original.copy(forceMarker = true)
        val near = MapPoint(9.9f, 12f)
        assertFalse(original.hasDot)
        assertTrue(marked.hasDot && marked.needsRing)
        assertEquals(20f, marked.area, 0f)
        assertNull(MapScene(listOf(original), emptyList()).hit(near, 3f, setOf("SB")))
        assertEquals("SB", MapScene(listOf(marked), emptyList()).hit(near, 3f, setOf("SB")))
    }

    @Test
    fun visibleNearbyMarkerPrecedesLandAndRespectsScope() {
        val land = MapPolygon.fromReferencePath("M0,0L20,0L20,20L0,20Z")
        val scene = MapScene(listOf(
            MapCountry("AA", land, MapPoint(7f, 7f), 400f),
            MapCountry("BB", null, MapPoint(8f, 8f), 0f),
            MapCountry("CC", null, MapPoint(8.5f, 8.5f), 0f),
        ), emptyList())
        assertEquals("CC", scene.hit(MapPoint(8.4f, 8.4f), 1f, setOf("AA", "BB", "CC")))
        assertEquals("AA", scene.hit(MapPoint(8f, 8f), 2f, setOf("AA")))
        assertNull(scene.hit(MapPoint(8f, 8f), 2f, emptySet()))
    }
}
