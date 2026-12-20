package com.ryaneid.atlascraft.nativev2

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.MapCatalog
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapReferenceTest {
    @Test
    fun bothProjectionsSelectEveryReferenceCountry() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val geometry = MapCatalog(instrumentation.targetContext.assets).load()
        val fixture = instrumentation.context.assets.open("reference-hit-fixtures.json")
            .bufferedReader().use { JSONArray(it.readText()) }
        val scenes = listOf(geometry.world, geometry.pacific)
        val expectedDots = listOf(47, 11)
        val expectedBackdrop = listOf(45, 228)
        scenes.forEachIndexed { index, scene ->
            val ids = scene.countries.map { it.code }.toSet()
            val targets = fixture.getJSONArray(index)
            assertEquals(ids.size, targets.length())
            assertEquals(expectedDots[index], scene.countries.count { it.hasDot })
            assertEquals(expectedBackdrop[index], scene.context.size)
            assertTrue(scene.countries.single { it.code == "TV" }.needsRing)
            assertNotNull(scene.countries.single { it.code == "TV" }.polygon)
            val solomonIslands = scene.countries.single { it.code == "SB" }
            assertTrue(solomonIslands.area >= 15f && solomonIslands.hasDot)
            assertEquals("SB", scene.hit(solomonIslands.anchor, 0.04f, ids))
            for (position in 0 until targets.length()) {
                val row = targets.getJSONArray(position)
                val code = row.getString(0)
                val point = MapPoint(row.getDouble(1).toFloat(), row.getDouble(2).toFloat())
                assertEquals("Projection $index at $point", code, scene.hit(point, 0.04f, ids))
            }
        }
        val oceania = setOf("r:Oceania|Polynesia", "r:Oceania|Melanesia")
        val mainlandAlaska = MapPoint(114.46f, 60f)
        assertTrue(geometry.frame(setOf("c:North America")).encloses(mainlandAlaska))
        assertTrue(geometry.frame(setOf("r:North America|Northern America")).encloses(mainlandAlaska))
        val antarcticInterior = MapPoint(500f, 512.7f)
        assertTrue(geometry.frame(emptySet()).encloses(antarcticInterior))
        assertTrue(geometry.world.context.last().contains(antarcticInterior))
        assertNull(geometry.world.hit(antarcticInterior, 0.04f, geometry.world.countries.map { it.code }.toSet()))
        assertTrue(geometry.usesPacific(oceania))
        assertFalse(geometry.usesPacific(oceania + "c:Asia"))
        assertEquals(geometry.frames.getValue(""), geometry.frame(oceania + "c:Asia"))
        assertEquals(geometry.frames.getValue("r:Oceania|Polynesia"), geometry.frame(setOf("r:Oceania|Polynesia")))
    }
}
