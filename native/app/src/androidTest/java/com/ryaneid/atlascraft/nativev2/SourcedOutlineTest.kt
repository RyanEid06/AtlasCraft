package com.ryaneid.atlascraft.nativev2

import androidx.test.ext.junit.runners.AndroidJUnit4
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
}