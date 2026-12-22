package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyFieldSection
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpeditionEntryTest {
    @Test fun measuredGridRangeKeepsItsOwnIdentityAndRequiresTheRightCategory() {
        val field = GeographyFieldSection("Whitney crest", "Measured section", "Measured", "USGS", "https://www.usgs.gov", "USGS", emptyList(), measuredGrid = true)
        val range = GeographyFeature("mountain-ranges-1159103951", "Sierra Nevada", "Mountain ranges", "North America", null, null, emptyList(), fieldSection = field)
        assertTrue(range.hasMeasuredGridField())
        assertNull(geographicExpedition(range.id))
        assertFalse(range.copy(category = "Mountain peaks").hasMeasuredGridField())
        assertFalse(range.copy(id = "mountain-peaks-1159106313").hasMeasuredGridField())
        assertFalse(range.copy(id = "mountain-ranges-../bad").hasMeasuredGridField())
        assertFalse(range.copy(fieldSection = field.copy(measuredGrid = false)).hasMeasuredGridField())
    }

    @Test fun measuredGridRequiresRegisteredPeakSection() {
        val newGrid = GeographyFieldSection("Hood", "1956 outlines", "Measured", "USGS", "https://www.usgs.gov", "USGS", emptyList(), measuredGrid = true)
        val hood = GeographyFeature("mountain-peaks-1159106287", "Mount Hood", "Mountain peaks", "North America", 3426, null, emptyList(), fieldSection = newGrid)
        assertTrue(hood.hasMeasuredGridField())
        assertFalse(hood.copy(fieldSection = null).hasMeasuredGridField())
        assertFalse(hood.copy(fieldSection = newGrid.copy(measuredGrid = false)).hasMeasuredGridField())
        assertFalse(hood.copy(category = "Volcanoes").hasMeasuredGridField())
        assertFalse(hood.copy(id = "volcano-322010").hasMeasuredGridField())
        assertFalse(hood.copy(id = "mountain-peaks-../bad").hasMeasuredGridField())
        assertFalse((null as GeographyFeature?).hasMeasuredGridField())
        assertNull(geographicExpedition(hood.id))
        assertNull(geographicExpedition("volcano-322010"))
    }

    @Test
    fun rainierMountainDoesNotReplaceItsVolcanoVisit() {
        val peak = geographicExpedition("mountain-peaks-1159106339")
        val volcano = geographicExpedition("volcano-321030")
        assertEquals("rainier-peak", peak?.key)
        assertEquals(true, peak?.localFieldOnly)
        assertEquals("rainier", volcano?.key)
        assertEquals(false, volcano?.localFieldOnly)
    }

    @Test
    fun kosciuszkoKeepsItsMainlandSummitRouteSeparateFromOceania() {
        val field = geographicExpedition("mountain-peaks-1159106753")
        assertEquals("kosciuszko", field?.key)
        assertEquals(true, field?.localFieldOnly)
        assertEquals("puncak-jaya", geographicExpedition("mountain-peaks-1159107539")?.key)
    }

    @Test
    fun puncakJayaKeepsTheExistingMountainIdForItsFieldLesson() {
        val field = geographicExpedition("mountain-peaks-1159107539")
        assertEquals("puncak-jaya", field?.key)
        assertEquals(true, field?.localFieldOnly)
        assertEquals("manaslu", geographicExpedition("mountain-peaks-manaslu")?.key)
    }

    @Test
    fun manasluHasASummitLessonWithoutRepointingEverestOrTheRange() {
        val manaslu = geographicExpedition("mountain-peaks-manaslu")
        assertEquals("manaslu", manaslu?.key)
        assertEquals(true, manaslu?.localFieldOnly)
        assertEquals("everest", geographicExpedition("mountain-peaks-1159105715")?.key)
        assertEquals("range", geographicExpedition("mountain-ranges-1159104307")?.key)
    }

    @Test
    fun mountElbrusHasASeparateMountainLesson() {
        val expedition = geographicExpedition("mountain-peaks-1159105953")
        assertEquals("elbrus", expedition?.key)
        assertEquals(true, expedition?.localFieldOnly)
        assertNull(geographicExpedition("volcano-214010"))
    }

    @Test
    fun aorakiHasItsOwnSummitRouteWithoutChangingTheRange() {
        assertEquals("aoraki-peak", geographicExpedition("mountain-peaks-1159107729")?.key)
        assertEquals("southern-alps", geographicExpedition("mountain-ranges-1159104623")?.key)
    }

    @Test fun absentUnreadableAndWrongFormatPackDoNotPassPreflight() {
        assertFalse(hasExpeditionPackHeader { throw FileNotFoundException() })
        assertFalse(hasExpeditionPackHeader {
            object : ByteArrayInputStream(byteArrayOf()) {
                override fun read(): Int = throw IOException("read failed")
            }
        })
        listOf("", "GDP", "PK\u0003\u0004", "gdpc").forEach { header ->
            assertFalse(hasExpeditionPackHeader { header.byteInputStream() })
        }
    }

    @Test fun packPreflightOnlyReadsMagicAndClosesStream() {
        var reads = 0
        var closed = false
        assertTrue(hasExpeditionPackHeader {
            object : ByteArrayInputStream("GDPC-not-a-full-pack".encodeToByteArray()) {
                override fun read(): Int {
                    reads++
                    return super.read()
                }
                override fun close() {
                    closed = true
                    super.close()
                }
            }
        })
        assertEquals(4, reads)
        assertTrue(closed)
    }

    @Test fun regionalIdsUseThePrivateRendererContractWithoutNormalization() {
        listOf("heritage-1", "heritage-28", "rivers-c703ffe1ee35", "a".repeat(90))
            .forEach { id -> assertTrue(id, isValidRegionalSiteId(id)) }
        listOf("", "a".repeat(91), "Heritage-1", " heritage-1", "heritage-1\n",
            "heritage_1", "heritage/1", "--site=heritage-1")
            .forEach { id -> assertFalse(id, isValidRegionalSiteId(id)) }
    }

    @Test fun unescoBaalbekUsesTheTempleInsteadOfGenericRelief() {
        assertEquals(ExpeditionDestination.Baalbek, geographicExpedition("heritage-294"))
        assertEquals(ExpeditionDestination.Baalbek, geographicExpedition("place-baalbek"))
        assertNull(geographicExpedition("heritage-295"))
    }

    @Test fun bothGreatWallIdsUseTheSameMutianyuExpedition() {
        assertEquals(ExpeditionDestination.GreatWall, geographicExpedition("wonder-great-wall"))
        assertEquals(ExpeditionDestination.GreatWall, geographicExpedition("heritage-438"))
    }

    @Test fun measuredRangesDoNotOverrideExistingIndividualAndHimalayasRoutes() {
        assertEquals("mont-blanc", geographicExpedition("mountain-ranges-1159104297")?.key)
        assertEquals("mont-blanc-peak", geographicExpedition("mountain-peaks-1159105949")?.key)
        assertTrue(ExpeditionDestination.MontBlancPeak.localFieldOnly)
        assertFalse(ExpeditionDestination.MontBlanc.localFieldOnly)
        assertEquals("aconcagua-range", geographicExpedition("mountain-ranges-1159104309")?.key)
        assertEquals("columbia-icefield", geographicExpedition("mountain-ranges-1159104311")?.key)
        assertEquals("high-atlas", geographicExpedition("mountain-ranges-1159103879")?.key)
        assertEquals("southern-alps", geographicExpedition("mountain-ranges-1159104623")?.key)
        assertEquals("ellsworth", geographicExpedition("mountain-ranges-1159104437")?.key)
        assertEquals("drakensberg", geographicExpedition("mountain-ranges-1159103881")?.key)
        assertEquals("broad-peak", geographicExpedition("mountain-peaks-broad-peak")?.key)
        assertNull(geographicExpedition("mountain-peaks-1159105271"))
        assertEquals("antarctica", geographicExpedition("polar-regions-1159320335")?.key)
        assertEquals(ExpeditionDestination.VinsonPeak, geographicExpedition("mountain-peaks-1159105413"))
        assertTrue(ExpeditionDestination.VinsonPeak.localFieldOnly)
        assertFalse(ExpeditionDestination.Ellsworth.localFieldOnly)
        assertEquals(ExpeditionDestination.AorakiPeak, geographicExpedition("mountain-peaks-1159107729"))
        assertTrue(ExpeditionDestination.AorakiPeak.localFieldOnly)
        assertFalse(ExpeditionDestination.SouthernAlps.localFieldOnly)
        assertNull(geographicExpedition("mountain-ranges-1159104189"))
        assertFalse(ExpeditionDestination.HighAtlas.localFieldOnly)
        assertEquals("aconcagua-peak", geographicExpedition("mountain-peaks-1159108719")?.key)
        assertTrue(ExpeditionDestination.AconcaguaPeak.localFieldOnly)
        assertTrue(ExpeditionDestination.BroadPeak.localFieldOnly)
        assertTrue(ExpeditionDestination.Kilimanjaro.localFieldOnly)
        assertEquals("kilimanjaro", geographicExpedition("mountain-peaks-1159105301")?.key)
        assertNull(geographicExpedition("heritage-403"))
        assertTrue(ExpeditionDestination.ToubkalPeak.localFieldOnly)
        assertEquals("toubkal-peak", geographicExpedition("mountain-peaks-1159105269")?.key)
        assertTrue(ExpeditionDestination.Denali.localFieldOnly)
        assertEquals("denali", geographicExpedition("mountain-peaks-1159106297")?.key)
        assertTrue(ExpeditionDestination.FujisanPeak.localFieldOnly)
        assertEquals("fujisan-peak", geographicExpedition("mountain-peaks-1159105623")?.key)
        assertNull(geographicExpedition("heritage-1418"))
        assertNull(geographicExpedition("volcano-283030"))
        assertFalse(ExpeditionDestination.AconcaguaRange.localFieldOnly)
        assertEquals("karakoram", geographicExpedition("mountain-ranges-1159104185")?.key)
        assertEquals("range", geographicExpedition("mountain-ranges-1159104307")?.key)
    }

    @Test fun mountStanleyHasItsOwnLocalSummitWithoutReplacingTheRange() {
        assertEquals("mount-stanley", geographicExpedition("mountain-peaks-1159105299")?.key)
        assertTrue(geographicExpedition("mountain-peaks-1159105299")?.localFieldOnly == true)
        assertNull(geographicExpedition("mountain-ranges-1730070733"))
        assertEquals("mount-kenya", geographicExpedition("mountain-peaks-1159105297")?.key)
    }

    @Test fun mountKenyaHasLocalSummitWithoutChangingKilimanjaro() {
        assertEquals("mount-kenya", geographicExpedition("mountain-peaks-1159105297")?.key)
        assertTrue(geographicExpedition("mountain-peaks-1159105297")?.localFieldOnly == true)
        assertEquals("kilimanjaro", geographicExpedition("mountain-peaks-1159105301")?.key)
    }

    @Test fun allAuthoredPlaceRoutesKeepTheirStableRendererKeys() {
        val keys = listOf("range", "everest", "nile", "dubai", "hagia", "baalbek", "london",
            "paris", "antarctica", "kilauea", "rainier", "great-wall", "karakoram", "mont-blanc", "aconcagua-range", "columbia-icefield", "high-atlas", "southern-alps", "ellsworth", "drakensberg", "broad-peak", "aconcagua-peak", "kilimanjaro", "fujisan-peak", "mont-blanc-peak", "denali", "toubkal-peak", "aoraki-peak", "vinson-peak", "elbrus", "manaslu", "puncak-jaya", "kosciuszko", "rainier-peak", "mount-kenya", "mount-stanley")
        assertEquals(keys, ExpeditionDestination.entries.map { it.key })
        ExpeditionDestination.entries.forEach { destination ->
            assertEquals(destination, geographicExpedition("place-${destination.key}"))
        }
        assertNull(geographicExpedition("place-regional"))
    }
}
