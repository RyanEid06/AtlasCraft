package com.ryaneid.atlascraft.nativev2

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.CapitalAttempt
import com.ryaneid.atlascraft.nativev2.data.CountryCatalog
import com.ryaneid.atlascraft.nativev2.data.GeographyCatalog
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FoundationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun catalogIsBundledAndUsesReferenceRoster() {
        val countries = CountryCatalog(context.assets).load()
        assertEquals(197, countries.map { it.code }.toSet().size)
        assertEquals(22, countries.map { it.continent to it.subregion }.toSet().size)
        assertTrue(countries.all { it.capital.isNotBlank() })
        assertEquals("Taipei", countries.single { it.code == "TW" }.capital)
        assertEquals("Pristina", countries.single { it.code == "XK" }.capital)
    }

    @Test
    fun geographyStatisticsMatchTheCatalogAndBothMapProjectionsAreBundled() {
        val data = GeographyCatalog(context.assets).load()
        val catalog = CountryCatalog(context.assets).load()
        assertEquals(2023, data.year)
        assertEquals(catalog.map { it.code }.toSet(), data.countries.keys)
        assertEquals(195, data.countries.values.count { it.population != null })
        assertEquals(194, data.countries.values.count { it.landKm2 != null })
        assertTrue(data.countries.getValue("LB").neighbors.contains("SY"))
        assertTrue(data.countries.getValue("SY").neighbors.contains("LB"))
        assertTrue(data.territories.getValue("LB").officialLanguages.contains("ar"))
        assertTrue(data.territories.getValue("LB").currencies.contains("LBP"))
        assertTrue(data.territories.getValue("LB").zones.contains("Asia/Beirut"))
        assertEquals(data.features.size, data.features.map { it.id }.distinct().size)
        assertTrue(data.features.all { item ->
            item.maps.size == 2 && item.maps.all { shape -> shape.anchor.x.isFinite() && shape.anchor.y.isFinite() }
        })
        assertTrue(data.features.any { it.name == "Mount Everest" && it.elevationM == 8848 })
        assertTrue(data.features.any { it.name == "Pacific Ocean" && it.maps.all { map -> map.path.isNotBlank() } })
        assertTrue(data.features.any { it.name == "Nile" && it.category == "Rivers" && it.maps.all { map -> map.path.isNotBlank() } })
        val antarctica = data.features.single { it.name == "Antarctica" }
        assertEquals("Polar regions", antarctica.category)
        assertTrue(antarctica.maps.all { it.path.isNotBlank() })
    }

    @Test
    fun reopeningRoomPreservesProgressAndIgnoresDuplicateAttempts() = runBlocking {
        val name = "foundation-test-${UUID.randomUUID()}.db"
        val skill = "country.LB.capital"
        val attempt = CapitalAttempt("answer", skill, "Beirut", "Beirut", true, 123)
        try {
            withDatabase(name) { db ->
                db.learning().introduce(SkillIntroduction(skill, 1))
                db.learning().record(attempt)
                db.learning().record(attempt)
            }
            withDatabase(name) { db ->
                assertEquals(listOf(skill), db.learning().introductions().first())
                assertEquals(AttemptTotals(total = 1, correct = 1), db.learning().totals().first())
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    private suspend fun withDatabase(name: String, operation: suspend (AtlasDatabase) -> Unit) {
        val database = Room.databaseBuilder(context, AtlasDatabase::class.java, name).build()
        try {
            operation(database)
        } finally {
            database.close()
        }
    }
}
