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
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.ActivityTime
import com.ryaneid.atlascraft.nativev2.domain.canonicalSkillId
import com.ryaneid.atlascraft.nativev2.domain.featureAliases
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
    @ColumnInfo(defaultValue = "0") val abandoned: Boolean = false,
    @ColumnInfo(defaultValue = "0") val shelved: Boolean = false,
    @ColumnInfo(defaultValue = "''") val puzzleWrongGuesses: String = "",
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
data class PausedPracticeRound(val id: String, val mode: String, val setName: String?, val position: Int, val total: Int)

data class PracticeHistoryRow(
    val id: String,
    val mode: String,
    val setName: String?,
    val scopeKeys: String,
    val total: Int,
    val correct: Int,
    val score: Int,
    val bestStreak: Int,
    val endedAt: Long,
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
            "FROM practice_session WHERE endedAt IS NOT NULL AND abandoned = 0 AND setId IS NOT NULL GROUP BY setId",
    )
    abstract fun setRecords(): Flow<List<PracticeSetRecord>>

    @Query(
        "SELECT id, mode, setName, scopeKeys, total, correct, score, bestStreak, endedAt " +
            "FROM practice_session WHERE endedAt IS NOT NULL AND abandoned = 0 AND mode != 'DAILY_REPLAY' ORDER BY endedAt DESC, id",
    )
    abstract fun history(): Flow<List<PracticeHistoryRow>>

    @Query("SELECT DISTINCT setId FROM practice_session WHERE setId LIKE 'study-roadmap:%' " +
        "AND endedAt IS NOT NULL AND abandoned = 0 AND total > 0 AND position >= total AND correct * 10 >= total * 7")
    abstract fun completedRoadmapLevels(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM practice_session WHERE setId = :id AND endedAt IS NOT NULL " +
        "AND abandoned = 0 AND total > 0 AND position >= total AND correct * 10 >= total * 7)")
    abstract suspend fun hasCompletedRoadmapLevel(id: String): Boolean

    @Query(
        "SELECT id, mode, setName, scopeKeys, total, correct, score, bestStreak, endedAt " +
            "FROM practice_session WHERE setId = :setId AND endedAt IS NOT NULL AND abandoned = 0 " +
            "AND mode != 'DAILY_REPLAY' ORDER BY endedAt DESC, id",
    )
    abstract fun historyForSet(setId: String): Flow<List<PracticeHistoryRow>>

    @Query("SELECT * FROM practice_session WHERE id = :id AND endedAt IS NOT NULL AND abandoned = 0")
    abstract suspend fun completed(id: String): PracticeSessionRow?

    @Query("SELECT * FROM practice_session WHERE id = :id")
    abstract suspend fun session(id: String): PracticeSessionRow?

    @Query(
        "SELECT COUNT(DISTINCT a.targetCode) FROM practice_attempt a JOIN practice_session s ON s.id = a.sessionId " +
            "WHERE a.correct = 1 AND s.endedAt IS NOT NULL AND s.abandoned = 0 AND s.mode IN (:modes)",
    )
    abstract fun uniqueCorrect(modes: List<String>): Flow<Int>

    @Query(
        "SELECT COUNT(a.sessionId) AS total, COALESCE(SUM(a.correct), 0) AS correct " +
            "FROM practice_attempt a JOIN practice_session s ON s.id = a.sessionId " +
            "WHERE a.submitted IS NOT NULL AND s.mode != 'DAILY_REPLAY'",
    )
    abstract fun totals(): Flow<AttemptTotals>

    @Query("SELECT * FROM practice_session WHERE endedAt IS NULL AND shelved = 0 ORDER BY startedAt DESC LIMIT 1")
    abstract suspend fun resumable(): PracticeSessionRow?

    @Query("SELECT id FROM practice_session WHERE endedAt IS NULL AND shelved = 0 ORDER BY startedAt DESC LIMIT 1")
    abstract fun resumableSessionId(): Flow<String?>

    @Query("""
        SELECT id, mode, setName, position, total FROM practice_session
        WHERE endedAt IS NULL AND shelved = 1 ORDER BY startedAt DESC
    """)
    abstract fun pausedRounds(): Flow<List<PausedPracticeRound>>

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

    @Query("""
        SELECT r.skillId, r.localDay, r.answeredAt, r.outcome, r.expected, r.submitted,
            COALESCE(r.questionMode, s.mode) as questionMode, a.label as prompt
        FROM skill_review r
        LEFT JOIN practice_session s ON s.id = r.sessionId
        LEFT JOIN practice_attempt a ON a.sessionId = r.sessionId AND
            a.position = CASE WHEN r.position < 0 THEN (-r.position - 1) / 3 ELSE r.position END
        WHERE r.assisted = 0 AND r.outcome != 'OMITTED'
        ORDER BY r.answeredAt DESC, r.sessionId, r.position LIMIT :limit
    """)
    abstract fun studyEvidence(limit: Int): Flow<List<com.ryaneid.atlascraft.nativev2.domain.StudyEvidence>>

    @Query("SELECT DISTINCT skillId FROM skill_review WHERE answeredAt >= :cutoff AND outcome != 'OMITTED'")
    abstract suspend fun practicedSince(cutoff: Long): List<String>

    @Query("SELECT * FROM skill_progress WHERE skillId = :id")
    abstract suspend fun skill(id: String): SkillProgress?

    @Query("SELECT * FROM skill_progress WHERE skillId IN (:ids) ORDER BY intervalStep, dueDay LIMIT 1")
    abstract suspend fun leastAdvancedSkill(ids: List<String>): SkillProgress?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertReview(review: SkillReview): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertOmissions(omitted: List<SkillReview>)

    @Upsert abstract suspend fun saveSkill(progress: SkillProgress)

    @Query("SELECT * FROM daily_assignment ORDER BY day DESC")
    abstract fun assignments(): Flow<List<DailyAssignment>>

    @Query("SELECT * FROM daily_reward ORDER BY day DESC")
    abstract fun rewards(): Flow<List<DailyReward>>

    @Query("SELECT MAX(day) FROM (SELECT day FROM daily_assignment WHERE endedAt IS NOT NULL UNION ALL SELECT day FROM daily_reward)")
    abstract suspend fun latestActivityDay(): Long?

    @Query("SELECT * FROM daily_assignment WHERE day = :day AND kind = :kind")
    abstract suspend fun assignment(day: Long, kind: DailyKind): DailyAssignment?

    @Query("SELECT * FROM daily_assignment WHERE day < :day AND kind = :kind ORDER BY day DESC LIMIT 1")
    abstract suspend fun previousAssignment(day: Long, kind: DailyKind): DailyAssignment?

    @Query("SELECT * FROM daily_assignment WHERE sessionId = :id")
    abstract suspend fun assignmentForSession(id: String): DailyAssignment?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun createAssignment(assignment: DailyAssignment): Long

    @Update abstract suspend fun updateAssignment(assignment: DailyAssignment)

    @Transaction
    open suspend fun replaceUnstartedAssignment(expected: DailyAssignment, replacement: DailyAssignment): Boolean {
        if (replacement.day != expected.day || replacement.kind != expected.kind ||
            replacement.sessionId != null || replacement.endedAt != null) return false
        val current = assignment(expected.day, expected.kind) ?: return false
        if (current != expected || current.sessionId != null || current.endedAt != null) return false
        updateAssignment(replacement)
        return true
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun introduceSkills(skills: List<SkillIntroduction>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun award(reward: DailyReward): Long

    @Query("""
        SELECT COUNT(*) FROM practice_attempt a
        WHERE a.sessionId = :id AND a.submitted IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM skill_review r
            WHERE r.sessionId = a.sessionId AND r.position = a.position AND r.assisted = 1
        )
    """)
    abstract suspend fun scoredAttempts(id: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM practice_attempt WHERE sessionId = :id AND submitted IS NULL)")
    abstract suspend fun hasOmittedAttempt(id: String): Boolean

    @Query("SELECT * FROM practice_session WHERE id = :id AND endedAt IS NULL")
    abstract suspend fun active(id: String): PracticeSessionRow?

    @Transaction
    open suspend fun resume(id: String): PracticeSessionRow? {
        if (resumable() != null) return null
        val row = active(id)?.takeIf { it.shelved } ?: return null
        return row.copy(shelved = false).also { update(it) }
    }

    @Transaction
    open suspend fun advanceLesson(row: DailyAssignment, position: Int, studied: List<SkillIntroduction>) {
        val current = assignment(row.day, row.kind) ?: return
        if (current.guidedCount != position || current.sessionId != null) return
        introduceSkills(studied)
        updateAssignment(current.copy(guidedCount = position + 1))
    }

    @Transaction
    open suspend fun startAssignment(row: DailyAssignment, session: PracticeSessionRow): Boolean {
        val current = assignment(row.day, row.kind) ?: return false
        if (current != row || current.sessionId != null || current.endedAt != null || resumable() != null) return false
        create(session)
        updateAssignment(current.copy(sessionId = session.id))
        return true
    }

    @Transaction
    open suspend fun completeRound(row: PracticeSessionRow, time: ActivityTime) {
        if (active(row.id)?.shelved != false) return
        val assignment = assignmentForSession(row.id)
        if (scoredAttempts(row.id) == 0 && row.puzzleWrongGuesses.isBlank()) {
            // Give Up is a terminal failure for this puzzle, even before the first guess.
            // Merely leaving/abandoning an untouched round has no attempt and stays restartable.
            if (row.endedAt != null && row.correct == 0 && row.total == 1 &&
                assignment?.kind == DailyKind.PUZZLE && assignment.endedAt == null &&
                isFeaturedPuzzleSnapshot(assignment.questions) && hasOmittedAttempt(row.id)) {
                update(row)
                updateAssignment(assignment.copy(endedAt = time.instant, correct = 0, total = 1))
                return
            }
            update(row.copy(abandoned = true))
            assignment?.let { updateAssignment(it.copy(sessionId = null)) }
            return
        }
        update(row)
        if (row.mode == PracticeMode.DAILY_REPLAY.name) return
        val day = time.day
        award(DailyReward("activity:${row.id}", day, time.zone, time.instant, 0))
        if (assignment == null) {
            award(DailyReward("practice:$day", day, time.zone, time.instant, 5))
            return
        }
        if (assignment.endedAt != null) return
        updateAssignment(assignment.copy(endedAt = time.instant, correct = row.correct, total = row.total))
        val xp = when (assignment.kind) {
            DailyKind.LESSON -> 15 + assignment.guidedCount * 3 + row.correct * 2
            DailyKind.PUZZLE -> 10 + row.correct * 3
            DailyKind.EXTRAS -> 5
        }
        award(DailyReward("${assignment.kind}:${assignment.day}", day, time.zone, time.instant, xp))
    }

    @Transaction
    open suspend fun recordAnswer(
        session: PracticeSessionRow,
        answer: PracticeAttemptRow,
        review: SkillReview? = null,
        time: ActivityTime? = null,
        pairReviews: List<SkillReview> = emptyList(),
    ): Boolean {
        if (active(session.id)?.shelved != false) return false
        if (insertAnswer(answer) == -1L) return false
        review?.let { recordReview(it) }
        pairReviews.forEach { recordReview(it) }
        if (session.endedAt != null && time != null) completeRound(session, time)
        else update(session)
        return true
    }

    private suspend fun recordReview(review: SkillReview) {
        if (insertReview(review) != -1L &&
            review.outcome != RecallOutcome.OMITTED && !review.assisted
        ) {
            val canonical = canonicalSkillId(review.skillId)
            val current = skill(canonical) ?: if (canonical.startsWith("feature.")) {
                val feature = canonical.removePrefix("feature.").substringBeforeLast('.')
                val attribute = canonical.substringAfterLast('.')
                leastAdvancedSkill(featureAliases.filterValues { it == feature }.keys.map { "feature.$it.$attribute" })
            } else null
            val next = (current?.recall ?: RecallState()).answer(review.outcome, review.localDay, review.responseMs)
            saveSkill(SkillProgress(canonical, next, current?.masteredBefore == true || next.intervalStep >= 4))
        }
    }

    @Transaction
    open suspend fun finishTyping(session: PracticeSessionRow, omitted: List<SkillReview>, time: ActivityTime) {
        insertOmissions(omitted)
        completeRound(session, time)
    }

    @Transaction
    open suspend fun discard(id: String, time: Long) {
        val row = active(id) ?: return
        update(row.copy(endedAt = time, abandoned = true, shelved = false))
        assignmentForSession(id)?.let { updateAssignment(it.copy(sessionId = null)) }
    }
}
