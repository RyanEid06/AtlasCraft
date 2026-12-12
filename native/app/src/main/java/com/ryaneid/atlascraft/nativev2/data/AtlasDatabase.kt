package com.ryaneid.atlascraft.nativev2.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "skill_introduction")
data class SkillIntroduction(@PrimaryKey val skillId: String, val introducedAt: Long)

@Entity(tableName = "capital_attempt")
data class CapitalAttempt(
    @PrimaryKey val id: String,
    val skillId: String,
    val submitted: String,
    val expected: String,
    val correct: Boolean,
    val answeredAt: Long,
)

data class AttemptTotals(val total: Int, val correct: Int)

@Dao
interface LearningDao {
    @Query("SELECT skillId FROM skill_introduction ORDER BY introducedAt DESC")
    fun introductions(): Flow<List<String>>

    @Query("SELECT COUNT(*) AS total, COALESCE(SUM(correct), 0) AS correct FROM capital_attempt")
    fun totals(): Flow<AttemptTotals>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun introduce(introduction: SkillIntroduction)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun record(attempt: CapitalAttempt)
}

@Database(
    entities = [
        SkillIntroduction::class, CapitalAttempt::class,
        SavedPracticeSet::class, PracticeSessionRow::class, PracticeAttemptRow::class,
        SkillProgress::class, SkillReview::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class AtlasDatabase : RoomDatabase() {
    abstract fun learning(): LearningDao
    abstract fun practice(): PracticeDao
}

val PracticeMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS practice_set (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, mode TEXT NOT NULL, scopeKeys TEXT NOT NULL,
                length INTEGER NOT NULL, editedAt INTEGER NOT NULL, archived INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS practice_session (
                id TEXT NOT NULL PRIMARY KEY, setId TEXT, mode TEXT NOT NULL, setName TEXT, scopeKeys TEXT NOT NULL,
                questions TEXT NOT NULL, total INTEGER NOT NULL, position INTEGER NOT NULL, correct INTEGER NOT NULL,
                score INTEGER NOT NULL, streak INTEGER NOT NULL, bestStreak INTEGER NOT NULL,
                elapsedMs INTEGER NOT NULL, startedAt INTEGER NOT NULL, endedAt INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_practice_session_setId ON practice_session(setId)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS practice_attempt (
                sessionId TEXT NOT NULL, position INTEGER NOT NULL, targetCode TEXT NOT NULL, label TEXT NOT NULL,
                expected TEXT NOT NULL, submitted TEXT, correct INTEGER NOT NULL, points INTEGER NOT NULL,
                responseMs INTEGER NOT NULL, answeredAt INTEGER NOT NULL,
                PRIMARY KEY(sessionId, position),
                FOREIGN KEY(sessionId) REFERENCES practice_session(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
    }
}

val ReviewMigration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE practice_session ADD COLUMN guided INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS skill_progress (
                skillId TEXT NOT NULL PRIMARY KEY, correct INTEGER NOT NULL, incorrect INTEGER NOT NULL,
                streak INTEGER NOT NULL, intervalStep INTEGER NOT NULL, dueDay INTEGER, lastReviewDay INTEGER,
                lastQualifiedDay INTEGER, responseTotalMs INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_skill_progress_dueDay ON skill_progress(dueDay)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS skill_review (
                sessionId TEXT NOT NULL, position INTEGER NOT NULL, skillId TEXT NOT NULL, outcome TEXT NOT NULL,
                assisted INTEGER NOT NULL, localDay INTEGER NOT NULL, expected TEXT NOT NULL, submitted TEXT,
                responseMs INTEGER NOT NULL, answeredAt INTEGER NOT NULL, PRIMARY KEY(sessionId, position)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_skill_review_answeredAt ON skill_review(answeredAt)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_skill_review_skillId ON skill_review(skillId)")
    }
}
