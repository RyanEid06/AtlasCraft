package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AtlasFeatureLayerTest {
    @Test
    fun fullWorldIsClearAndDetailPrefersSelectFeaturedPins() {
        val nile = AtlasFeatureMarker("a", "Nile", "Rivers", MapPoint(105f, 80f), featured = true)
        val other = AtlasFeatureMarker("b", "Other", "Rivers", MapPoint(106f, 80f))
        val far = AtlasFeatureMarker("c", "Far", "Volcanoes", MapPoint(545f, 80f))
        val pins = listOf(nile, other, far)
        assertEquals(emptyList<AtlasFeatureMarker>(),
            visibleAtlasMarkers(pins, MapFrame(0f, 0f, 960f, 520f), 960f, 390, 44f))
        assertEquals(listOf(nile),
            visibleAtlasMarkers(pins, MapFrame(100f, 75f, 110f, 90f), 960f, 390, 44f))
    }

    @Test
    fun referencePinsWaitForCloserZoomThanFeaturedVolcanoes() {
        val feature = AtlasFeatureMarker("volcano-332010", "Kīlauea", "Volcanoes", MapPoint(108f, 88f), featured = true)
        val reference = AtlasFeatureMarker("volcano-332020", "Mauna Loa", "Volcanoes", MapPoint(125f, 92f), catalogOnly = true)
        val markers = listOf(feature, reference)
        assertEquals(listOf(feature), visibleAtlasMarkers(markers, MapFrame(90f, 70f, 160f, 90f), 960f, 390, 36f))
        assertEquals(markers, visibleAtlasMarkers(markers, MapFrame(90f, 70f, 112f, 90f), 960f, 390, 36f))
    }

    @Test
    fun zoomIndexKeepsExactVisibilityOrderAndHitCandidatesAcrossMapGestures() {
        val categories = listOf("Volcanoes", "Rivers", "World Heritage", "Wonders", "Mountain peaks")
        val markers = (0 until 750).map { i ->
            AtlasFeatureMarker("p$i", "Pin $i", categories[i % categories.size],
                MapPoint((10 + (i * 13) % 940).toFloat(), (10 + (i * 7) % 490).toFloat()),
                featured = i % 19 == 0, catalogOnly = i % 3 == 0)
        }
        val index = AtlasMarkerIndex(markers)
        for (zoom in listOf(1f, 2.19f, 2.2f, 3.49f, 3.5f, 5.99f, 6f, 7.99f, 8f, 8.99f, 9f, 12f, 2.8f)) {
            for (x in listOf(-12f, 30f, 260f, 610f)) {
                val frame = MapFrame(x, 42f, 960f / zoom, 520f / zoom)
                assertEquals(visibleAtlasMarkers(markers, frame, 960f, 640, 54f),
                    index.visible(frame, 960f, 640, 54f))
            }
        }
    }
}
