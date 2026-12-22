package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldSectionContourTest {
    @Test fun onlyLocalMeasuredContoursHaveBothSummitAndFrameWithoutIce() {
        val summit = MapPoint(1f, 1f)
        val shape = GeographyShape(summit, MapFrame(0f, 0f, 2f, 2f), "M0,0L1,1Z")
        assertFalse(shape.copy(sectionIsFrame = true).sectionContours)
        assertFalse(shape.copy(studyPoint = summit).sectionContours)
        assertFalse(shape.copy(sectionIsFrame = true, studyPoint = summit, historicalIce = true).sectionContours)
        assertTrue(shape.copy(sectionIsFrame = true, studyPoint = summit).sectionContours)
        val cliff = shape.copy(sectionIsFrame = true, studyPoint = summit, mappedCliff = true)
        assertFalse(cliff.sectionContours)
        assertTrue(cliff.localFieldOverlay)
        assertFalse(shape.copy(sectionIsFrame = true).localFieldOverlay)
    }

    @Test fun aMassifContourFrameDoesNotNeedAClaimedSummit() {
        val shape = GeographyShape(MapPoint(1f, 1f), MapFrame(0f, 0f, 2f, 2f), "M0,0L1,1")
        val massif = shape.copy(sectionIsFrame = true, massifContours = true)
        assertTrue(massif.sectionContours)
        assertTrue(massif.localFieldOverlay)
        assertTrue(massif.studyPoint == null)
        assertFalse(massif.copy(sectionIsFrame = false).sectionContours)
        assertFalse(massif.copy(historicalIce = true).sectionContours)
    }
}
