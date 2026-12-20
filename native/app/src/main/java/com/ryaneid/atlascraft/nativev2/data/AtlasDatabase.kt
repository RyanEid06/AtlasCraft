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

    @Query("SELECT skillId FROM skill_introduction WHERE introducedAt >= :cutoff")
    fun introductionsSince(cutoff: Long): Flow<List<String>>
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
        DailyAssignment::class, DailyReward::class,
        RestoreJournal::class,
        LegacyImportSource::class, LegacyImportFile::class, LegacyImportSessionRow::class,
        LegacyImportAttemptRow::class, LegacyImportStudyMarkRow::class,
    ],
    version = 10,
    exportSchema = true,
)
abstract class AtlasDatabase : RoomDatabase() {
    abstract fun learning(): LearningDao
    abstract fun practice(): PracticeDao
    abstract fun legacyImports(): LegacyImportDao
}

@Entity(tableName = "restore_journal")
data class RestoreJournal(@PrimaryKey val id: Int, val profile: String)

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

val DailyMigration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE skill_progress ADD COLUMN masteredBefore INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE skill_progress SET masteredBefore = 1 WHERE intervalStep >= 4")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_assignment (
                day INTEGER NOT NULL, kind TEXT NOT NULL, zone TEXT NOT NULL, target INTEGER NOT NULL,
                introductionCodes TEXT NOT NULL, questions TEXT NOT NULL, guidedCount INTEGER NOT NULL,
                sessionId TEXT, endedAt INTEGER, correct INTEGER, total INTEGER, PRIMARY KEY(day, kind)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_assignment_sessionId ON daily_assignment(sessionId)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_reward (
                source TEXT NOT NULL PRIMARY KEY, day INTEGER NOT NULL, zone TEXT NOT NULL,
                earnedAt INTEGER NOT NULL, xp INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_reward_day ON daily_reward(day)")
    }
}

val BackupMigration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS restore_journal (id INTEGER NOT NULL PRIMARY KEY, profile TEXT NOT NULL)")
    }
}

val SessionMigration = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE practice_session ADD COLUMN abandoned INTEGER NOT NULL DEFAULT 0")
    }
}

val PausedRoundsMigration = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE practice_session ADD COLUMN shelved INTEGER NOT NULL DEFAULT 0")
    }
}

val EvidenceMigration = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE skill_review ADD COLUMN questionMode TEXT")
    }
}

val PuzzleGuessesMigration = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE practice_session ADD COLUMN puzzleWrongGuesses TEXT NOT NULL DEFAULT ''")
    }
}

internal val atlasMigrations = arrayOf(PracticeMigration, ReviewMigration, DailyMigration,
    BackupMigration, SessionMigration, PausedRoundsMigration, EvidenceMigration, PuzzleGuessesMigration, LegacyImportMigration)
