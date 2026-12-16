package com.ryaneid.atlascraft.nativev2

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.atlasMigrations
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.PracticeSessionRow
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
    fun matchedPairsAreRecordedOnceWithIndependentOutcomes() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val practice = db.practice()
            val session = PracticeSessionRow("matching", null, PracticeMode.MATCH_CAPITALS.name, null,
                "[]", "[]", 1, 0, 0, 0, 0, 0, 0L, 1L)
            practice.create(session)
            val answer = PracticeAttemptRow(session.id, 0, "LB", "Match capitals", "LB|IT|FR",
                "LB|DE|FR", false, 0, 5000, 2)
            val overall = SkillReview(session.id, 0, "country.LB.capitalMatching", RecallOutcome.INCORRECT,
                false, 12, answer.expected, answer.submitted, answer.responseMs, 2)
            val pairReviews = listOf(
                overall.copy(position = -1, skillId = "country.LB.capitalRecognition", outcome = RecallOutcome.CORRECT),
                overall.copy(position = -2, skillId = "country.IT.capitalRecognition"),
                overall.copy(position = -3, skillId = "country.FR.capitalRecognition", outcome = RecallOutcome.CORRECT),
            )
            assertTrue(practice.recordAnswer(session, answer, overall, pairReviews = pairReviews))
            assertFalse(practice.recordAnswer(session, answer, overall, pairReviews = pairReviews))
            assertEquals(1, practice.answers(session.id).size)
            assertEquals((pairReviews + overall).toSet(), practice.recentReviews().first().toSet())
            assertEquals(1, practice.skill("country.LB.capitalRecognition")?.recall?.correct)
            assertEquals(0, practice.skill("country.IT.capitalRecognition")?.recall?.correct)
            assertEquals(1, practice.skill("country.FR.capitalRecognition")?.recall?.correct)
            assertEquals(null, practice.skill("country.DE.capitalRecognition"))
            assertEquals(null, practice.skill("country.LB.capital"))
        } finally {
            db.close()
        }
    }


    @Test
    fun migratesEveryPriorSchemaAndPreservesRoundHistoryWithoutCountingDuplicateAnswers() = runBlocking {
        for (version in 1..8) verifyMigration(version)
    }

    @Test
    fun savedSetHistoryUsesStableIdAndOnlyCompletedRounds() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val practice = db.practice()
            val mode = PracticeMode.CAPITAL_MATCH.name
            val base = PracticeSessionRow("older", "set-a", mode, "Old name", "[]", "[]",
                2, 2, 1, 50, 0, 1, 1000, 1, endedAt = 10)
            practice.create(base)
            practice.create(base.copy(id = "newer", setName = "New name", endedAt = 20, score = 100))
            practice.create(base.copy(id = "other-set", setId = "set-b", setName = "New name", endedAt = 30))
            practice.create(base.copy(id = "abandoned", abandoned = true, endedAt = 40))
            practice.create(base.copy(id = "paused", shelved = true, endedAt = null))
            assertEquals(listOf("newer", "older"), practice.historyForSet("set-a").first().map { it.id })
            assertEquals(listOf("other-set"), practice.historyForSet("set-b").first().map { it.id })
            assertTrue(practice.historyForSet("missing").first().isEmpty())
        } finally {
            db.close()
        }
    }


    @Test
    fun explicitFirstActionGiveUpEndsFeaturedPuzzleWithoutRewardButOrdinarySkipDoesNot() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val dao = db.practice()
            val time = ActivityTime(10L, "UTC", 20L)
            val featured = DailyAssignment(time.day, DailyKind.PUZZLE, time.zone, 1, "[]",
                """[{"mode":"FIND_COUNTRY","guessLimit":5}]""")
            val round = PracticeSessionRow("featured-try", null, PracticeMode.DAILY_PUZZLE.name, null,
                "[]", featured.questions, 1, 0, 0, 0, 0, 0, 0L, 1L)
            dao.createAssignment(featured)
            assertTrue(dao.startAssignment(featured, round))
            val omitted = PracticeAttemptRow(round.id, 0, "LB", "Find Lebanon", "Lebanon", null,
                false, 0, 1L, 10L)
            assertTrue(dao.recordAnswer(round, omitted))
            dao.completeRound(round.copy(position = 1, endedAt = time.instant), time)
            val result = requireNotNull(dao.assignment(time.day, DailyKind.PUZZLE))
            assertEquals(time.instant, result.endedAt)
            assertEquals(0, result.correct)
            assertEquals(1, result.total)
            assertTrue(dao.rewards().first().isEmpty())
            assertFalse(requireNotNull(dao.session(round.id)).abandoned)

            val ordinary = round.copy(id = "ordinary-try", mode = PracticeMode.FIND_COUNTRY.name)
            dao.create(ordinary)
            assertTrue(dao.recordAnswer(ordinary, omitted.copy(sessionId = ordinary.id)))
            dao.completeRound(ordinary.copy(position = 1, endedAt = time.instant), time)
            assertTrue(requireNotNull(dao.session(ordinary.id)).abandoned)
            assertTrue(dao.rewards().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun unstartedAssignmentCanBeReplacedButCannotAdvanceTheSettledDayOrReplaceAnActiveRound() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val dao = db.practice()
            val legacy = DailyAssignment(100L, DailyKind.PUZZLE, "UTC", 1, "[]", "[]")
            val revised = legacy.copy(questions = """[{"mode":"FIND_COUNTRY","guessLimit":5}]""")
            dao.createAssignment(legacy)
            assertEquals(null, dao.latestActivityDay())
            assertTrue(dao.replaceUnstartedAssignment(legacy, revised))
            assertFalse(dao.replaceUnstartedAssignment(legacy, revised))
            val round = PracticeSessionRow("active-featured", null, PracticeMode.DAILY_PUZZLE.name, null,
                "[]", revised.questions, 1, 0, 0, 0, 0, 0, 0L, 1L)
            assertFalse(dao.startAssignment(legacy, round))
            assertTrue(dao.startAssignment(revised, round))
            assertFalse(dao.replaceUnstartedAssignment(revised, legacy))
            assertEquals(null, dao.latestActivityDay())
            dao.updateAssignment(revised.copy(sessionId = round.id, endedAt = 20L, correct = 1, total = 1))
            assertEquals(100L, dao.latestActivityDay())
        } finally {
            db.close()
        }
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
            .addMigrations(*atlasMigrations).build()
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
            val reward = practice.rewards().first().single { it.xp > 0 }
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

    @Test
    fun skipOnlyChallengeCanRestartAndLeavingKeepsCommittedAttempts() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AtlasDatabase::class.java).build()
        try {
            val practice = db.practice()
            val kind = DailyKind.LESSON
            val assignment = DailyAssignment(20L, kind, "UTC", 1, "[]", "frozen", guidedCount = 1)
            val first = PracticeSessionRow("skip", null, kind.mode.name, null, "[]", "[]", 1, 0, 0, 0, 0, 0, 0, 1)
            practice.createAssignment(assignment)
            assertTrue(practice.startAssignment(assignment, first))
            val skip = PracticeAttemptRow(first.id, 0, "LB", "Capital", "Beirut", null, false, 0, 0, 2)
            practice.recordAnswer(first, skip)
            practice.completeRound(first.copy(endedAt = 3), ActivityTime(20, "UTC", 3))
            assertEquals(null, practice.assignment(20, kind)?.endedAt)
            assertEquals(null, practice.assignment(20, kind)?.sessionId)
            assertTrue(practice.rewards().first().isEmpty())
            assertTrue(practice.history().first().isEmpty())

            val retry = first.copy(id = "retry", startedAt = 4)
            assertTrue(practice.startAssignment(assignment, retry))
            val answer = skip.copy(sessionId = retry.id, submitted = "Beirut", correct = true, answeredAt = 5)
            practice.recordAnswer(retry, answer)
            practice.update(retry.copy(shelved = true))
            assertEquals(retry.id, practice.pausedRounds().first().single().id)
            assertEquals(null, practice.resumable())
            assertEquals(retry, practice.resume(retry.id))
            assertEquals(listOf(answer), practice.answers(retry.id))
            practice.discard(retry.id, 6)
            assertEquals(listOf(answer), practice.answers(retry.id))
            assertEquals(null, practice.resumable())
            assertTrue(practice.history().first().isEmpty())
            assertTrue(practice.startAssignment(assignment, retry.copy(id = "third")))
        } finally {
            db.close()
        }
    }
}
