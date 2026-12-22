package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.*
import org.junit.Test

class RiverMapTest {
    @Test fun selectsClosestRealSegmentNotAConnectingLine() {
        val features = listOf(
            RiverTrace("a", "M0,0L10,0 M20,0L30,0", MapPoint(0f, 0f)),
            RiverTrace("b", "M0,5L10,5", MapPoint(0f, 5f)),
        )
        assertEquals("a", hitRiver(features, MapPoint(8f, 0.8f), 4f))
        assertEquals("b", hitRiver(features, MapPoint(8f, 3f), 4f))
        assertNull(hitRiver(features, MapPoint(15f, 0f), 1f))
    }

    @Test fun atlasRoutesAppearOnlyAtReadableZoomUnlessLayerIsSelected() {
        assertFalse(showAtlasTraces(false, 850f, 1000f))
        assertFalse(showAtlasTraces(false, 400f, 1000f))
        assertTrue(showAtlasTraces(false, 350f, 1000f))
        assertTrue(showAtlasTraces(true, 1000f, 1000f))
    }

    @Test fun atlasCanSelectInsideAGeographicAreaAwayFromItsAnchor() {
        val lake = RiverTrace("lake", "M0,0L12,0L12,12L0,12Z", MapPoint(0f, 0f))
        assertEquals("lake", hitRiver(listOf(lake), MapPoint(6f, 6f), 0.5f))
        assertNull(hitRiver(listOf(lake), MapPoint(15f, 6f), 0.5f))
        assertNull(hitRiver(listOf(lake), MapPoint(6f, 6f), 0.5f, includeArea = false))
        assertEquals("lake", hitRiver(listOf(lake), MapPoint(-0.2f, 6f), 0.5f, includeArea = false))
    }
    @Test fun supportsMissingAndDegenerateGeometryWithoutInventingLines() {
        val features = listOf(
            RiverTrace("point", "", MapPoint(3f, 4f)),
            RiverTrace("repeat", "M-2.5,4L-2.5,4", MapPoint(-2.5f, 4f)),
        )
        assertEquals("point", hitRiver(features, MapPoint(3f, 4.2f), 1f))
        assertEquals("repeat", hitRiver(features, MapPoint(-2.5f, 4.3f), 1f))
        assertNull(hitRiver(features, MapPoint(0f, 4f), 1f))
    }
}
