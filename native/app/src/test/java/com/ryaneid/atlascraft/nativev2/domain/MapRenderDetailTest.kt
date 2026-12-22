package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MapRenderDetailTest {
    @Test fun visibleCountrySelectionDoesNotNeedAnExtraRing() {
        assertFalse(drawsCountryHintRing(correctAnswer = false, visibleMinorAxisDp = 42f))
        assertFalse(drawsCountryHintRing(correctAnswer = false, visibleMinorAxisDp = 12f))
        assertTrue(drawsCountryHintRing(correctAnswer = false, visibleMinorAxisDp = 4f))
        assertTrue(drawsCountryHintRing(correctAnswer = false, visibleMinorAxisDp = null))
        assertTrue(drawsCountryHintRing(correctAnswer = true, visibleMinorAxisDp = 42f))
    }

    @Test fun mappedStudyTrailIsOnlyShownInItsFocusedField() {
        val shape = GeographyShape(MapPoint(1f,1f), MapFrame(0f,0f,2f,2f), "M0,0L1,1",
            sectionIsFrame = true, studyPoint = MapPoint(1f,1f), localTrailPath = "M0,1L1,1M1.1,1L2,1")
        assertTrue(shape.usesLocalMappedTrail(true))
        assertFalse(shape.usesLocalMappedTrail(false))
        assertFalse(shape.copy(localTrailPath = null).usesLocalMappedTrail(true))
        assertFalse(shape.copy(localTrailPath = " ").usesLocalMappedTrail(true))
        assertFalse(shape.copy(sectionIsFrame = false).usesLocalMappedTrail(true))
    }

    @Test fun sourceBorderOnlyReplacesTheGeneralizedBaseInItsLocalField() {
        val shape = GeographyShape(MapPoint(1f,1f), MapFrame(0f,0f,2f,2f), "M0,0L1,1",
            sectionIsFrame = true, studyPoint = MapPoint(1f,1f), localBorderPath = "M0,1L2,1")
        assertTrue(shape.usesLocalSourceBorder(true))
        assertFalse(shape.usesLocalSourceBorder(false))
        assertFalse(shape.copy(localBorderPath = null).usesLocalSourceBorder(true))
        assertFalse(shape.copy(localBorderPath = " ").usesLocalSourceBorder(true))
        assertFalse(shape.copy(sectionIsFrame = false).usesLocalSourceBorder(true))
    }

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
