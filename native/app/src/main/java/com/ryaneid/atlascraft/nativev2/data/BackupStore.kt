package com.ryaneid.atlascraft.nativev2.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.dailyGoals
import com.ryaneid.atlascraft.nativev2.ui.questionSnapshot
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.concurrent.Callable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val backupTables = listOf(
    "skill_introduction", "capital_attempt", "practice_set", "practice_session", "practice_attempt",
    "skill_progress", "skill_review", "daily_assignment", "daily_reward",
)
private const val maximumBytes = 24 * 1024 * 1024
private const val format = "AtlasCraft backup"
private val pathCommands = Regex("^[MLZ0-9., +\\-]*$")

class BackupPreview internal constructor(
    val profile: BackupProfile,
    val roundCount: Int,
    val setCount: Int,
    internal val tables: Map<String, List<ContentValues>>,
)

class BackupStore(
    private val database: AtlasDatabase,
    private val readProfile: suspend () -> BackupProfile,
    private val writeProfile: suspend (BackupProfile) -> Unit,
) {
    private val lock = Mutex()

    suspend fun export(output: OutputStream) = withContext(Dispatchers.IO) {
        lock.withLock {
            check(applyPending())
            val profile = readProfile()
            val payload = inTransaction { db ->
                val tables = JSONObject()
                for (table in backupTables) {
                    val columns = db.columns(table)
                    val rows = JSONArray()
                    db.query("SELECT * FROM $table ORDER BY ${columns.joinToString(",") { it.name }}").use { cursor ->
                        while (cursor.moveToNext()) {
                            rows.put(JSONArray().apply {
                                columns.forEach { column ->
                                    val index = cursor.getColumnIndexOrThrow(column.name)
                                    put(when (cursor.getType(index)) {
                                        Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                                        Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                                        Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
                                        else -> error("Unsupported backup value")
                                    })
                                }
                            })
                        }
                    }
                    tables.put(table, JSONObject().put("fields", JSONArray(columns.map { it.name })).put("rows", rows))
                }
                JSONObject().put("profile", encodeProfile(profile)).put("tables", tables).toString()
            }
            val document = JSONObject().put("format", format).put("version", 1)
                .put("sha256", digest(payload)).put("payload", payload).toString().toByteArray(Charsets.UTF_8)
            require(document.size <= maximumBytes) { "Backup exceeds the supported size." }
            output.write(document)
            output.flush()
        }
    }

    suspend fun preview(input: InputStream): BackupPreview = withContext(Dispatchers.IO) {
        val document = JSONObject(input.readBounded())
        require(document.getString("format") == format && document.getInt("version") == 1) { "Unsupported backup format." }
        val payload = document.getString("payload")
        require(digest(payload) == document.getString("sha256")) { "The backup checksum does not match." }
        val content = JSONObject(payload)
        val profile = decodeProfile(content.getJSONObject("profile"))
        val tables = content.getJSONObject("tables")
        require(tables.keys().asSequence().toSet() == backupTables.toSet()) { "Unexpected backup tables." }
        val db = database.openHelper.readableDatabase
        val parsed = backupTables.associateWith { table ->
            val encoded = tables.getJSONObject(table)
            val columns = db.columns(table)
            val fields = encoded.getJSONArray("fields")
            require(fields.length() == columns.size && columns.indices.all { fields.getString(it) == columns[it].name }) {
                "The backup database layout is incompatible."
            }
            val rows = encoded.getJSONArray("rows")
            List(rows.length()) { position ->
                val row = rows.getJSONArray(position)
                require(row.length() == columns.size) { "Incomplete backup row." }
                ContentValues(columns.size).apply {
                    columns.forEachIndexed { index, column -> putChecked(column, row.get(index)) }
                    validate(table, this)
                }
            }
        }
        require(parsed.getValue("practice_session").count { it.getAsLong("endedAt") == null } <= 1) {
            "The backup has multiple active rounds."
        }
        BackupPreview(profile, parsed.getValue("practice_session").size,
            parsed.getValue("practice_set").count { it.getAsInteger("archived") == 0 }, parsed)
    }

    suspend fun restore(backup: BackupPreview): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            check(applyPending())
            inTransaction { db ->
                backupTables.asReversed().forEach { db.execSQL("DELETE FROM $it") }
                for (table in backupTables) {
                    backup.tables.getValue(table).forEach { values -> db.insert(table, SQLiteDatabase.CONFLICT_ABORT, values) }
                }
                db.query("PRAGMA foreign_key_check").use { require(!it.moveToFirst()) { "Invalid backup relationships." } }
                val journal = ContentValues().apply {
                    put("id", 1)
                    put("profile", encodeProfile(backup.profile).toString())
                }
                db.insert("restore_journal", SQLiteDatabase.CONFLICT_REPLACE, journal)
            }
            applyPending()
        }
    }

    suspend fun recover(): Boolean = withContext(Dispatchers.IO) { lock.withLock { applyPending() } }

    private suspend fun applyPending(): Boolean {
        val row = database.openHelper.readableDatabase.query("SELECT profile FROM restore_journal WHERE id = 1").use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: return true
        try {
            writeProfile(decodeProfile(JSONObject(row)))
        } catch (_: IOException) {
            return false
        }
        inTransaction { it.execSQL("DELETE FROM restore_journal WHERE id = 1") }
        return true
    }

    private fun <T> inTransaction(block: (SupportSQLiteDatabase) -> T): T =
        database.runInTransaction(Callable { block(database.openHelper.writableDatabase) })
}

