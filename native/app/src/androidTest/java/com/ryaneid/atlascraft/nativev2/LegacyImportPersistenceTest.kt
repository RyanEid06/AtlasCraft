package com.ryaneid.atlascraft.nativev2

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.BackupProfile
import com.ryaneid.atlascraft.nativev2.data.BackupStore
import com.ryaneid.atlascraft.nativev2.data.LegacyAttempt
import com.ryaneid.atlascraft.nativev2.data.LegacyImportDestination
import com.ryaneid.atlascraft.nativev2.data.LegacyImportPreview
import com.ryaneid.atlascraft.nativev2.data.LegacyImportStore
import com.ryaneid.atlascraft.nativev2.data.LegacySession
import com.ryaneid.atlascraft.nativev2.data.LegacyStudyMark
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import com.ryaneid.atlascraft.nativev2.data.atlasMigrations
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyImportPersistenceTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Test fun exactAndIncrementalImportsAreIdempotentAndDoNotAwardAnything() = runBlocking {
        val db = memory()
        try {
            db.learning().introduce(SkillIntroduction("country.FR.capital", 3L))
            val importer = LegacyImportStore(db)
            val preview = sample('a')
            val first = importer.applyConfirmed(preview, LegacyImportDestination.RegisterSeparateSource, 1L)
            assertEquals(1, first.sessionsAdded)
            assertEquals(1, first.attemptsAdded)
            assertEquals(1, first.studyMarksAdded)
            val exact = importer.applyConfirmed(preview, LegacyImportDestination.RegisterSeparateSource, 2L)
            assertEquals(first.sourceId, exact.sourceId)
            assertTrue(exact.exactFilePreviouslyImported)
            val more = sample('b', attempts = listOf(
                exampleAttempt.copy(submitted = "Changed previous answer"),
                exampleAttempt.copy(oldId = "second", submitted = "New answer"),
            ))
            val existing = LegacyImportDestination.ExistingSource(first.sourceId)
            val report = importer.applyConfirmed(more, existing, 3L)
            assertEquals(1, report.attemptsAdded)
            assertEquals(1, report.conflicting)
            assertEquals(2, report.unchanged)
            assertEquals(1, importer.sources().size)
            assertEquals(listOf("Beirut", "New answer"), db.legacyImports().attempts(first.sourceId).map { it.submitted })
            assertEquals(listOf("country.FR.capital"), db.learning().introductions().first())
            assertTrue(db.practice().history().first().isEmpty())
            assertTrue(db.practice().skillProgress().first().isEmpty())
            assertTrue(db.practice().rewards().first().isEmpty())
            assertEquals(0, db.practice().totals().first().total)
            val wrong = sample('c').copy(legacyProfileCreatedAtUtc = "2025-12-19T10:00:00.000Z")
            assertTrue(runCatching { importer.applyConfirmed(wrong, existing, 4L) }.isFailure)
            assertEquals(2, db.legacyImports().fileCount())
        } finally {
            db.close()
        }
    }

    @Test fun receiptFailureRollsBackEveryArchivedRow() = runBlocking {
        val db = memory()
        try {
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_legacy_receipt BEFORE INSERT ON legacy_import_file
                BEGIN SELECT RAISE(ABORT, 'synthetic receipt failure'); END
            """.trimIndent())
            val importer = LegacyImportStore(db)
            assertTrue(runCatching { importer.applyConfirmed(sample('a'), LegacyImportDestination.RegisterSeparateSource, 1L) }.isFailure)
            assertTrue(importer.sources().isEmpty())
            assertEquals(0, db.legacyImports().attemptCount())
            assertEquals(0, db.legacyImports().sessionCount())
            assertEquals(0, db.legacyImports().fileCount())
        } finally {
            db.close()
        }
    }

    @Test fun fullBackupRestoresHistoryAndFileReceiptLosslessly() = runBlocking {
        val source = memory()
        val target = memory()
        try {
            val profile = BackupProfile(ProfilePreferences(), null)
            val legacy = sample('a')
            val receipt = LegacyImportStore(source).applyConfirmed(legacy, LegacyImportDestination.RegisterSeparateSource, 1L)
            val writer = BackupStore(source, { profile }, {})
            val reader = BackupStore(target, { profile }, {})
            val bytes = ByteArrayOutputStream().also { writer.export(it) }.toByteArray()
            val preview = reader.preview(bytes.inputStream())
            assertEquals(10, preview.schema)
            assertTrue(reader.restore(preview))
            val restored = target.legacyImports()
            assertEquals(source.legacyImports().sources(), restored.sources())
            assertEquals(source.legacyImports().attempts(receipt.sourceId), restored.attempts(receipt.sourceId))
            assertEquals(source.legacyImports().sessions(receipt.sourceId), restored.sessions(receipt.sourceId))
            assertEquals(source.legacyImports().marks(receipt.sourceId), restored.marks(receipt.sourceId))
            val replay = LegacyImportStore(target).applyConfirmed(legacy, LegacyImportDestination.RegisterSeparateSource, 2L)
            assertTrue(replay.exactFilePreviouslyImported)
            assertEquals(receipt.sourceId, replay.sourceId)
            assertTrue(target.practice().rewards().first().isEmpty())
        } finally {
            source.close()
            target.close()
        }
    }

    @Test fun existingV9ProgressSurvivesMigrationWithEmptyHistoricTables() = runBlocking {
        val ctx = instrumentation.targetContext
        val name = "legacy-migration-fixture-${UUID.randomUUID()}.db"
        val oldSchema = instrumentation.context.assets.open(
            "com.ryaneid.atlascraft.nativev2.data.AtlasDatabase/9.json"
        ).bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        val oldName = ctx.getDatabasePath(name)
        oldName.parentFile?.mkdirs()
        try {
            SQLiteDatabase.openOrCreateDatabase(oldName, null).use { old ->
                val entities = oldSchema.getJSONArray("entities")
                repeat(entities.length()) { index ->
                    val row = entities.getJSONObject(index)
                    val table = row.getString("tableName")
                    old.execSQL(row.getString("createSql").replace("\${TABLE_NAME}", table))
                    val indices = row.optJSONArray("indices") ?: org.json.JSONArray()
                    repeat(indices.length()) {
                        old.execSQL(indices.getJSONObject(it).getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                }
                val setup = oldSchema.getJSONArray("setupQueries")
                repeat(setup.length()) { old.execSQL(setup.getString(it)) }
                old.execSQL("INSERT INTO skill_introduction VALUES ('country.LB.capital',123)")
                old.version = 9
            }
            val migrated = Room.databaseBuilder(ctx, AtlasDatabase::class.java, name).addMigrations(*atlasMigrations).build()
            try {
                assertEquals(listOf("country.LB.capital"), migrated.learning().introductions().first())
                assertEquals(0, migrated.legacyImports().attemptCount())
                assertTrue(migrated.legacyImports().sources().isEmpty())
            } finally {
                migrated.close()
            }
        } finally {
            ctx.deleteDatabase(name)
        }
        Unit
    }

    private fun memory() = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, AtlasDatabase::class.java).build()

    private val stamp = "2026-12-19T10:00:00.000Z"
    private val exampleAttempt = LegacyAttempt("first", "round", PracticeMode.CAPITAL_MATCH, listOf("Asia"), "LB", "Beirut",
        "Beirut", true, 850L, stamp, false)

    private fun sample(digest: Char, attempts: List<LegacyAttempt> = listOf(exampleAttempt)) = LegacyImportPreview(
        digest.toString().repeat(64), stamp,
        listOf(LegacySession("round", PracticeMode.CAPITAL_MATCH, listOf("Asia"), 10, 3, 420, 3, 7_000, stamp)),
        attempts, listOf(LegacyStudyMark("LB")), legacyAchievementCount = 9, skipped = emptyMap(),
    )
}
