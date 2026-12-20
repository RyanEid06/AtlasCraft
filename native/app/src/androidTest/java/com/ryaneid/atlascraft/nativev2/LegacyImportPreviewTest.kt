package com.ryaneid.atlascraft.nativev2

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.LegacyImportPreviewer
import com.ryaneid.atlascraft.nativev2.data.LegacyRowIssue
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyImportPreviewTest {
    @Test fun knownExportIsMappedWithoutWritingToItsSourceOrNativeRoom() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fixture = File.createTempFile("legacy-test-", ".sqlite", context.cacheDir)
        val date = "2026-12-19T10:30:00.000Z"
        try {
            SQLiteDatabase.openOrCreateDatabase(fixture, null).use { db ->
                schema.forEach { db.execSQL(it) }
                db.execSQL("INSERT INTO profiles VALUES (1,'private-name','compass','light',1,'$date','$date')")
                db.execSQL("INSERT INTO sessions VALUES ('s1','flags','flag_to_map','[]',10,3,70,3,1000,'$date')")
                db.execSQL("INSERT INTO attempts VALUES ('a1','s1','flags','flag_to_map','[]','422','Lebanon','Prompt','LB','LB',1,900,'$date')")
                db.execSQL("INSERT INTO attempts VALUES ('a2','unfinished','capitals','choice','[\"Asia\"]','422','Lebanon','Prompt','Beirut','Beirut',1,800,'$date')")
                db.execSQL("INSERT INTO attempts VALUES ('bad','s1','flags','unknown','[]','422','Lebanon','Prompt','','',0,800,'$date')")
                db.execSQL("INSERT INTO country_mastery VALUES ('422',2,2,2,2,2,2,1,'$date')")
                db.execSQL("INSERT INTO achievements VALUES ('historical-badge','$date')")
            }
            val original = fixture.readBytes()
            val reader = LegacyImportPreviewer(context.cacheDir, setOf("LB"))
            val before = context.cacheDir.list().orEmpty().filter { it.startsWith("atlas-legacy-preview-") }.toSet()
            val result = fixture.inputStream().use { reader.preview(it) }
            assertEquals(1, result.sessions.size)
            assertEquals(2, result.attempts.size)
            assertEquals(PracticeMode.FLAG_ON_MAP, result.attempts.first().mode)
            assertEquals("LB", result.attempts.last().countryCode)
            assertTrue(result.attempts.last().withoutCompletedSession)
            assertEquals(1, result.exposures.size)
            assertEquals("LB", result.exposures.single().countryCode)
            assertEquals(1, result.legacyAchievementCount)
            assertEquals(mapOf(LegacyRowIssue.UNSUPPORTED_ATTEMPT_MODE to 1), result.skipped)
            assertFalse("private-name" in result.toString())
            assertTrue(original.contentEquals(fixture.readBytes()))
            assertEquals(before, context.cacheDir.list().orEmpty().filter { it.startsWith("atlas-legacy-preview-") }.toSet())
        } finally {
            fixture.delete()
        }
    }

    @Test fun invalidAndOversizedInputsLeaveNoPrivateStage() = runBlocking {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val reader = LegacyImportPreviewer(cache, setOf("LB"), inputLimitBytes = 128)
        val before = cache.list().orEmpty().filter { it.startsWith("atlas-legacy-preview-") }.toSet()
        assertTrue(runCatching { reader.preview("Not SQLite".byteInputStream()) }.isFailure)
        assertTrue(runCatching { reader.preview(ByteArray(2_000).inputStream()) }.isFailure)
        assertEquals(before, cache.list().orEmpty().filter { it.startsWith("atlas-legacy-preview-") }.toSet())
    }

    companion object {
        private val schema = listOf(
            "CREATE TABLE profiles (id INTEGER PRIMARY KEY CHECK(id=1), username TEXT NOT NULL, avatar_id TEXT NOT NULL, theme TEXT NOT NULL, sound_enabled INTEGER NOT NULL, created_at TEXT NOT NULL, updated_at TEXT NOT NULL)",
            "CREATE TABLE sessions (id TEXT PRIMARY KEY, mode TEXT NOT NULL, sub_mode TEXT NOT NULL, regions_json TEXT NOT NULL, total_questions INTEGER NOT NULL, correct_count INTEGER NOT NULL, score INTEGER NOT NULL, streak_max INTEGER NOT NULL, duration_ms INTEGER NOT NULL, created_at TEXT NOT NULL)",
            "CREATE TABLE attempts (id TEXT PRIMARY KEY, session_id TEXT NOT NULL, mode TEXT NOT NULL, sub_mode TEXT NOT NULL, regions_json TEXT NOT NULL, country_iso TEXT NOT NULL, country_name TEXT NOT NULL, prompt_label TEXT NOT NULL, user_answer TEXT NOT NULL, expected_answer TEXT NOT NULL, is_correct INTEGER NOT NULL, response_ms INTEGER NOT NULL, created_at TEXT NOT NULL)",
            "CREATE TABLE country_mastery (country_iso TEXT PRIMARY KEY, countries_correct INTEGER NOT NULL, countries_attempts INTEGER NOT NULL, capitals_correct INTEGER NOT NULL, capitals_attempts INTEGER NOT NULL, flags_correct INTEGER NOT NULL, flags_attempts INTEGER NOT NULL, learned_in_study INTEGER NOT NULL, last_practiced_at TEXT)",
            "CREATE TABLE achievements (badge_id TEXT PRIMARY KEY, unlocked_at TEXT NOT NULL)",
        )
    }
}
