package com.ryaneid.atlascraft.nativev2.data

import android.content.Context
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

internal fun configureAutoBackup(context: Context, uri: Uri?) {
    val preferences = autoBackupPreferences(context)
    val resolver = context.contentResolver
    val manager = WorkManager.getInstance(context)
    val previous = preferences.getString(backupDirectory, null)
    if (uri == null) {
        check(preferences.edit().remove(backupDirectory).remove(backupState).remove(backupSuccess).remove(created).commit())
        manager.cancelUniqueWork(workName)
    } else {
        require(Documents.isTreeUri(uri))
        resolver.takePersistableUriPermission(uri, flags)
        val save = preferences.edit().putString(backupDirectory, uri.toString()).putString(backupState, "Scheduled. No exact backup time is promised.")
        if (uri.toString() != previous) save.remove(created).remove(backupSuccess)
        check(save.commit())
        val request = PeriodicWorkRequestBuilder<AutomaticBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build()).build()
        manager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }
    if (previous != null && previous != uri?.toString()) {
        runCatching { resolver.releasePersistableUriPermission(Uri.parse(previous), flags) }
    }
}

class AutomaticBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as AtlasApplication
        val preferences = autoBackupPreferences(app)
        val resolver = app.contentResolver
        val destination = preferences.getString(backupDirectory, null) ?: return@withContext Result.success()
        val tree = Uri.parse(destination)
        val ownedPrefix = "AtlasCraft-auto-${System.currentTimeMillis()}-${UUID.randomUUID()}"
        var stage: Uri? = null
        fun current() = destination == preferences.getString(backupDirectory, null)
        try {
            if (resolver.persistedUriPermissions.none { it.uri == tree && it.isReadPermission && it.isWritePermission }) {
                if (current()) preferences.edit().putString(backupState, "Folder permission was revoked. Choose a folder again.").apply()
                return@withContext Result.failure()
            }
            val root = Documents.buildDocumentUriUsingTree(tree, Documents.getTreeDocumentId(tree))
            val working = Documents.createDocument(resolver, root, "application/octet-stream", "$ownedPrefix.incomplete")
                ?: throw IOException("Cannot create staging file")
            stage = working
            resolver.openOutputStream(working, "wt")?.use { app.backup.export(it) } ?: throw IOException("Cannot write staging file")
            resolver.openInputStream(working)?.use { app.backup.preview(it) } ?: throw IOException("Cannot verify staging file")
            if (!current()) return@withContext Result.success()
            val finalFile = Documents.renameDocument(resolver, working, "$ownedPrefix.json") ?: throw IOException("Folder does not support safe filename finalization")
            stage = null
            if (!current()) return@withContext Result.success()
            val last = JSONArray(preferences.getString(created, "[]"))
            val files = buildList {
                add(finalFile.toString())
                repeat(last.length()) { add(last.getString(it)) }
            }.distinct()
            val remaining = files.drop(retention).filter { old ->
                val oldUri = Uri.parse(old)
                if (oldUri.authority != tree.authority || !current()) true
                else !runCatching { Documents.deleteDocument(resolver, oldUri) }.getOrDefault(false)
            }
            if (current()) preferences.edit().putLong(backupSuccess, System.currentTimeMillis())
                .putString(created, JSONArray(files.take(retention) + remaining).toString())
                .putString(backupState, if (remaining.isEmpty()) "Backup verified and saved." else "Backup saved; some old automatic copies could not be removed.")
                .apply()
            Result.success()
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            if (current()) preferences.edit().putString(backupState,
                "Automatic backup failed. Check free space and folder access; your earlier backups were not replaced.").apply()
            Result.retry()
        } finally {
            stage?.let { runCatching { Documents.deleteDocument(resolver, it) } }
        }
    }
}
