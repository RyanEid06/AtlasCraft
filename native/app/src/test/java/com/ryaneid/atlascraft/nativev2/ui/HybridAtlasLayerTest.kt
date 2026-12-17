package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.MapScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridAtlasLayerTest {
    private val worldFrame = MapFrame(0f, 0f, 1000f, 500f)
    private val pacificFrame = MapFrame(300f, 200f, 100f, 100f)
    private val testScene = MapScene(emptyList(), emptyList())
    private val geometry = AtlasGeometry(testScene, testScene, mapOf(
        "" to worldFrame, "r:Asia|West Asia" to MapFrame(40f, 60f, 70f, 60f),
        "r:Oceania|Polynesia" to pacificFrame,
    ))

    private fun feature(id: String, category: String, worldX: Float, pacificX: Float = worldX,
        collection: String? = null): GeographyFeature {
        val shape = { x: Float, y: Float -> GeographyShape(MapPoint(x, y), MapFrame(x - 2, y - 2, 4f, 4f), "") }
        return GeographyFeature(id, id, category, null, null, null,
            listOf(shape(worldX, 80f), shape(pacificX, 230f)), collection = collection)
    }

    @Test fun explicitLayersAndCollectionsUseActualReferences() {
        val island = feature("island", "Islands", 60f, collection = "Featured islands")
        assertTrue(atlasLayerMatches(island, "Islands"))
        assertTrue(atlasLayerMatches(island, "Featured islands"))
        assertTrue(atlasLayerMatches(island, null))
        assertFalse(atlasLayerMatches(island, "Countries"))
        assertFalse(atlasLayerMatches(island, "Rivers"))
    }

    @Test fun regionUsesTheSameProjectionAsTheMap() {
        val island = feature("island", "Islands", 60f, 340f)
        val other = feature("other", "Islands", 150f, 450f)
        val both = listOf(island, other)
        assertEquals(listOf(island), both.filter { atlasFeatureInScope(it, geometry, "r:Asia|West Asia") })
        assertEquals(listOf(island), both.filter { atlasFeatureInScope(it, geometry, "r:Oceania|Polynesia") })
        assertEquals(both, both.filter { atlasFeatureInScope(it, geometry, "") })
    }
}
