package com.ryaneid.atlascraft.nativev2.data

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "practice_set")
data class SavedPracticeSet(
    @PrimaryKey val id: String,
    val name: String,
    val mode: String,
    val scopeKeys: String,
    val length: Int,
    val editedAt: Long,
    val archived: Boolean = false,
)

@Entity(tableName = "practice_session", indices = [Index("setId")])
data class PracticeSessionRow(
    @PrimaryKey val id: String,
    val setId: String?,
    val mode: String,
    val setName: String?,
    val scopeKeys: String,
    val questions: String,
    val total: Int,
    val position: Int,
    val correct: Int,
    val score: Int,
    val streak: Int,
    val bestStreak: Int,
    val elapsedMs: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val guided: Boolean = false,
)

@Entity(
    tableName = "practice_attempt",
    primaryKeys = ["sessionId", "position"],
    foreignKeys = [ForeignKey(
        entity = PracticeSessionRow::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class PracticeAttemptRow(
    val sessionId: String,
    val position: Int,
    val targetCode: String,
    val label: String,
    val expected: String,
    val submitted: String?,
    val correct: Boolean,
    val points: Int,
    val responseMs: Long,
    val answeredAt: Long,
)

data class PracticeSetRecord(val setId: String, val completions: Int, val bestScore: Int, val bestAccuracy: Int)

data class PracticeHistoryRow(
    val id: String,
    val mode: String,
    val setName: String?,
    val scopeKeys: String,
    val total: Int,
    val correct: Int,
    val score: Int,
    val bestStreak: Int,
)

@Dao
abstract class PracticeDao {
    @Query("SELECT * FROM practice_set WHERE archived = 0 ORDER BY editedAt DESC")
    abstract fun sets(): Flow<List<SavedPracticeSet>>

    @Upsert abstract suspend fun save(set: SavedPracticeSet)

    @Query("UPDATE practice_set SET archived = 1 WHERE id = :id")
    abstract suspend fun archive(id: String)

    @Query(
        "SELECT setId, COUNT(*) AS completions, MAX(score) AS bestScore, " +
            "MAX(CASE WHEN total > 0 THEN (correct * 100 / total) ELSE 0 END) AS bestAccuracy " +
            "FROM practice_session WHERE endedAt IS NOT NULL AND setId IS NOT NULL GROUP BY setId",
    )
    abstract fun setRecords(): Flow<List<PracticeSetRecord>>

    @Query(
        "SELECT id, mode, setName, scopeKeys, total, correct, score, bestStreak " +
            "FROM practice_session WHERE endedAt IS NOT NULL ORDER BY endedAt DESC, id",
    )
    abstract fun history(): Flow<List<PracticeHistoryRow>>

    @Query("SELECT * FROM practice_session WHERE id = :id AND endedAt IS NOT NULL")
    abstract suspend fun completed(id: String): PracticeSessionRow?

    @Query(
        "SELECT COUNT(DISTINCT a.targetCode) FROM practice_attempt a JOIN practice_session s ON s.id = a.sessionId " +
            "WHERE a.correct = 1 AND s.endedAt IS NOT NULL AND s.mode IN (:modes)",
    )
    abstract fun uniqueCorrect(modes: List<String>): Flow<Int>

    @Query(
        "SELECT COUNT(a.sessionId) AS total, COALESCE(SUM(a.correct), 0) AS correct " +
            "FROM practice_attempt a",
    )
    abstract fun totals(): Flow<AttemptTotals>

    @Query("SELECT * FROM practice_session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    abstract suspend fun resumable(): PracticeSessionRow?

    @Query("SELECT * FROM practice_attempt WHERE sessionId = :sessionId ORDER BY position")
    abstract suspend fun answers(sessionId: String): List<PracticeAttemptRow>

    @Insert abstract suspend fun create(session: PracticeSessionRow)

    @Update abstract suspend fun update(session: PracticeSessionRow)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertAnswer(answer: PracticeAttemptRow): Long

    @Query("SELECT * FROM skill_progress")
    abstract fun skillProgress(): Flow<List<SkillProgress>>

    @Query("SELECT * FROM skill_review ORDER BY answeredAt DESC, sessionId, position DESC LIMIT 50")
    abstract fun recentReviews(): Flow<List<SkillReview>>

    @Query("SELECT * FROM skill_progress WHERE skillId = :id")
    abstract suspend fun skill(id: String): SkillProgress?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertReview(review: SkillReview): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertOmissions(omitted: List<SkillReview>)

    @Upsert abstract suspend fun saveSkill(progress: SkillProgress)

    @Transaction
    open suspend fun recordAnswer(
        session: PracticeSessionRow, answer: PracticeAttemptRow, review: SkillReview? = null,
    ): Boolean {
        if (insertAnswer(answer) == -1L) return false
        if (review != null && insertReview(review) != -1L &&
            review.outcome != RecallOutcome.OMITTED && !review.assisted
        ) {
            val current = skill(review.skillId)?.recall ?: RecallState()
            saveSkill(SkillProgress(review.skillId, current.answer(review.outcome, review.localDay, review.responseMs)))
        }
        update(session)
        return true
    }

    @Transaction
    open suspend fun finishTyping(session: PracticeSessionRow, omitted: List<SkillReview>) {
        insertOmissions(omitted)
        update(session)
    }

    @Query("DELETE FROM practice_session WHERE id = :id AND endedAt IS NULL")
    abstract suspend fun discard(id: String)
}
