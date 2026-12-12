package com.ryaneid.atlascraft.nativev2.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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

@Composable
fun BackupSettings(store: BackupStore, onRestored: () -> Unit) {
    val resolver = LocalContext.current.contentResolver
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
            Text("Local backup", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(enabled = !working, onClick = { exporter.launch("AtlasCraft-backup.json") }) {
                    Text("Export backup")
                }
                TextButton(enabled = !working, onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                    Text("Restore backup")
                }
            }
            if (working) Text("Working…")
            status?.let { Text(it) }
        }
    }
    preview?.let { backup ->
        AlertDialog(
            onDismissRequest = { if (!working) preview = null },
            title = { Text("Replace local progress?") },
            text = { Text("This backup contains ${backup.roundCount} rounds and ${backup.setCount} saved sets for ${backup.profile.profile.name}. Restoring replaces your current profile and progress.") },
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
