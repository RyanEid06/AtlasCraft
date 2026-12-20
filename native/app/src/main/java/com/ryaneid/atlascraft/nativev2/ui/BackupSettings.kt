package com.ryaneid.atlascraft.nativev2.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import android.content.SharedPreferences
import com.ryaneid.atlascraft.nativev2.data.autoBackupPreferences
import com.ryaneid.atlascraft.nativev2.data.configureAutoBackup
import com.ryaneid.atlascraft.nativev2.data.recoverAutoBackupGrants
import com.ryaneid.atlascraft.nativev2.data.backupDirectory
import com.ryaneid.atlascraft.nativev2.data.backupState
import com.ryaneid.atlascraft.nativev2.data.backupSuccess
import java.text.DateFormat
import java.util.Date
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.BackupPreview
import com.ryaneid.atlascraft.nativev2.data.BackupStore
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupSettings(store: BackupStore, onRestored: () -> Unit) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    ProgressExportSettings()
    val auto = remember(context) { autoBackupPreferences(context) }
    LaunchedEffect(auto) {
        withContext(Dispatchers.IO) { recoverAutoBackupGrants(context.applicationContext) }
    }
    var automatic by remember { mutableStateOf(auto.contains(backupDirectory)) }
    var automaticState by remember { mutableStateOf(auto.getString(backupState, null)) }
    var lastSuccess by remember { mutableStateOf(auto.getLong(backupSuccess, 0)) }
    val dates = remember { DateFormat.getDateTimeInstance() }
    DisposableEffect(auto) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            automatic = auto.contains(backupDirectory)
            automaticState = auto.getString(backupState, null)
            lastSuccess = auto.getLong(backupSuccess, 0)
        }
        auto.registerOnSharedPreferenceChangeListener(listener)
        onDispose { auto.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    fun run(operation: suspend () -> Unit) {
        if (working) return
        working = true
        status = null
        scope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                status = "AtlasCraft couldn’t complete the backup operation. Check the file and try again."
            } finally {
                working = false
            }
        }
    }
    val chooseDirectory = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) run {
            withContext(Dispatchers.IO) { configureAutoBackup(context.applicationContext, uri) }
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run {
            withContext(Dispatchers.IO) {
                val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open backup output")
                output.use { store.export(it) }
            }
            status = "Backup saved."
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run {
            preview = withContext(Dispatchers.IO) {
                val input = resolver.openInputStream(uri) ?: throw IOException("Cannot open backup input")
                input.use { store.preview(it) }
            }
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Back up and restore AtlasCraft", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(enabled = !working, onClick = { exporter.launch("AtlasCraft-backup.json") }) {
                    Text("Export backup")
                }
                TextButton(enabled = !working, onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                    Text("Restore backup")
                }
            }
            Text("Backups contain personal learning data. A checksum detects damage but does not encrypt the file.")
            Text("Automatic backups", style = MaterialTheme.typography.titleSmall)
            Text("Optional daily backups keep five recent copies. Turning this off leaves existing copies in the old folder. A cloud-backed folder may sync through its provider.")
            TextButton(enabled = !working, onClick = { chooseDirectory.launch(null) }) {
                Text(if (automatic) "Change automatic backup folder" else "Choose automatic backup folder")
            }
            if (automatic) TextButton(enabled = !working, onClick = {
                run { withContext(Dispatchers.IO) { configureAutoBackup(context.applicationContext, null) } }
            }) { Text("Turn off automatic backups") }
            automaticState?.let { Text(it) }
            if (lastSuccess > 0) Text("Last verified backup: ${dates.format(Date(lastSuccess))}")
            if (working) Text("Working…")
            status?.let { Text(it) }
        }
    }
    LegacyHistoryPreviewSettings()
    preview?.let { backup ->
        AlertDialog(
            onDismissRequest = { if (!working) preview = null },
            title = { Text("Replace local progress?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(backup.exportedAt?.let { "Saved ${dates.format(Date(it))}" } ?: "Export date unavailable (older backup)")
                    Text("Backup format ${backup.formatVersion} • database schema ${backup.schema ?: "not recorded"}")
                    Text("${backup.roundCount} rounds • ${backup.attempts} attempts • ${backup.setCount} active saved sets")
                    Text("Restoring replaces your current local profile and learning progress. Export your current progress first if you want to keep it.")
                }
            },
            confirmButton = {
                TextButton(enabled = !working, onClick = {
                    preview = null
                    run {
                        val restored = store.restore(backup)
                        onRestored()
                        status = if (restored) "Backup restored." else "Progress restored. Preferences will finish on restart."
                    }
                }) { Text("Replace local progress") }
            },
            dismissButton = { TextButton(enabled = !working, onClick = { preview = null }) { Text("Cancel") } },
        )
    }
}
