package com.ryaneid.atlascraft.nativev2.data

import android.content.res.AssetManager
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.canonicalSkillId
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatureId
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Callable
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class ProgressDisclosure(
    val displayName: Boolean = false,
    val exactTimestamps: Boolean = false,
    val answerText: Boolean = false,
    val setLabels: Boolean = false,
)

internal data class ProgressCounts(val facts: Int, val attempts: Int, val skills: Int, val sets: Int)

private val progressTables = linkedMapOf(
    "study_facts" to listOf("skill_id", "subject_id", "introduced_day", "introduced_at_utc"),
    "attempts" to listOf("activity_day", "day_basis", "source", "subject_id", "skill_id", "session_mode",
        "question_mode", "answer_format", "outcome", "assisted", "points", "response_ms", "answered_at_utc", "expected", "submitted"),
    "skill_review" to listOf("skill_id", "subject_id", "correct_count", "incorrect_count", "streak", "interval_step",
        "due_day", "last_review_day", "last_qualified_day", "response_total_ms", "mastered_before"),
    "sets" to listOf("set_number", "label", "session_mode", "scope_keys", "requested_questions", "archived", "edited_day", "edited_at_utc"),
    "activity" to listOf("activity_day", "day_basis", "attempt_count", "correct_count", "xp_earned", "daily_assignments_completed"),
)
private const val format = "atlas-progress-v1"
private const val limit = 75_000
private const val maxTextBytes = 32 * 1024 * 1024

/** An allowlisted read-only projection, intentionally not a restorable backup. */
internal class ProgressExport(
    private val database: AtlasDatabase,
    private val assets: AssetManager,
    private val cacheDirectory: File,
    private val readDisplayName: suspend () -> String,
) {
    suspend fun counts(): ProgressCounts = withContext(Dispatchers.IO) {
        snapshot(::readProgressCounts)
    }

    /** Stage privately first: no provider sees content until serialization has succeeded. */
    suspend fun write(disclosure: ProgressDisclosure, openTarget: () -> OutputStream) = withContext(Dispatchers.IO) {
        val name = if (disclosure.displayName) readDisplayName() else null
        val edition = assets.open("geography-sources.json").bufferedReader().use { it.readText() }.let(::JSONObject)
        val assetDigests = linkedMapOf<String, String>()
        listOf("countries.json", "geography.json", "reference-map.json", "curated-landforms.json",
            "geography-sources.json", "highest-peaks.json", "wonders.json", "volcano-reference.json",
            "world-heritage.json", "places-to-visit.json", "regional-terrain-sites.json").forEach { path ->
            val digest = MessageDigest.getInstance("SHA-256")
            assets.open(path).use { input ->
                val block = ByteArray(8192)
                while (true) {
                    val n = input.read(block)
                    if (n < 0) break
                    digest.update(block, 0, n)
                }
            }
            assetDigests[path] = digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 255) }
        }
        val tables = snapshot { progressRows(it, disclosure) }
        val temp = File.createTempFile("atlascraft-progress-", ".zip", cacheDirectory)
        try {
            ZipOutputStream(temp.outputStream().buffered()).use { zip ->
                var written = 0L
                fun entry(name: String, text: String) {
                    val bytes = text.toByteArray(Charsets.UTF_8)
                    written += bytes.size
                    if (written > maxTextBytes) throw IOException("Progress export is too large.")
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
                val manifestTables = JSONObject()
                for ((key, columns) in progressTables) {
                    val rows = tables.getValue(key)
                    val values = JSONArray()
                    for (row in rows) {
                        require(row.size == columns.size)
                        values.put(JSONObject().apply {
                            columns.forEachIndexed { i, col -> put(col, row[i] ?: JSONObject.NULL) }
                        })
                    }
                    manifestTables.put(key, JSONObject()
                        .put("file", "$key.csv").put("columns", JSONArray(columns))
                        .put("count", rows.size).put("rows", values))
                    val csv = buildString {
                        append(columns.joinToString(",", transform = ::progressCsvCell)).append("\r\n")
                        rows.forEach { row ->
                            append(row.joinToString(",", transform = ::progressCsvCell)).append("\r\n")
                        }
                    }
                    entry("$key.csv", csv)
                }
                entry("manifest.json", JSONObject().put("format", format).put("restore_compatible", false)
                    .put("dataset", JSONObject().put("natural_earth", edition.getString("naturalEarth"))
                        .put("world_bank_year", edition.getInt("worldBankYear")).put("bundle_sha256", JSONObject(assetDigests)))
                    .put("disclosure", JSONObject().put("display_name", disclosure.displayName)
                        .put("exact_timestamps", disclosure.exactTimestamps).put("answer_text", disclosure.answerText)
                        .put("set_labels", disclosure.setLabels))
                    .put("profile", JSONObject().put("display_name", name ?: JSONObject.NULL))
                    .put("units", JSONObject().put("response_ms", "milliseconds").put("response_total_ms", "milliseconds")
                        .put("xp_earned", "AtlasCraft XP"))
                    .put("tables", manifestTables).toString())
            }
            openTarget().use { output -> temp.inputStream().use { input -> input.copyTo(output) } }
        } finally {
            temp.delete()
        }
        Unit
    }

    private fun <T> snapshot(block: (SupportSQLiteDatabase) -> T): T =
        database.runInTransaction(Callable { block(database.openHelper.readableDatabase) })
}

