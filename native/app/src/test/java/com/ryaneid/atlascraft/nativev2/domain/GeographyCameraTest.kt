package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GeographyCameraTest {
    @Test fun interpolatesFittedScaleByRatioAndPreservesTheEndpoints() {
        val world = MapFrame(0f, 0f, 1000f, 500f)
        val target = MapFrame(700f, 310f, 40f, 20f)
        assertEquals(world, geographyCameraFrame(world, target, 0f))
        assertEquals(target, geographyCameraFrame(world, target, 1f))
        val middle = geographyCameraFrame(world, target, 0.5f)
        assertEquals(200f, middle.width, 0.01f)
        assertEquals(2f, middle.width / middle.height, 0.001f)
        assertEquals(610f, middle.at(0.5f, 0.5f).x, 0.01f)
        assertEquals(285f, middle.at(0.5f, 0.5f).y, 0.01f)
    }
}
