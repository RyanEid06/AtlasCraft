package com.ryaneid.atlascraft.nativev2.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val legacyImportTables = listOf(
    "legacy_import_source", "legacy_import_file", "legacy_import_session", "legacy_import_attempt", "legacy_import_study_mark",
)

internal val LegacyImportMigration = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS legacy_import_source (
                id TEXT NOT NULL PRIMARY KEY, originalProfileUtc TEXT NOT NULL, registeredAtMs INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS legacy_import_file (
                sha256 TEXT NOT NULL PRIMARY KEY, sourceId TEXT NOT NULL, importedAtMs INTEGER NOT NULL,
                FOREIGN KEY(sourceId) REFERENCES legacy_import_source(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_legacy_import_file_sourceId ON legacy_import_file (sourceId)")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS legacy_import_session (
                sourceId TEXT NOT NULL, oldId TEXT NOT NULL, mode TEXT NOT NULL, continentsJson TEXT NOT NULL,
                total INTEGER NOT NULL, correct INTEGER NOT NULL, historicalScore INTEGER NOT NULL,
                historicalStreak INTEGER NOT NULL, durationMs INTEGER NOT NULL, endedAtUtc TEXT NOT NULL,
                PRIMARY KEY(sourceId, oldId),
                FOREIGN KEY(sourceId) REFERENCES legacy_import_source(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS legacy_import_attempt (
                sourceId TEXT NOT NULL, oldId TEXT NOT NULL, oldSessionId TEXT NOT NULL, mode TEXT NOT NULL,
                continentsJson TEXT NOT NULL, countryCode TEXT NOT NULL, submitted TEXT NOT NULL, expected TEXT NOT NULL,
                correct INTEGER NOT NULL, responseMs INTEGER NOT NULL, answeredAtUtc TEXT NOT NULL,
                PRIMARY KEY(sourceId, oldId),
                FOREIGN KEY(sourceId) REFERENCES legacy_import_source(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_legacy_import_attempt_sourceId_oldSessionId ON legacy_import_attempt (sourceId, oldSessionId)")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS legacy_import_study_mark (
                sourceId TEXT NOT NULL, countryCode TEXT NOT NULL,
                PRIMARY KEY(sourceId, countryCode),
                FOREIGN KEY(sourceId) REFERENCES legacy_import_source(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
    }
}
