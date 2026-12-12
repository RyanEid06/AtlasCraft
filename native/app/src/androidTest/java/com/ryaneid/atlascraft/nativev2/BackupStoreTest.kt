package com.ryaneid.atlascraft.nativev2

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.BackupProfile
import com.ryaneid.atlascraft.nativev2.data.BackupStore
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupStoreTest {
    @Test
    fun exportsAndRestoresProgressAndRecoversPreferencesAfterAnInterruptedWrite() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        val targetName = "restore-journal-test-${UUID.randomUUID()}.db"
        var target = Room.databaseBuilder(context, AtlasDatabase::class.java, targetName).build()
        val original = BackupProfile(ProfilePreferences("Atlas QA", ThemeChoice.Dark, false, true, 5, 1080), 11L)
        var restored = BackupProfile(ProfilePreferences(), null)
        var interrupted = true
        try {
            val writer = BackupStore(source, { original }, {})
            val reader = BackupStore(target, { restored }) {
                if (interrupted) throw IOException("Simulated preferences interruption")
                restored = it
            }
            val set = SavedPracticeSet("test-set", "Europe capitals", PracticeMode.CAPITAL_MATCH.name, "[\"c:Europe\"]", 10, 100L)
            val learned = SkillIntroduction("country.LB.capital", 200L)
            source.practice().save(set)
            source.learning().introduce(learned)
            target.practice().save(set.copy(id = "old", name = "Old set"))
            val handoff = ByteArrayOutputStream().also { writer.export(it) }.toByteArray()
            val corrupt = JSONObject(handoff.toString(Charsets.UTF_8)).put("sha256", "invalid")
                .toString().toByteArray().inputStream()
            assertTrue(runCatching { reader.preview(corrupt) }.isFailure)
            val unsupported = JSONObject(handoff.toString(Charsets.UTF_8)).put("version", 3)
            assertTrue(runCatching { reader.preview(unsupported.toString().byteInputStream()) }.isFailure)
            assertTrue(runCatching { reader.preview(handoff.copyOf(handoff.size / 2).inputStream()) }.isFailure)
            val oversized = object : InputStream() {
                override fun read() = 0
                override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
                    bytes.fill(0, offset, offset + length)
                    return length
                }
            }
            assertEquals("Backup exceeds the supported size.",
                runCatching { reader.preview(oversized) }.exceptionOrNull()?.message)

            val duplicate = JSONObject(handoff.toString(Charsets.UTF_8))
            val payload = JSONObject(duplicate.getString("payload"))
            val sets = payload.getJSONObject("tables").getJSONObject("practice_set").getJSONArray("rows")
            sets.put(sets.getJSONArray(0))
            val updatedPayload = payload.toString()
            val checksum = MessageDigest.getInstance("SHA-256").digest(updatedPayload.toByteArray())
                .joinToString("") { "%02x".format(it) }
            duplicate.put("payload", updatedPayload).put("sha256", checksum)
            val duplicatePreview = reader.preview(duplicate.toString().byteInputStream())
            assertTrue(runCatching { reader.restore(duplicatePreview) }.isFailure)
            assertEquals("Old set", target.practice().sets().first().single().name)

            val review = reader.preview(handoff.inputStream())
            assertEquals(1, review.setCount)
            assertEquals(original, review.profile)
            assertFalse(reader.restore(review))
            assertEquals(listOf(set), target.practice().sets().first())
            assertEquals(listOf(learned.skillId), target.learning().introductions().first())
            assertEquals("Explorer", restored.profile.name)
            target.close()
            target = Room.databaseBuilder(context, AtlasDatabase::class.java, targetName).build()
            interrupted = false
            val reopened = BackupStore(target, { restored }, { restored = it })
            assertTrue(reopened.recover())
            assertEquals(original, restored)
            assertTrue(reopened.recover())
        } finally {
            target.close()
            context.deleteDatabase(targetName)
            source.close()
        }
        Unit
    }

    @Test
    fun roundTripsCompactBackupForThreeYearsOfPractice() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        val target = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        val profile = BackupProfile(ProfilePreferences(), null)
        try {
            val fixture = JSONArray().apply {
                repeat(32) { index ->
                    put(JSONObject().put("mode", PracticeMode.CAPITAL_MATCH.name)
                        .put("skill", "country.test-$index.capital")
                        .put("prompt", "Which capital serves the country shown in question $index?")
                        .put("answer", "AA").put("label", "Example City")
                        .put("choices", JSONArray((0..3).map { choice ->
                            JSONObject().put("value", "option-$choice").put("label", "Test capital $choice")
                        })))
                }
            }.toString()
            val days = 3 * 365
            source.runInTransaction {
                val db = source.openHelper.writableDatabase
                repeat(days) { day ->
                    db.execSQL(
                        """
                        INSERT INTO practice_session
                        (id,mode,scopeKeys,questions,total,position,correct,score,streak,bestStreak,elapsedMs,startedAt,endedAt)
                        VALUES (?, ?, '[]', ?, 32, 32, 24, 1500, 1, 5, 42000, ?, ?)
                        """.trimIndent(),
                        arrayOf("day-$day", PracticeMode.CAPITAL_MATCH.name, fixture, day * 86_400_000L, day * 86_400_000L + 42_000),
                    )
                }
            }
            val writer = BackupStore(source, { profile }, {})
            val reader = BackupStore(target, { profile }, {})
            val bytes = ByteArrayOutputStream().also { writer.export(it) }.toByteArray()
            assertEquals(2, JSONObject(bytes.toString(Charsets.UTF_8)).getInt("version"))
            val preview = reader.preview(bytes.inputStream())
            assertEquals(days, preview.roundCount)
            assertTrue(reader.restore(preview))
            assertEquals(days, target.practice().history().first().size)
        } finally {
            source.close()
            target.close()
        }
    }
}
