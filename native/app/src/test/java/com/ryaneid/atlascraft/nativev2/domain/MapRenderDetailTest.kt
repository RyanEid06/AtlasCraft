package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MapRenderDetailTest {
    @Test fun picksOnlySubpixelDetailAndNeverSimplifiesDeepZoom() {
        assertEquals(0.25f, mapRenderTolerance(2.4f))
        assertEquals(0.12f, mapRenderTolerance(5f))
        assertEquals(0.07f, mapRenderTolerance(8f))
        assertEquals(0f, mapRenderTolerance(12f))
        assertEquals(0f, mapRenderTolerance(Float.NaN))
    }

    @Test fun removesCoastalNoiseButPreservesCornerOrderAndSmallIslands() {
        val ring = listOf(MapPoint(0f,0f), MapPoint(1f,0.04f), MapPoint(2f,0f),
            MapPoint(2f,2f), MapPoint(0f,2f))
        val visual = simplifiedRenderRing(ring, 0.12f)
        assertEquals(listOf(ring[0], ring[2], ring[3], ring[4]), visual)
        assertSame(ring, simplifiedRenderRing(ring, 0f))
        val island = listOf(MapPoint(0f,0f), MapPoint(0.02f,0f), MapPoint(0.02f,0.02f), MapPoint(0f,0.02f))
        assertSame(island, simplifiedRenderRing(island, 0.12f))
        val polygon = MapPolygon.fromReferencePath("M0,0L1,0.04L2,0L2,2L0,2Z")
        assertEquals(5, polygon.rings.single().size)
        assertTrue(!polygon.contains(MapPoint(1f,0.02f)))
    }
}
