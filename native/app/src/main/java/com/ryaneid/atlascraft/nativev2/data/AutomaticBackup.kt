package com.ryaneid.atlascraft.nativev2.data

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract as Documents
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray

private const val workName = "atlas.local-backup.v1"
internal const val backupDirectory = "directory"
internal const val backupState = "status"
internal const val backupSuccess = "lastSuccess"
private const val created = "ownedVersions"
private const val retention = 5
private const val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

internal fun autoBackupPreferences(context: Context) =
    context.getSharedPreferences("atlas-automatic-backup", Context.MODE_PRIVATE)

private val autoBackupLeases = BackupGrantLeases()
private const val destinationGeneration = "destinationGeneration"
private const val retiredDirectories = "retiredDirectories"

private fun SharedPreferences.retired(): Set<String> =
    getStringSet(retiredDirectories, emptySet()).orEmpty().toSet()

private fun ContentResolver.backupPermissionBits(uri: Uri): Int {
    val entry = persistedUriPermissions.firstOrNull { it.uri == uri } ?: return 0
    return (if (entry.isReadPermission) Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
        (if (entry.isWritePermission) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
}

private fun drainBackupGrants(preferences: SharedPreferences, resolver: ContentResolver) {
    val queued = preferences.retired()
    val remaining = autoBackupLeases.drain(queued, preferences.getString(backupDirectory, null)) { value ->
        runCatching {
            val uri = Uri.parse(value)
            val held = resolver.backupPermissionBits(uri)
            if (held != 0) resolver.releasePersistableUriPermission(uri, held)
        }.isSuccess
    }
    if (remaining != queued) {
        // A journal-write failure is safe: an already absent grant is treated
        // as cleared next time instead of releasing another owner's grant.
        preferences.edit().putStringSet(retiredDirectories, remaining).commit()
    }
}

internal fun recoverAutoBackupGrants(context: Context) = synchronized(autoBackupLeases) {
    drainBackupGrants(autoBackupPreferences(context), context.contentResolver)
}

internal fun configureAutoBackup(context: Context, uri: Uri?) {
    val preferences = autoBackupPreferences(context)
    val resolver = context.contentResolver
    val manager = WorkManager.getInstance(context)
    synchronized(autoBackupLeases) {
        val previous = preferences.getString(backupDirectory, null)
        val next = uri?.toString()
        val pending = preferences.retired()
        val previousGeneration = preferences.getLong(destinationGeneration, 0L)
        val priorStatus = preferences.getString(backupState, null)
        val priorCopyList = preferences.getString(created, null)
        val priorSuccess = preferences.getLong(backupSuccess, 0L).takeIf { preferences.contains(backupSuccess) }
        var added = 0
        if (uri != null) {
            require(Documents.isTreeUri(uri))
            val before = resolver.backupPermissionBits(uri)
            if (before != flags) {
                resolver.takePersistableUriPermission(uri, flags)
                added = flags and before.inv()
            }
        }
        val retired = pending.toMutableSet().apply {
            if (previous != null && previous != next) add(previous)
            if (next != null) remove(next)
        }
        try {
            val edit = preferences.edit().putStringSet(retiredDirectories, retired)
                .putLong(destinationGeneration, previousGeneration + 1)
            if (uri == null) {
                edit.remove(backupDirectory).remove(backupState).remove(backupSuccess).remove(created)
            } else {
                edit.putString(backupDirectory, next).putString(backupState, "Scheduled. No exact backup time is promised.")
                if (next != previous) edit.remove(backupSuccess).remove(created)
            }
            check(edit.commit())
        } catch (failure: Exception) {
            // SharedPreferences may update its in-memory map even if disk
            // commit fails. Restore the former route before releasing anything.
            preferences.edit().putString(backupDirectory, previous).putString(backupState, priorStatus)
                .putString(created, priorCopyList).putStringSet(retiredDirectories, pending)
                .putLong(destinationGeneration, previousGeneration).apply {
                    if (priorSuccess == null) remove(backupSuccess) else putLong(backupSuccess, priorSuccess)
                }.commit()
            if (uri != null && next != null && added != 0 && next != previous && next !in pending &&
                !autoBackupLeases.isInUse(next)) {
                runCatching { resolver.releasePersistableUriPermission(uri, added) }
            }
            throw failure
        }
        try {
            if (uri == null) {
                // Turning off the schedule never deletes existing copies.
                manager.cancelUniqueWork(workName)
            } else {
                val request = PeriodicWorkRequestBuilder<AutomaticBackupWorker>(1, TimeUnit.DAYS)
                    .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build()).build()
                manager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
            }
        } finally {
            drainBackupGrants(preferences, resolver)
        }
    }
}

private data class BackupDestination(val tree: String, val sequence: Long, val lease: AutoCloseable)

class AutomaticBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as AtlasApplication
        val preferences = autoBackupPreferences(app)
        val resolver = app.contentResolver
        val destination = synchronized(autoBackupLeases) {
            drainBackupGrants(preferences, resolver)
            val value = preferences.getString(backupDirectory, null) ?: return@withContext Result.success()
            BackupDestination(value, preferences.getLong(destinationGeneration, 0L), autoBackupLeases.acquire(value))
        }
        val tree = Uri.parse(destination.tree)
        val ownedPrefix = "AtlasCraft-auto-${System.currentTimeMillis()}-${UUID.randomUUID()}"
        var stage: Uri? = null
        fun <T> ifCurrent(operation: () -> T): T? = synchronized(autoBackupLeases) {
            if (destination.tree == preferences.getString(backupDirectory, null) &&
                destination.sequence == preferences.getLong(destinationGeneration, 0L)) operation() else null
        }
        fun status(text: String) {
            ifCurrent { preferences.edit().putString(backupState, text).apply() }
        }
        try {
            if (resolver.persistedUriPermissions.none { it.uri == tree && it.isReadPermission && it.isWritePermission }) {
                status("Folder permission was revoked. Choose a folder again.")
                return@withContext Result.failure()
            }
            val rootId = Documents.getTreeDocumentId(tree)
            val root = Documents.buildDocumentUriUsingTree(tree, rootId)
            val working = ifCurrent {
                Documents.createDocument(resolver, root, "application/octet-stream", "$ownedPrefix.incomplete")
                    ?: throw IOException("Cannot create staging file")
            } ?: return@withContext Result.success()
            stage = working
            resolver.openOutputStream(working, "wt")?.use { app.backup.export(it) } ?: throw IOException("Cannot write staging file")
            resolver.openInputStream(working)?.use { app.backup.preview(it) } ?: throw IOException("Cannot verify staging file")
            ensureActive()
            val finalFile = ifCurrent {
                Documents.renameDocument(resolver, working, "$ownedPrefix.json")
                    ?: throw IOException("Folder does not support safe filename finalization")
            } ?: return@withContext Result.success()
            stage = null
            val last = ifCurrent { JSONArray(preferences.getString(created, "[]")) }
                ?: return@withContext Result.success()
            val files = buildList {
                add(finalFile.toString())
                repeat(last.length()) { add(last.getString(it)) }
            }.distinct()
            val remaining = files.drop(retention).filter { old ->
                val oldUri = Uri.parse(old)
                oldUri.authority != tree.authority || !Documents.isTreeUri(oldUri) ||
                    Documents.getTreeDocumentId(oldUri) != rootId || ifCurrent {
                    !runCatching { Documents.deleteDocument(resolver, oldUri) }.getOrDefault(false)
                } != false
            }
            ifCurrent {
                preferences.edit().putLong(backupSuccess, System.currentTimeMillis())
                    .putString(created, JSONArray(files.take(retention) + remaining).toString())
                    .putString(backupState, if (remaining.isEmpty()) "Backup verified and saved."
                        else "Backup saved; some old automatic copies could not be removed.").apply()
            }
            Result.success()
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            status("Automatic backup failed. Check free space and folder access; your earlier backups were not replaced.")
            if (ifCurrent { true } == true) Result.retry() else Result.success()
        } finally {
            // Explicitly clean incomplete files before releasing the old grant.
            try {
                stage?.let { runCatching { Documents.deleteDocument(resolver, it) } }
            } finally {
                synchronized(autoBackupLeases) {
                    destination.lease.close()
                    drainBackupGrants(preferences, resolver)
                }
            }
        }
    }
}
