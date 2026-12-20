package com.ryaneid.atlascraft.nativev2

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.CapitalAttempt
import com.ryaneid.atlascraft.nativev2.data.ProgressDisclosure
import com.ryaneid.atlascraft.nativev2.data.ProgressExport
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressExportInstrumentationTest {
    @Test fun exportsOnlyDisclosedFieldsAndDoesNotMutateRoom() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val instant = 1_797_721_234_567L
            database.learning().introduce(SkillIntroduction("country.LB.capital", instant))
            database.learning().record(CapitalAttempt("private-row-id", "country.LB.capital", "=2+2", "Beirut", true, instant))
            database.practice().save(SavedPracticeSet("private-set-id", "personal-name-in-set", "FIND_COUNTRY", "[]", 10, instant))
            var nameReads = 0
            val exporter = ProgressExport(database, context.assets, context.cacheDir) {
                nameReads++
                "personal-display-name"
            }
            val before = exporter.counts()
            val entries = entries(ByteArrayOutputStream().apply { exporter.write(ProgressDisclosure()) { this } }.toByteArray())
            val raw = entries.getValue("manifest.json")
            val manifest = JSONObject(raw)
            assertEquals("atlas-progress-v1", manifest.getString("format"))
            assertFalse(manifest.getBoolean("restore_compatible"))
            assertEquals(0, nameReads)
            assertEquals(1, before.attempts)
            assertEquals(1, before.facts)
            assertEquals(1, before.sets)
            listOf("Beirut", "=2+2", "private-row-id", "private-set-id", "personal-display-name", "personal-name-in-set").forEach { token ->
                assertTrue(entries.values.none { token in it })
            }
            assertTrue(manifest.getJSONObject("tables").getJSONObject("attempts").getJSONArray("rows")
                .getJSONObject(0).isNull("answered_at_utc"))
            val opted = entries(ByteArrayOutputStream().apply {
                exporter.write(ProgressDisclosure(displayName = true, exactTimestamps = true, answerText = true,
                    setLabels = true)) { this }
            }.toByteArray())
            assertTrue("personal-display-name" in opted.getValue("manifest.json"))
            assertTrue("'=2+2" in opted.getValue("attempts.csv"))
            assertEquals("=2+2", JSONObject(opted.getValue("manifest.json")).getJSONObject("tables")
                .getJSONObject("attempts").getJSONArray("rows").getJSONObject(0).getString("submitted"))
            assertEquals(1, nameReads)
            assertEquals(before, exporter.counts())
        } finally {
            database.close()
        }
    }

    private fun entries(bytes: ByteArray): Map<String, String> =
        ZipInputStream(bytes.inputStream()).use { zip ->
            buildMap {
                while (true) {
                    val entry = zip.nextEntry ?: break
                    put(entry.name, zip.readBytes().toString(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
        }
}
