package com.ryaneid.atlascraft.nativev2.data

import android.content.ContentValues

internal val legacyImportBackupLimits = mapOf(
    "legacy_import_source" to 20,
    "legacy_import_file" to 400,
    "legacy_import_session" to 40_000,
    "legacy_import_attempt" to 60_000,
    "legacy_import_study_mark" to (195 * 20),
)

internal fun validateLegacyBackupRow(table: String, row: ContentValues) {
    fun id(key: String) = require(legacyImportId.matches(row.getAsString(key).orEmpty()))
    fun instant(key: String) = require(legacyImportUtc.matches(row.getAsString(key).orEmpty()))
    fun number(key: String, range: LongRange) = require(row.getAsLong(key)?.let { it in range } == true)
    fun code() = require(isKnownLegacyCode(row.getAsString("countryCode")))
    fun common() {
        id("oldId")
        require(row.getAsString("mode") in legacyImportModes)
        require(legacyRegions(row.getAsString("continentsJson")) != null)
    }
    if (table == "legacy_import_source") id("id") else id("sourceId")
    when (table) {
        "legacy_import_source" -> {
            instant("originalProfileUtc")
            number("registeredAtMs", 0L..Long.MAX_VALUE)
        }
        "legacy_import_file" -> {
            require(legacyImportDigest.matches(row.getAsString("sha256").orEmpty()))
            number("importedAtMs", 0L..Long.MAX_VALUE)
        }
        "legacy_import_session" -> {
            common()
            instant("endedAtUtc")
            number("total", 1L..195)
            number("correct", 0L..(row.getAsLong("total") ?: 0L))
            number("historicalScore", 0L..Int.MAX_VALUE.toLong())
            number("historicalStreak", 0L..(row.getAsLong("correct") ?: 0L))
            number("durationMs", 0L..maxLegacyDurationMs)
        }
        "legacy_import_attempt" -> {
            common()
            id("oldSessionId")
            instant("answeredAtUtc")
            code()
            number("correct", 0L..1)
            number("responseMs", 0L..maxLegacyDurationMs)
            val expected = row.getAsString("expected").orEmpty()
            require(expected.isNotBlank() && expected.toByteArray(Charsets.UTF_8).size <= maxLegacyAnswerBytes)
            require(row.getAsString("submitted").orEmpty().toByteArray(Charsets.UTF_8).size <= maxLegacyAnswerBytes)
        }
        "legacy_import_study_mark" -> code()
    }
}

internal fun verifyLegacyBackupRelations(tables: Map<String, List<ContentValues>>) {
    val sourceIds = tables.getValue("legacy_import_source").map { it.getAsString("id") }.toSet()
    for (table in legacyImportTables.drop(1)) {
        require(tables.getValue(table).all { it.getAsString("sourceId") in sourceIds }) {
            "Invalid legacy history source."
        }
    }
    val sessions = tables.getValue("legacy_import_session").associateBy { it.getAsString("sourceId") to it.getAsString("oldId") }
    val attempts = tables.getValue("legacy_import_attempt")
    require(attempts.all { row ->
        val parent = sessions[row.getAsString("sourceId") to row.getAsString("oldSessionId")]
        parent == null || (parent.getAsString("mode") == row.getAsString("mode") &&
            legacyRegions(parent.getAsString("continentsJson"))?.toSet() ==
            legacyRegions(row.getAsString("continentsJson"))?.toSet())
    }) { "A legacy attempt conflicts with its completed session." }
    val answerBytes = attempts.sumOf {
        it.getAsString("submitted").toByteArray(Charsets.UTF_8).size.toLong() +
            it.getAsString("expected").toByteArray(Charsets.UTF_8).size
    }
    require(answerBytes <= 12 * 1024 * 1024L) { "Legacy answer history exceeds the backup limit." }
}