private data class Column(val name: String, val type: String, val required: Boolean)

private fun SupportSQLiteDatabase.columns(table: String): List<Column> = query("PRAGMA table_info($table)").use { cursor ->
    buildList {
        while (cursor.moveToNext()) add(Column(cursor.getString(1), cursor.getString(2), cursor.getInt(3) == 1))
    }
}

private fun ContentValues.putChecked(column: Column, value: Any) {
    val name = column.name
    if (value === JSONObject.NULL) {
        require(!column.required) { "Missing required backup data." }
        putNull(name)
        return
    }
    when (column.type) {
        "INTEGER" -> {
            require(value is Int || value is Long) { "Invalid number in backup." }
            put(name, (value as Number).toLong())
        }
        "REAL" -> {
            require(value is Number && value.toDouble().isFinite()) { "Invalid number in backup." }
            put(name, value.toDouble())
        }
        "TEXT" -> {
            require(value is String && value.length <= 2_000_000) { "Invalid text in backup." }
            put(name, value)
        }
        else -> error("Unsupported backup column")
    }
}

private fun validate(table: String, row: ContentValues) {
    when (table) {
        "practice_set", "practice_session" -> {
            require(PracticeMode.entries.any { it.name == row.getAsString("mode") })
            val scopes = JSONArray(row.getAsString("scopeKeys"))
            repeat(scopes.length()) { require(scopes.getString(it).length in 1..100) }
            if (table == "practice_set") {
                require(row.getAsString("name").length in 1..60)
                require(row.getAsInteger("length") in listOf(0, 10, 20))
            } else {
                val count = row.getAsInteger("total")
                require(count in 1..4000 && row.getAsInteger("position") in 0..count && row.getAsInteger("correct") in 0..count)
                validateQuestions(row.getAsString("questions"), count)
            }
        }
        "daily_assignment" -> {
            require(DailyKind.entries.any { it.name == row.getAsString("kind") })
            require(row.getAsInteger("target") in dailyGoals)
            val entries = JSONArray(row.getAsString("introductionCodes"))
            require(row.getAsInteger("guidedCount") in 0..entries.length())
            validateQuestions(row.getAsString("questions"))
        }
        "skill_review" -> require(RecallOutcome.entries.any { it.name == row.getAsString("outcome") })
        "skill_progress" -> require(row.getAsInteger("intervalStep") in -1..6)
        "daily_reward" -> require(row.getAsInteger("xp") in 0..1000)
    }
}

private fun validateQuestions(encoded: String, count: Int? = null) {
    val questions = questionSnapshot(encoded)
    require(questions.length() in 1..4000 && (count == null || count == questions.length()))
    repeat(questions.length()) { index ->
        val q = questions.getJSONObject(index)
        require(PracticeMode.entries.any { it.name == q.getString("mode") })
        require(q.getString("skill").length in 1..250)
        require(q.getString("prompt").isNotBlank())
        q.getString("answer")
        q.getString("label")
        val choices = q.getJSONArray("choices")
        require(choices.length() <= 12)
        repeat(choices.length()) {
            choices.getJSONObject(it).getString("value")
            choices.getJSONObject(it).getString("label")
        }
        q.optJSONArray("locations")?.let { locations ->
            require(locations.length() <= 4)
            repeat(locations.length()) {
                val point = locations.getJSONArray(it)
                require(point.length() == 9 && (2..7).all { field -> point.getDouble(field).isFinite() })
                require(point.getDouble(6) > 0 && point.getDouble(7) > 0)
                require(pathCommands.matches(point.getString(8)))
            }
        }
    }
}

private fun encodeProfile(backup: BackupProfile) = JSONObject().apply {
    put("name", backup.profile.name)
    put("theme", backup.profile.theme.name)
    put("sound", backup.profile.quizSound)
    put("advance", backup.profile.autoAdvance)
    put("goal", backup.profile.dailyGoal)
    put("reminder", backup.profile.reminderMinute)
    put("notifiedDay", backup.notifiedDay)
}

private fun decodeProfile(profile: JSONObject): BackupProfile {
    val name = profile.getString("name")
    val goal = profile.getInt("goal")
    val minute = if (profile.isNull("reminder")) null else profile.getInt("reminder")
    require(name.isNotBlank() && name.length <= 32 && goal in dailyGoals && (minute == null || minute in 0..1439))
    return BackupProfile(
        ProfilePreferences(name, ThemeChoice.valueOf(profile.getString("theme")), profile.getBoolean("sound"),
            profile.getBoolean("advance"), goal, minute),
        if (profile.isNull("notifiedDay")) null else profile.getLong("notifiedDay"),
    )
}

private fun InputStream.readBounded(): String {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        require(bytes.size() + read <= maximumBytes) { "Backup exceeds the supported size." }
        bytes.write(buffer, 0, read)
    }
    return bytes.toString(Charsets.UTF_8.name())
}

private fun digest(text: String): String = MessageDigest.getInstance("SHA-256")
    .digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { byte -> (byte.toInt() and 0xff).toString(16).padStart(2, '0') }
