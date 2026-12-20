package com.ryaneid.atlascraft.nativev2.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.withTransaction
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import java.util.UUID

@Entity(tableName = "legacy_import_source")
data class LegacyImportSource(@PrimaryKey val id: String, val originalProfileUtc: String, val registeredAtMs: Long)

@Entity(
    tableName = "legacy_import_file",
    foreignKeys = [ForeignKey(entity = LegacyImportSource::class, parentColumns = ["id"],
        childColumns = ["sourceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sourceId")],
)
data class LegacyImportFile(@PrimaryKey val sha256: String, val sourceId: String, val importedAtMs: Long)

@Entity(
    tableName = "legacy_import_session", primaryKeys = ["sourceId", "oldId"],
    foreignKeys = [ForeignKey(entity = LegacyImportSource::class, parentColumns = ["id"],
        childColumns = ["sourceId"], onDelete = ForeignKey.CASCADE)],
)
data class LegacyImportSessionRow(
    val sourceId: String, val oldId: String, val mode: String, val continentsJson: String, val total: Int,
    val correct: Int, val historicalScore: Int, val historicalStreak: Int, val durationMs: Long, val endedAtUtc: String,
)

@Entity(
    tableName = "legacy_import_attempt", primaryKeys = ["sourceId", "oldId"],
    foreignKeys = [ForeignKey(entity = LegacyImportSource::class, parentColumns = ["id"],
        childColumns = ["sourceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["sourceId", "oldSessionId"])],
)
data class LegacyImportAttemptRow(
    val sourceId: String, val oldId: String, val oldSessionId: String, val mode: String, val continentsJson: String,
    val countryCode: String, val submitted: String, val expected: String, val correct: Boolean,
    val responseMs: Long, val answeredAtUtc: String,
)

@Entity(
    tableName = "legacy_import_study_mark", primaryKeys = ["sourceId", "countryCode"],
    foreignKeys = [ForeignKey(entity = LegacyImportSource::class, parentColumns = ["id"],
        childColumns = ["sourceId"], onDelete = ForeignKey.CASCADE)],
)
data class LegacyImportStudyMarkRow(val sourceId: String, val countryCode: String)

@Dao
interface LegacyImportDao {
    @Query("SELECT * FROM legacy_import_source ORDER BY registeredAtMs, id")
    suspend fun sources(): List<LegacyImportSource>

    @Query("""
        SELECT s.id, s.originalProfileUtc, s.registeredAtMs,
          (SELECT COUNT(*) FROM legacy_import_session x WHERE x.sourceId = s.id) AS completedRounds,
          (SELECT COUNT(*) FROM legacy_import_attempt x WHERE x.sourceId = s.id) AS recordedAnswers,
          (SELECT COUNT(*) FROM legacy_import_study_mark x WHERE x.sourceId = s.id) AS studyMarks
        FROM legacy_import_source s ORDER BY s.registeredAtMs, s.id
    """)
    suspend fun summaries(): List<LegacyImportArchiveSummary>

    @Query("SELECT * FROM legacy_import_file WHERE sha256 = :sha256")
    suspend fun file(sha256: String): LegacyImportFile?

    @Query("SELECT * FROM legacy_import_session WHERE sourceId = :sourceId ORDER BY oldId")
    suspend fun sessions(sourceId: String): List<LegacyImportSessionRow>

    @Query("SELECT * FROM legacy_import_attempt WHERE sourceId = :sourceId ORDER BY oldId")
    suspend fun attempts(sourceId: String): List<LegacyImportAttemptRow>

    @Query("SELECT countryCode FROM legacy_import_study_mark WHERE sourceId = :sourceId ORDER BY countryCode")
    suspend fun marks(sourceId: String): List<String>

    @Query("SELECT COUNT(*) FROM legacy_import_attempt")
    suspend fun attemptCount(): Int

    @Query("SELECT COUNT(*) FROM legacy_import_session")
    suspend fun sessionCount(): Int

    @Query("SELECT COUNT(*) FROM legacy_import_file")
    suspend fun fileCount(): Int

    @Query("SELECT COALESCE(SUM(length(CAST(submitted AS BLOB))+length(CAST(expected AS BLOB))),0) FROM legacy_import_attempt")
    suspend fun answerBytes(): Long

    @Insert suspend fun insertSource(source: LegacyImportSource)
    @Insert suspend fun insertFile(file: LegacyImportFile)
    @Insert suspend fun insertSessions(rows: List<LegacyImportSessionRow>)
    @Insert suspend fun insertAttempts(rows: List<LegacyImportAttemptRow>)
    @Insert suspend fun insertMarks(rows: List<LegacyImportStudyMarkRow>)
}

/** User must choose a destination. Neither filename nor original timestamp authorizes guessing lineage. */
internal sealed interface LegacyImportDestination {
    data object RegisterSeparateSource : LegacyImportDestination
    data class ExistingSource(val id: String) : LegacyImportDestination
}

internal data class LegacyImportReceipt(
    val sourceId: String, val exactFilePreviouslyImported: Boolean, val sessionsAdded: Int = 0,
    val attemptsAdded: Int = 0, val studyMarksAdded: Int = 0, val unchanged: Int = 0, val conflicting: Int = 0,
)


data class LegacyImportArchiveSummary(
    val id: String, val originalProfileUtc: String, val registeredAtMs: Long,
    val completedRounds: Int, val recordedAnswers: Int, val studyMarks: Int,
)

internal enum class LegacyImportReviewState { READY, ALREADY_ARCHIVED, NOTHING_TO_SAVE, STORAGE_LIMIT }

internal data class LegacyImportReview(
    val state: LegacyImportReviewState, val sourceId: String? = null, val rounds: Int = 0,
    val answers: Int = 0, val marks: Int = 0, val unchanged: Int = 0, val conflicts: Int = 0,
    val remainingRounds: Int = 0, val remainingAnswers: Int = 0, val remainingFileReceipts: Int = 0,
)

internal class LegacyImportReviewChanged : IllegalStateException("Legacy history changed after review.")

internal class LegacyImportStore(private val db: AtlasDatabase) {
    suspend fun sources(): List<LegacyImportSource> = db.legacyImports().sources()

    suspend fun summaries(): List<LegacyImportArchiveSummary> = db.legacyImports().summaries()

    suspend fun review(preview: LegacyImportPreview, destination: LegacyImportDestination): LegacyImportReview =
        db.withTransaction { recount(db.legacyImports(), preview, destination) }

    private suspend fun recount(
        dao: LegacyImportDao, preview: LegacyImportPreview, destination: LegacyImportDestination,
    ): LegacyImportReview {
        dao.file(preview.sourceFileSha256)?.let { seen ->
            return LegacyImportReview(LegacyImportReviewState.ALREADY_ARCHIVED, seen.sourceId)
        }
        val sources = dao.sources()
        val lineage = if (destination is LegacyImportDestination.ExistingSource) {
            sources.firstOrNull { it.id == destination.id }
                ?.takeIf { it.originalProfileUtc == preview.legacyProfileCreatedAtUtc }
                ?: throw LegacyImportReviewChanged()
        } else null
        val plan = planLegacyImport(preview, lineage?.id ?: "unsaved-lineage",
            lineage?.let { dao.sessions(it.id) }.orEmpty(), lineage?.let { dao.attempts(it.id) }.orEmpty(),
            lineage?.let { dao.marks(it.id).toSet() }.orEmpty())
        val remainingRounds = (40_000 - dao.sessionCount()).coerceAtLeast(0)
        val remainingAnswers = (60_000 - dao.attemptCount()).coerceAtLeast(0)
        val remainingReceipts = (400 - dao.fileCount()).coerceAtLeast(0)
        val state = when {
            remainingRounds < plan.sessions.size || remainingAnswers < plan.attempts.size || remainingReceipts == 0 ||
                dao.answerBytes() + plan.answerBytes > 12 * 1024 * 1024L ||
                (lineage == null && sources.size >= 20) -> LegacyImportReviewState.STORAGE_LIMIT
            plan.sessions.isEmpty() && plan.attempts.isEmpty() && plan.marks.isEmpty() && plan.unchanged == 0 ->
                LegacyImportReviewState.NOTHING_TO_SAVE
            else -> LegacyImportReviewState.READY
        }
        return LegacyImportReview(state, lineage?.id, plan.sessions.size, plan.attempts.size, plan.marks.size,
            plan.unchanged, plan.conflicting, remainingRounds, remainingAnswers, remainingReceipts)
    }


    /** Build authorization in UI before calling. This method is not wired to the preview screen. */
    suspend fun applyConfirmed(
        preview: LegacyImportPreview, destination: LegacyImportDestination, importedAtMs: Long,
        reviewed: LegacyImportReview? = null,
    ): LegacyImportReceipt = db.withTransaction {
        val dao = db.legacyImports()
        require(importedAtMs >= 0 && legacyImportDigest.matches(preview.sourceFileSha256)) { "Invalid import confirmation." }
        dao.file(preview.sourceFileSha256)?.let { file ->
            return@withTransaction LegacyImportReceipt(file.sourceId, exactFilePreviouslyImported = true)
        }
        if (reviewed != null && recount(dao, preview, destination) != reviewed) throw LegacyImportReviewChanged()
        val sources = dao.sources()
        val isNew = destination == LegacyImportDestination.RegisterSeparateSource
        val source = when (destination) {
            LegacyImportDestination.RegisterSeparateSource -> {
                require(sources.size < 20) { "Too many legacy history sources." }
                LegacyImportSource(UUID.randomUUID().toString(), preview.legacyProfileCreatedAtUtc, importedAtMs)
            }
            is LegacyImportDestination.ExistingSource -> sources.firstOrNull { it.id == destination.id }
                ?: throw IllegalArgumentException("The chosen legacy source is no longer available.")
        }
        require(source.originalProfileUtc == preview.legacyProfileCreatedAtUtc) {
            "The chosen source has a different original profile date."
        }
        val planned = planLegacyImport(preview, source.id, dao.sessions(source.id), dao.attempts(source.id), dao.marks(source.id).toSet())
        require(planned.sessions.isNotEmpty() || planned.attempts.isNotEmpty() || planned.marks.isNotEmpty() ||
            planned.unchanged > 0) { "No new or matching legacy history can be imported." }
        require(dao.fileCount() < 400 && dao.attemptCount() + planned.attempts.size <= 60_000 &&
            dao.sessionCount() + planned.sessions.size <= 40_000 && dao.answerBytes() + planned.answerBytes <= 12 * 1024 * 1024L) {
            "Legacy history has reached its local storage limit."
        }
        if (isNew) dao.insertSource(source)
        dao.insertSessions(planned.sessions)
        dao.insertAttempts(planned.attempts)
        dao.insertMarks(planned.marks)
        dao.insertFile(LegacyImportFile(preview.sourceFileSha256, source.id, importedAtMs))
        LegacyImportReceipt(source.id, false, planned.sessions.size, planned.attempts.size, planned.marks.size,
            planned.unchanged, planned.conflicting)
    }
}

internal data class LegacyImportPlan(
    val sessions: List<LegacyImportSessionRow>, val attempts: List<LegacyImportAttemptRow>,
    val marks: List<LegacyImportStudyMarkRow>, val unchanged: Int, val conflicting: Int,
) {
    val answerBytes: Long get() = attempts.sumOf {
        it.expected.toByteArray(Charsets.UTF_8).size.toLong() + it.submitted.toByteArray(Charsets.UTF_8).size
    }
}

internal fun planLegacyImport(
    preview: LegacyImportPreview, sourceId: String, savedSessions: List<LegacyImportSessionRow>,
    savedAttempts: List<LegacyImportAttemptRow>, savedMarks: Set<String>,
): LegacyImportPlan {
    val sessionsById = savedSessions.associateBy { it.oldId }.toMutableMap()
    val orphanAttemptsByParent = savedAttempts.groupBy { it.oldSessionId }
    val attemptsById = savedAttempts.associateBy { it.oldId }.toMutableMap()
    val marksByCountry = savedMarks.toMutableSet()
    val sessions = mutableListOf<LegacyImportSessionRow>()
    val attempts = mutableListOf<LegacyImportAttemptRow>()
    val marks = mutableListOf<LegacyImportStudyMarkRow>()
    val blockedSessionIds = hashSetOf<String>()
    var unchanged = 0
    var conflicting = 0
    for (session in preview.sessions) {
        val row = LegacyImportSessionRow(sourceId, session.oldId, session.mode.name, sortedRegions(session.continents),
            session.total, session.correct, session.legacyScore, session.legacyStreak, session.durationMs, session.endedAtUtc)
        val saved = sessionsById[row.oldId]
        when {
            saved == row -> unchanged++
            saved != null || orphanAttemptsByParent[row.oldId].orEmpty().any {
                it.mode != row.mode || it.continentsJson != row.continentsJson
            } -> { conflicting++; blockedSessionIds.add(row.oldId) }
            else -> { sessions.add(row); sessionsById[row.oldId] = row }
        }
    }
    for (attempt in preview.attempts) {
        val row = LegacyImportAttemptRow(sourceId, attempt.oldId, attempt.oldSessionId, attempt.mode.name,
            sortedRegions(attempt.continents), attempt.countryCode, attempt.submitted, attempt.expected, attempt.correct,
            attempt.responseMs, attempt.answeredAtUtc)
        val saved = attemptsById[row.oldId]
        val parent = sessionsById[row.oldSessionId]
        when {
            saved == row -> unchanged++
            saved != null || row.oldSessionId in blockedSessionIds ||
                parent != null && (parent.mode != row.mode || parent.continentsJson != row.continentsJson) -> conflicting++
            else -> { attempts.add(row); attemptsById[row.oldId] = row }
        }
    }
    for (mark in preview.exposures) {
        if (marksByCountry.add(mark.countryCode)) marks.add(LegacyImportStudyMarkRow(sourceId, mark.countryCode))
        else unchanged++
    }
    return LegacyImportPlan(sessions, attempts, marks, unchanged, conflicting)
}

private fun sortedRegions(continents: List<String>): String {
    require(continents.size == continents.toSet().size && legacyContinents.containsAll(continents))
    return continents.sorted().joinToString(",", prefix = "[", postfix = "]") { "\"$it\"" }
}

internal val legacyImportDigest = Regex("[0-9a-f]{64}")
internal val legacyImportId = Regex("[A-Za-z0-9._\\-]{1,128}")
internal val legacyImportUtc = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z""")
internal val legacyImportModes = setOf(PracticeMode.FIND_COUNTRY.name, PracticeMode.NAME_HIGHLIGHT.name,
    PracticeMode.CAPITAL_MATCH.name, PracticeMode.FIND_CAPITAL.name, PracticeMode.FLAG_TO_COUNTRY.name,
    PracticeMode.COUNTRY_TO_FLAG.name, PracticeMode.FLAG_ON_MAP.name)