private fun readProgressCounts(db: SupportSQLiteDatabase): ProgressCounts {
    fun scalar(sql: String): Int = db.query(sql).use { cursor -> check(cursor.moveToFirst()); cursor.getInt(0) }
    fun distinct(table: String): Int = db.query("SELECT skillId FROM $table").use { rows ->
        buildSet { while (rows.moveToNext()) add(canonicalSkillId(rows.getString(0))) }.size
    }
    return ProgressCounts(distinct("skill_introduction"),
        scalar("""
            SELECT (SELECT COUNT(*) FROM practice_attempt) + (SELECT COUNT(*) FROM capital_attempt) +
                (SELECT COUNT(*) FROM skill_review r WHERE NOT EXISTS
                    (SELECT 1 FROM practice_attempt a WHERE a.sessionId=r.sessionId AND a.position=r.position))
        """.trimIndent()), distinct("skill_progress"), scalar("SELECT COUNT(*) FROM practice_set"))
}

private class ProgressDates {
    private val calendar = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
    private val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }

    fun date(ms: Long?): String? = ms?.let { calendar.format(Date(it)) }
    fun day(epochDay: Long?): String? = epochDay?.let { date(it * 86_400_000L) }
    fun time(ms: Long?, share: Boolean): String? = ms?.takeIf { share }?.let { timestamp.format(Date(it)) }
}

private data class DailyTotals(var attempts: Int = 0, var correct: Int = 0, var xp: Long = 0, var completed: Int = 0)

