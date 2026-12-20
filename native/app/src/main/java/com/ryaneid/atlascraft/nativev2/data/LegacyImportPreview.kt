package com.ryaneid.atlascraft.nativev2.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray

internal enum class LegacyRowIssue {
    UNSUPPORTED_SESSION_MODE, UNSUPPORTED_ATTEMPT_MODE, UNKNOWN_COUNTRY,
    INVALID_SESSION, INVALID_ATTEMPT, INVALID_STUDY_MARK, CONFLICTING_SESSION,
}
internal data class LegacySession(
    val oldId: String, val mode: PracticeMode, val continents: List<String>, val total: Int,
    val correct: Int, val legacyScore: Int, val legacyStreak: Int, val durationMs: Long, val endedAtUtc: String,
)
internal data class LegacyAttempt(
    val oldId: String, val oldSessionId: String, val mode: PracticeMode, val continents: List<String>,
    val countryCode: String, val submitted: String, val expected: String, val correct: Boolean,
    val responseMs: Long, val answeredAtUtc: String, val withoutCompletedSession: Boolean,
)
internal data class LegacyStudyMark(val countryCode: String)
internal data class LegacyImportPreview(
    val sourceFileSha256: String, val legacyProfileCreatedAtUtc: String,
    val sessions: List<LegacySession>, val attempts: List<LegacyAttempt>,
    val exposures: List<LegacyStudyMark>, val legacyAchievementCount: Int,
    val skipped: Map<LegacyRowIssue, Int>,
) {
    // Avoid accidental crash-report inclusion of answers, source IDs, or chronology.
    override fun toString(): String =
        "LegacyImportPreview(sessions=${sessions.size}, attempts=${attempts.size}, exposureMarks=${exposures.size})"
}

/** Scratch database only. No native profile, Room, or learning mutations. */
internal class LegacyImportPreviewer(
    private val cacheDirectory: File, private val nativeCountryCodes: Set<String>,
    private val inputLimitBytes: Int = 8 * 1024 * 1024,
) {
    init { require(inputLimitBytes in 100..(8 * 1024 * 1024)) }

    suspend fun preview(input: InputStream): LegacyImportPreview = withContext(Dispatchers.IO) {
        val scratch = File.createTempFile("atlas-legacy-preview-", ".sqlite", cacheDirectory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val header = ByteArray(100)
            var length = 0
            scratch.outputStream().buffered().use { target ->
                val bytes = ByteArray(8192)
                while (true) {
                    ensureActive()
                    val read = input.read(bytes)
                    if (read < 0) break
                    // Avoid spinning if a custom InputStream returns a zero-byte read.
                    val n = if (read == 0) {
                        val char = input.read()
                        if (char < 0) break
                        bytes[0] = char.toByte()
                        1
                    } else read
                    require(length + n <= inputLimitBytes) { "Legacy file exceeds the preview size limit." }
                    if (length < header.size) bytes.copyInto(header, length, 0, n.coerceAtMost(header.size - length))
                    digest.update(bytes, 0, n)
                    target.write(bytes, 0, n)
                    length += n
                }
            }
            require(length >= header.size &&
                header.copyOfRange(0, 16).contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)) &&
                header[18] == 1.toByte() && header[19] == 1.toByte()) {
                "Choose an original AtlasCraft SQLite export."
            }
            // No provider file is opened by native SQLite. Disable localized
            // collation registration and use an actual read-only native handle.
            SQLiteDatabase.openDatabase(scratch.path, null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { db ->
                val sha = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
                inspect(db, sha, nativeCountryCodes) { ensureActive() }
            }
        } catch (_: android.database.sqlite.SQLiteException) {
            // Native exceptions can contain storage paths or values; don't
            // propagate them to UI or logs.
            throw IllegalArgumentException("The legacy database could not be read.")
        } finally {
            // SQLite never receives write access to the staged file.
            scratch.delete()
        }
    }
}

internal fun legacyMode(mode: String?, subMode: String?): PracticeMode? = when (mode to subMode) {
    "countries" to "map_find" -> PracticeMode.FIND_COUNTRY
    "countries" to "map_identify" -> PracticeMode.NAME_HIGHLIGHT
    "capitals" to "choice" -> PracticeMode.CAPITAL_MATCH
    "capitals" to "map_find_capital" -> PracticeMode.FIND_CAPITAL
    "flags" to "flag_to_country" -> PracticeMode.FLAG_TO_COUNTRY
    "flags" to "country_to_flag" -> PracticeMode.COUNTRY_TO_FLAG
    "flags" to "flag_to_map" -> PracticeMode.FLAG_ON_MAP
    else -> null
}

