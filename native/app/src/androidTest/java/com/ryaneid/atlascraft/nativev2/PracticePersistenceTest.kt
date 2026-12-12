package com.ryaneid.atlascraft.nativev2

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.BackupMigration
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.DailyMigration
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.PracticeMigration
import com.ryaneid.atlascraft.nativev2.data.PracticeSessionRow
import com.ryaneid.atlascraft.nativev2.data.ReviewMigration
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.SkillReview
import com.ryaneid.atlascraft.nativev2.domain.ActivityTime
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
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
class PracticePersistenceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun migratesEveryPriorSchemaAndPreservesRoundHistoryWithoutCountingDuplicateAnswers() = runBlocking {
        for (version in 1..4) verifyMigration(version)
    }

    private suspend fun verifyMigration(version: Int) {
        val name = "practice-test-${UUID.randomUUID()}.db"
        val path = context.getDatabasePath(name)
        val mode = PracticeMode.CAPITAL_MATCH.name
        val set = SavedPracticeSet("set", "Capitals", mode, "[]", 10, 1L)
        val session = PracticeSessionRow("round", set.id, mode, set.name, "[]", "[]", 1, 0, 0, 0, 0, 0, 0L, 1L)
        val answer = PracticeAttemptRow(session.id, 0, "LB", "Capital of Lebanon", "Beirut", "Beirut", true, 100, 250L, 2L)
        val complete = session.copy(position = 1, correct = 1, score = 100, endedAt = 2L)
        val review = SkillReview(session.id, 0, "country.LB.capital", RecallOutcome.CORRECT, false, 10,
            "Beirut", "Beirut", 250L, 2L)
        try {
            val schema = instrumentation.context.assets.open("com.ryaneid.atlascraft.nativev2.data.AtlasDatabase/$version.json")
                .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
            path.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(path, null).use { database ->
                val entities = schema.getJSONArray("entities")
                repeat(entities.length()) { index ->
                    val entity = entities.getJSONObject(index)
                    val table = entity.getString("tableName")
                    database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                    entity.optJSONArray("indices")?.let { indices ->
                        repeat(indices.length()) { position ->
                            val sql = indices.getJSONObject(position).getString("createSql")
                            database.execSQL(sql.replace("\${TABLE_NAME}", table))
                        }
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                repeat(setup.length()) { database.execSQL(setup.getString(it)) }
                database.execSQL("INSERT INTO skill_introduction VALUES ('country.LB.capital', 1)")
                database.execSQL("INSERT INTO capital_attempt VALUES ('original', 'country.LB.capital', 'Beirut', 'Beirut', 1, 2)")
                database.version = version
            }
            withDatabase(name) { db ->
                assertEquals(AttemptTotals(1, 1), db.learning().totals().first())
                assertEquals(listOf("country.LB.capital"), db.learning().introductions().first())
                val practice = db.practice()
                practice.save(set)
                practice.create(session)
                assertEquals(session, practice.resumable())
                assertTrue(practice.recordAnswer(complete, answer, review))
                assertFalse(practice.recordAnswer(complete.copy(score = 200), answer, review))
            }
            withDatabase(name) { db ->
                val practice = db.practice()
                assertEquals(complete, practice.completed(session.id))
                assertEquals(listOf(answer), practice.answers(session.id))
                assertEquals(100, practice.setRecords().first().single().bestScore)
                assertEquals(1, practice.uniqueCorrect(listOf(mode)).first())
                assertEquals(1, practice.skill(review.skillId)?.recall?.correct)
                assertEquals(11L, practice.skill(review.skillId)?.recall?.dueDay)
                assertEquals(listOf(review), practice.recentReviews().first())
                practice.archive(set.id)
                assertTrue(practice.sets().first().isEmpty())
                assertEquals(set.name, practice.history().first().single().setName)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private suspend fun withDatabase(name: String, verify: suspend (AtlasDatabase) -> Unit) {
        val db = Room.databaseBuilder(context, AtlasDatabase::class.java, name)
            .addMigrations(PracticeMigration, ReviewMigration, DailyMigration, BackupMigration).build()
        try {
            verify(db)
        } finally {
            db.close()
        }
    }

    @Test
    fun freezesDailyContentAndAwardsItsFirstCompletionExactlyOnceAcrossMidnight() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val practice = db.practice()
            val kind = DailyKind.PUZZLE
            val assignment = DailyAssignment(20L, kind, "UTC", 3, "[]", "frozen questions")
            val session = PracticeSessionRow("daily", null, kind.mode.name, null, "[]", "[]", 1, 0, 0, 0, 0, 0, 0L, 1L)
            assertTrue(practice.createAssignment(assignment) != -1L)
            assertEquals(-1L, practice.createAssignment(assignment.copy(target = 10, questions = "replacement")))
            assertEquals(assignment, practice.assignment(20L, kind))
            assertTrue(practice.startAssignment(assignment, session))
            assertFalse(practice.startAssignment(assignment, session.copy(id = "duplicate")))
            val complete = session.copy(position = 1, correct = 1, score = 100, endedAt = 2L)
            val answer = PracticeAttemptRow(session.id, 0, "LB", "Capital of Lebanon", "Beirut", "Beirut", true, 100, 250L, 2L)
            practice.recordAnswer(session, answer)
            practice.completeRound(complete, ActivityTime(21L, "UTC", 2L))
            practice.completeRound(complete.copy(correct = 0), ActivityTime(22L, "UTC", 3L))
            val reward = practice.rewards().first().single()
            assertEquals(21L, reward.day)
            assertEquals(13, reward.xp)
            assertEquals(1, practice.assignment(20L, kind)?.correct)
            assertEquals(20L, practice.assignmentForSession(session.id)?.day)
            assertTrue(practice.createAssignment(assignment.copy(day = 21L)) != -1L)
        } finally {
            db.close()
        }
        Unit
    }
}