private fun progressRows(db: SupportSQLiteDatabase, share: ProgressDisclosure): Map<String, List<List<Any?>>> {
    val sizes = readProgressCounts(db)
    require(sizes.facts.toLong() + sizes.attempts + sizes.skills + sizes.sets <= limit) { "Progress export is too large." }
    val result = progressTables.keys.associateWith { mutableListOf<List<Any?>>() }
    val dates = ProgressDates()
    val daily = linkedMapOf<Pair<String?,String>, DailyTotals>()
    val intros = linkedMapOf<String, Long>()
    var answerBytes = 0L
    fun totals(date: String?, basis: String) = daily.getOrPut(date to basis) { DailyTotals() }
    fun add(key: String, vararg fields: Any?) {
        val rows = result.getValue(key)
        if (rows.size >= limit) throw IOException("Progress export is too large.")
        rows.add(fields.toList())
    }
    db.rows("SELECT skillId,introducedAt FROM skill_introduction ORDER BY introducedAt,skillId") {
        intros.putIfAbsent(canonicalSkillId(getString(0)), getLong(1))
    }
    for ((id,ms) in intros) add("study_facts", id, progressSubjectId(id), dates.date(ms), dates.time(ms, share.exactTimestamps))

    fun attempt(row: Cursor, source: String) = with(row) {
        val local = number(0)
        val ms = number(1)
        val d = dates.day(local) ?: dates.date(ms)
        val basis = if (local == null) "utc" else "recorded_local"
        val skill = string(2)?.let(::canonicalSkillId)
        val fallback = string(3)?.takeIf { it.length == 2 && it.all { c -> c in 'A'..'Z' } }?.let { "country.$it" }
        val mode = string(5)
        val answerFormat = PracticeMode.entries.firstOrNull { it.name == mode }?.answerKind?.name?.lowercase(Locale.ROOT)
        val outcome = string(6)
        val expected = string(10)
        val submitted = string(11)
        // Bound memory before adding to both the JSON and CSV representations.
        answerBytes += (expected?.length ?: 0) + (submitted?.length ?: 0)
        if (answerBytes > maxTextBytes / 4) throw IOException("Progress answers are too large to export.")
        val bucket = totals(d, basis)
        bucket.attempts++
        if (outcome == "CORRECT") bucket.correct++
        add("attempts", d, basis, source, progressSubjectId(skill) ?: fallback, skill, string(4), mode, answerFormat,
            outcome, boolean(7), number(8), number(9), dates.time(ms, share.exactTimestamps), expected, submitted)
    }
    val expectedMain = if (share.answerText) "COALESCE(r.expected,a.expected)" else "NULL"
    val submittedMain = if (share.answerText) "CASE WHEN r.sessionId IS NOT NULL THEN r.submitted ELSE a.submitted END" else "NULL"
    val expected = if (share.answerText) "expected" else "NULL"
    val submitted = if (share.answerText) "submitted" else "NULL"
    db.rows("""
        SELECT r.localDay,a.answeredAt,r.skillId,a.targetCode,s.mode,r.questionMode,
         COALESCE(r.outcome,CASE a.correct WHEN 1 THEN 'CORRECT' ELSE 'INCORRECT' END),
         r.assisted,a.points,a.responseMs,$expectedMain,$submittedMain
        FROM practice_attempt a LEFT JOIN skill_review r ON r.sessionId=a.sessionId AND r.position=a.position
        LEFT JOIN practice_session s ON s.id=a.sessionId ORDER BY a.answeredAt,a.sessionId,a.position
    """.trimIndent()) { attempt(this, "native_practice") }
    db.rows("""
        SELECT r.localDay,r.answeredAt,r.skillId,NULL,s.mode,r.questionMode,r.outcome,r.assisted,
         NULL,r.responseMs,$expected,$submitted FROM skill_review r LEFT JOIN practice_session s ON s.id=r.sessionId
        WHERE NOT EXISTS(SELECT 1 FROM practice_attempt a WHERE a.sessionId=r.sessionId AND a.position=r.position)
        ORDER BY r.answeredAt,r.sessionId,r.position
    """.trimIndent()) { attempt(this, "native_review_only") }
    db.rows("""
        SELECT NULL,answeredAt,skillId,NULL,NULL,NULL,
         CASE correct WHEN 1 THEN 'CORRECT' ELSE 'INCORRECT' END,NULL,NULL,NULL,$expected,$submitted
        FROM capital_attempt ORDER BY answeredAt,id
    """.trimIndent()) { attempt(this, "legacy_native_capital") }

    // A canonical row wins over any migrated alias; without one, select the least
    // advanced alias deterministically rather than counting duplicate evidence.
    val seen = hashSetOf<String>()
    db.rows("""SELECT skillId,correct,incorrect,streak,intervalStep,dueDay,lastReviewDay,lastQualifiedDay,responseTotalMs,
        masteredBefore FROM skill_progress ORDER BY intervalStep,dueDay,skillId""") {
        val raw = getString(0)
        val id = canonicalSkillId(raw)
        if (id == raw && seen.add(id)) add("skill_review", id, progressSubjectId(id), number(1), number(2), number(3),
            number(4), dates.day(number(5)), dates.day(number(6)), dates.day(number(7)), number(8), boolean(9))
    }
    db.rows("""SELECT skillId,correct,incorrect,streak,intervalStep,dueDay,lastReviewDay,lastQualifiedDay,responseTotalMs,
        masteredBefore FROM skill_progress ORDER BY intervalStep,dueDay,skillId""") {
        val id = canonicalSkillId(getString(0))
        if (seen.add(id)) add("skill_review", id, progressSubjectId(id), number(1), number(2), number(3),
            number(4), dates.day(number(5)), dates.day(number(6)), dates.day(number(7)), number(8), boolean(9))
    }
    var setNumber = 0
    val label = if (share.setLabels) "name" else "NULL"
    db.rows("SELECT $label,mode,scopeKeys,length,archived,editedAt FROM practice_set ORDER BY editedAt,id") {
        val ms = number(5)
        val stored = JSONArray(getString(2))
        val keys = (0 until stored.length()).mapNotNull { i ->
            stored.optString(i).takeIf { k -> k.substringBefore(':') in setOf("c", "r", "m", "f", "d", "t", "i") }
                ?.let { if (it.startsWith("i:")) "i:" + canonicalFeatureId(it.substringAfter(':')) else it }
        }.distinct()
        add("sets", ++setNumber, string(0), string(1), JSONArray(keys), number(3)?.takeIf { it > 0 },
            boolean(4), dates.date(ms), dates.time(ms, share.exactTimestamps))
    }
    db.rows("SELECT day,SUM(xp) FROM daily_reward GROUP BY day ORDER BY day") {
        totals(dates.day(number(0)), "recorded_local").xp = getLong(1)
    }
    db.rows("SELECT day,COUNT(*) FROM daily_assignment WHERE endedAt IS NOT NULL GROUP BY day ORDER BY day") {
        totals(dates.day(number(0)), "recorded_local").completed = getInt(1)
    }
    daily.entries.sortedWith(compareBy({ it.key.first }, { it.key.second })).forEach { (key,value) ->
        add("activity", key.first, key.second, value.attempts, value.correct, value.xp, value.completed)
    }
    return result
}

private inline fun SupportSQLiteDatabase.rows(sql: String, read: Cursor.() -> Unit) {
    query(sql).use { cursor -> while (cursor.moveToNext()) cursor.read() }
}

private fun Cursor.number(index: Int): Long? = if (isNull(index)) null else getLong(index)
private fun Cursor.string(index: Int): String? = if (isNull(index)) null else getString(index)
private fun Cursor.boolean(index: Int): Boolean? = number(index)?.let { it != 0L }

internal fun progressSubjectId(skill: String?): String? =
    skill?.takeIf { it.startsWith("country.") || it.startsWith("feature.") }
        ?.takeIf { it.count { ch -> ch == '.' } >= 2 }?.substringBeforeLast('.')

internal fun progressCsvCell(value: Any?): String {
    if (value == null) return ""
    if (value is Number || value is Boolean) return value.toString()
    val input = value.toString()
    val head = input.dropWhile { it.isWhitespace() || it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }
    val startsFormula = head.firstOrNull()?.let { it in "=+-@＝＋－＠" } == true
    val startsControl = input.firstOrNull()?.let { it in "\r\n\t" } == true
    val safe = if (startsFormula || startsControl) "'$input" else input
    return "\"" + safe.replace("\"", "\"\"") + "\""
}