private val columns = mapOf(
    "profiles" to "id:I username:T avatar_id:T theme:T sound_enabled:I created_at:T updated_at:T",
    "sessions" to "id:T mode:T sub_mode:T regions_json:T total_questions:I correct_count:I score:I streak_max:I duration_ms:I created_at:T",
    "attempts" to "id:T session_id:T mode:T sub_mode:T regions_json:T country_iso:T country_name:T prompt_label:T user_answer:T expected_answer:T is_correct:I response_ms:I created_at:T",
    "country_mastery" to "country_iso:T countries_correct:I countries_attempts:I capitals_correct:I capitals_attempts:I flags_correct:I flags_attempts:I learned_in_study:I last_practiced_at:T",
    "achievements" to "badge_id:T unlocked_at:T",
).mapValues { (_, raw) -> raw.split(' ').associate { it.substringBefore(':') to (if (it.endsWith(":T")) "TEXT" else "INTEGER") } }

internal val legacyContinents = setOf("Africa", "Asia", "Europe", "North America", "South America", "Oceania")
private const val maxRows = 30_000
internal const val maxLegacyDurationMs = 7 * 24 * 60 * 60 * 1000L
internal const val maxLegacyAnswerBytes = 512
private val instantPattern = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z""")

private fun inspect(db: SQLiteDatabase, sha: String, countryCodes: Set<String>, checkCancellation: () -> Unit): LegacyImportPreview {
    require(db.isReadOnly)
    require(db.version == 0) { "Unrecognized legacy schema version." }
    val definitions = mutableSetOf<String>()
    db.rawQuery("SELECT name, type, sql FROM sqlite_master LIMIT 65", null).use { rows ->
        var count = 0
        while (rows.moveToNext()) {
            require(++count <= 64) { "Unexpected legacy schema objects." }
            val name = rows.getString(0)
            val type = rows.getString(1)
            val sqlPrefix = rows.getString(2)?.take(32)?.trimStart()
            when {
                type == "table" && name in columns &&
                    sqlPrefix?.startsWith("CREATE TABLE", ignoreCase = true) == true -> definitions.add(name)
                type == "table" && name == "android_metadata" -> Unit
                type == "index" && (name.startsWith("sqlite_autoindex_") ||
                    name in setOf("idx_attempts_created", "idx_attempts_mode", "idx_sessions_created")) -> Unit
                else -> throw IllegalArgumentException("Unexpected legacy schema object.")
            }
        }
    }
    require(definitions == columns.keys) { "Legacy tables were missing." }
    for ((table, expected) in columns) {
        val fields = mutableMapOf<String, String>()
        // Only fixed compile-time table tokens reach SQLite.
        db.rawQuery("PRAGMA table_info($table)", null).use { rows ->
            while (rows.moveToNext()) {
                require(fields.size < 32) { "Unexpected legacy columns." }
                fields[rows.getString(1)] = rows.getString(2).uppercase(Locale.ROOT)
            }
        }
        require(fields == expected) { "Unsupported legacy table layout." }
    }
    val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }
    fun validInstant(s: String?): String? {
        if (s == null || !instantPattern.matches(s)) return null
        val pos = ParsePosition(0)
        val date = timestamp.parse(s, pos) ?: return null
        return s.takeIf { pos.index == s.length && date.time >= 0 }
    }
    val profile = db.rawQuery("SELECT id,substr(created_at,1,25) FROM profiles LIMIT 2", null).use { rows ->
        require(rows.moveToFirst() && rows.integer(0) == 1L) { "Unsupported legacy profile." }
        val created = validInstant(rows.text(1))
        require(created != null && !rows.moveToNext()) { "Expected one valid legacy profile." }
        created
    }
    val issues = mutableMapOf<LegacyRowIssue, Int>()
    fun skip(issue: LegacyRowIssue) { issues[issue] = (issues[issue] ?: 0) + 1 }
    val sessions = mutableListOf<LegacySession>()
    val attempts = mutableListOf<LegacyAttempt>()
    val exposures = mutableListOf<LegacyStudyMark>()
    val knownSessionIds = hashSetOf<String>()
    // Project bounded substrings in SQLite. In particular, don't fetch private
    // usernames, labels, mastery counters or the historical award names.
    db.scan("""
        SELECT substr(id,1,129),substr(mode,1,33),substr(sub_mode,1,33),substr(regions_json,1,513),
               total_questions,correct_count,score,streak_max,duration_ms,substr(created_at,1,25)
        FROM sessions ORDER BY id
    """.trimIndent(), checkCancellation) {
        val id = text(0)?.takeIf { it.isSafeId() }
        if (id != null) knownSessionIds.add(id)
        val mode = legacyMode(text(1), text(2))
        val regions = legacyRegions(text(3))
        val total = integer(4)?.takeIf { it in 1..195 }?.toInt()
        val correct = integer(5)
        val score = integer(6)?.takeIf { it in 0..Int.MAX_VALUE.toLong() }?.toInt()
        val streak = integer(7)
        val duration = integer(8)?.takeIf { it in 0..maxLegacyDurationMs }
        val end = validInstant(text(9))
        when {
            mode == null -> skip(LegacyRowIssue.UNSUPPORTED_SESSION_MODE)
            id == null || regions == null || total == null || correct == null || correct !in 0..total.toLong() ||
                score == null || streak == null || streak !in 0..correct || duration == null || end == null ->
                skip(LegacyRowIssue.INVALID_SESSION)
            else -> sessions.add(LegacySession(id, mode, regions, total, correct.toInt(), score, streak.toInt(), duration, end))
        }
    }
    val sessionsById = sessions.associateBy(LegacySession::oldId)
    var answerTotal = 0
    db.scan("""
        SELECT substr(id,1,129),substr(session_id,1,129),substr(mode,1,33),substr(sub_mode,1,33),
               substr(regions_json,1,513),substr(country_iso,1,4),substr(user_answer,1,513),
               substr(expected_answer,1,513),is_correct,response_ms,substr(created_at,1,25)
        FROM attempts ORDER BY id
    """.trimIndent(), checkCancellation) {
        val id = text(0)?.takeIf { it.isSafeId() }
        val session = text(1)?.takeIf { it.isSafeId() }
        val mode = legacyMode(text(2), text(3))
        val regions = legacyRegions(text(4))
        val country = legacyCountryCode(text(5), countryCodes)
        val submitted = text(6)?.takeIf { it.toByteArray(Charsets.UTF_8).size <= maxLegacyAnswerBytes }
        val expected = text(7)?.takeIf { it.isNotBlank() && it.toByteArray(Charsets.UTF_8).size <= maxLegacyAnswerBytes }
        val correct = integer(8)?.takeIf { it == 0L || it == 1L }
        val duration = integer(9)?.takeIf { it in 0..maxLegacyDurationMs }
        val time = validInstant(text(10))
        val existing = session?.let(sessionsById::get)
        when {
            mode == null -> skip(LegacyRowIssue.UNSUPPORTED_ATTEMPT_MODE)
            country == null -> skip(LegacyRowIssue.UNKNOWN_COUNTRY)
            id == null || session == null || regions == null || submitted == null || expected == null || correct == null ||
                duration == null || time == null -> skip(LegacyRowIssue.INVALID_ATTEMPT)
            existing == null && session in knownSessionIds || existing != null &&
                (existing.mode != mode || existing.continents.toSet() != regions.toSet()) -> skip(LegacyRowIssue.CONFLICTING_SESSION)
            else -> {
                answerTotal += submitted.toByteArray(Charsets.UTF_8).size + expected.toByteArray(Charsets.UTF_8).size
                require(answerTotal <= 3 * 1024 * 1024) { "Legacy answer history exceeds the preview size limit." }
                attempts.add(LegacyAttempt(id, session, mode, regions, country, submitted, expected,
                    correct == 1L, duration, time, existing == null))
            }
        }
    }
    db.scan("SELECT substr(country_iso,1,4), learned_in_study FROM country_mastery ORDER BY country_iso", checkCancellation) {
        val learned = integer(1)
        if (learned == 1L) {
            val code = legacyCountryCode(text(0), countryCodes)
            if (code == null) skip(LegacyRowIssue.UNKNOWN_COUNTRY) else exposures.add(LegacyStudyMark(code))
        } else if (learned != 0L) skip(LegacyRowIssue.INVALID_STUDY_MARK)
    }
    val awards = db.rawQuery("SELECT COUNT(*) FROM achievements", null).use { rows ->
        require(rows.moveToFirst())
        rows.getLong(0).also { require(it in 0..maxRows.toLong()) { "Too many legacy awards to preview." } }.toInt()
    }
    return LegacyImportPreview(sha, profile, sessions, attempts, exposures.distinct(), awards, issues.toMap())
}

private inline fun SQLiteDatabase.scan(sql: String, checkCancellation: () -> Unit, row: Cursor.() -> Unit) {
    rawQuery("$sql LIMIT ${maxRows + 1}", null).use { cursor ->
        var seen = 0
        while (cursor.moveToNext()) {
            checkCancellation()
            require(++seen <= maxRows) { "Too many legacy rows to preview." }
            cursor.row()
        }
    }
}

private fun Cursor.text(index: Int): String? = if (getType(index) == Cursor.FIELD_TYPE_STRING) getString(index) else null
private fun Cursor.integer(index: Int): Long? = if (getType(index) == Cursor.FIELD_TYPE_INTEGER) getLong(index) else null
private fun String.isSafeId() = legacyImportId.matches(this)

internal fun legacyRegions(value: String?): List<String>? {
    if (value == null || value.length > 512) return null
    val json = runCatching { JSONArray(value) }.getOrNull() ?: return null
    if (json.length() > legacyContinents.size) return null
    val regions = (0 until json.length()).map { json.opt(it) as? String ?: return null }
    return regions.takeIf { it.toSet().size == it.size && legacyContinents.containsAll(it) }
}
