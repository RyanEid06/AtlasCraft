package com.ryaneid.atlascraft.nativev2

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.PracticeMigration
import com.ryaneid.atlascraft.nativev2.data.PracticeSessionRow
import com.ryaneid.atlascraft.nativev2.data.ReviewMigration
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.SkillReview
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
    fun migratesV1AndPreservesRoundHistoryWithoutCountingDuplicateAnswers() = runBlocking {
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
            val schema = instrumentation.context.assets.open("com.ryaneid.atlascraft.nativev2.data.AtlasDatabase/1.json")
                .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
            path.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(path, null).use { database ->
                val entities = schema.getJSONArray("entities")
                repeat(entities.length()) { index ->
                    val entity = entities.getJSONObject(index)
                    database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
                val setup = schema.getJSONArray("setupQueries")
                repeat(setup.length()) { database.execSQL(setup.getString(it)) }
                database.execSQL("INSERT INTO skill_introduction VALUES ('country.LB.capital', 1)")
                database.execSQL("INSERT INTO capital_attempt VALUES ('original', 'country.LB.capital', 'Beirut', 'Beirut', 1, 2)")
                database.version = 1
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
        Unit
    }

    private suspend fun withDatabase(name: String, verify: suspend (AtlasDatabase) -> Unit) {
        val db = Room.databaseBuilder(context, AtlasDatabase::class.java, name)
            .addMigrations(PracticeMigration, ReviewMigration).build()
        try {
            verify(db)
        } finally {
            db.close()
        }
    }
}
