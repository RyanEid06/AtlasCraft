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
    fun importsSchemaSevenBackupWithoutGuessingTheOldQuestionMode() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        val profile = BackupProfile(ProfilePreferences(), null)
        try {
            val store = BackupStore(db, { profile }, {})
            db.openHelper.writableDatabase.execSQL(
                "INSERT INTO skill_review VALUES ('test',0,'country.LB.capital','INCORRECT',0,1,'Beirut','Rome',200,86400000,'TYPE_ALL_CAPITALS')")
            val output = ByteArrayOutputStream().also { store.export(it) }
            val envelope = JSONObject(output.toString(Charsets.UTF_8.name()))
            val payload = JSONObject(envelope.getString("payload")).apply {
                remove("exportedAt")
                remove("schema")
                val oldTables = getJSONObject("tables")
                oldTables.keys().asSequence().filter { it.startsWith("legacy_import_") }.toList().forEach(oldTables::remove)
            }
            val evidence = payload.getJSONObject("tables").getJSONObject("skill_review")
            assertEquals("questionMode", evidence.getJSONArray("fields").remove(10))
            evidence.getJSONArray("rows").getJSONArray(0).remove(10)
            val sessions = payload.getJSONObject("tables").getJSONObject("practice_session").getJSONArray("fields")
            assertEquals("puzzleWrongGuesses", sessions.remove(sessions.length() - 1))
            val legacy = payload.toString()
            val checksum = MessageDigest.getInstance("SHA-256").digest(legacy.toByteArray())
                .joinToString("") { "%02x".format(it) }
            envelope.put("payload", legacy).put("sha256", checksum)
            val preview = store.preview(envelope.toString().byteInputStream())
            assertEquals(null, preview.exportedAt)
            assertTrue(store.restore(preview))
            val row = db.practice().studyEvidence(10).first().single()
            assertEquals(null, row.questionMode)
            assertEquals("Rome", row.submitted)
            assertFalse(row.independentRecall)
        } finally {
            db.close()
        }
        Unit
    }

    @Test
    fun roundTripsCompactBackupForFiveYearsOfPractice() = runBlocking {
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
            val days = 5 * 365 + 1
            val attemptsPerDay = 12
            val sets = 64
            source.runInTransaction {
                val db = source.openHelper.writableDatabase
                repeat(sets) { number ->
                    db.execSQL("INSERT INTO practice_set VALUES (?, ?, 'CAPITAL_MATCH', '[]', 10, ?, 0)",
                        arrayOf<Any>("set-$number", "Study set $number", number))
                }
                repeat(days) { day ->
                    db.execSQL(
                        """
                        INSERT INTO practice_session
                        (id,mode,scopeKeys,questions,total,position,correct,score,streak,bestStreak,elapsedMs,startedAt,endedAt)
                        VALUES (?, ?, '[]', ?, 32, 32, 24, 1500, 1, 5, 42000, ?, ?)
                        """.trimIndent(),
                        arrayOf<Any>("day-$day", PracticeMode.CAPITAL_MATCH.name, fixture, day * 86_400_000L, day * 86_400_000L + 42_000),
                    )
                    repeat(attemptsPerDay) { position ->
                        val timestamp = day * 86_400_000L + (position + 1) * 1100
                        val correct = if ((day + position) % 4 == 0) 0 else 1
                        val submitted = if (correct == 1) "Example City" else "Different City"
                        db.execSQL("INSERT INTO practice_attempt VALUES (?,?,'LB','Capital of Lebanon','Example City',?,?,0,1000,?)",
                            arrayOf<Any>("day-$day", position, submitted, correct, timestamp))
                        db.execSQL("INSERT INTO skill_review VALUES (?,?,'country.LB.capital',?,0,?,'Example City',?,1000,?,'CAPITAL_MATCH')",
                            arrayOf<Any>("day-$day", position, if (correct == 1) "CORRECT" else "INCORRECT", day, submitted, timestamp))
                    }
                }
            }
            val writer = BackupStore(source, { profile }, {})
            val reader = BackupStore(target, { profile }, {})
            val bytes = ByteArrayOutputStream().also { writer.export(it) }.toByteArray()
            assertEquals(2, JSONObject(bytes.toString(Charsets.UTF_8)).getInt("version"))
            val preview = reader.preview(bytes.inputStream())
            assertEquals(days, preview.roundCount)
            assertEquals(sets, preview.setCount)
            assertEquals(10, preview.schema)
            assertEquals(days * attemptsPerDay, preview.attempts)
            assertTrue(reader.restore(preview))
            assertEquals(days, target.practice().history().first().size)
            assertEquals(days * attemptsPerDay, target.practice().totals().first().total)
            assertEquals(days * attemptsPerDay, target.practice().studyEvidence(25_000).first().size)
        } finally {
            source.close()
            target.close()
        }
    }
}
