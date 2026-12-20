package com.ryaneid.atlascraft.nativev2.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.data.ProgressCounts
import com.ryaneid.atlascraft.nativev2.data.ProgressDisclosure
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ProgressExportSettings() {
    val context = LocalContext.current
    val progress = (context.applicationContext as AtlasApplication).progressExport
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<ProgressCounts?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf(false) }
    var timestamps by rememberSaveable { mutableStateOf(false) }
    var answers by rememberSaveable { mutableStateOf(false) }
    var setLabels by rememberSaveable { mutableStateOf(false) }
    fun clearDisclosure() {
        name = false
        timestamps = false
        answers = false
        setLabels = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val accepted = picking
        val disclosure = ProgressDisclosure(name, timestamps, answers, setLabels)
        picking = false
        clearDisclosure()
        if (uri != null && accepted && !busy) {
            busy = true
            scope.launch {
                try {
                    progress.write(disclosure) {
                        context.contentResolver.openOutputStream(uri, "wt")
                            ?: throw IOException("Cannot open export destination")
                    }
                    status = "Progress export saved."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    status = "AtlasCraft couldn't finish the export. Your progress is unchanged. The destination may contain an incomplete file."
                } finally {
                    busy = false
                }
            }
        } else if (accepted) {
            status = "Progress export canceled."
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Export progress data", style = MaterialTheme.typography.titleMedium)
            Text("Save JSON and CSV in a ZIP for reading or spreadsheets. To move a complete profile, use the separate backup.")
            TextButton(enabled = !busy && !picking, onClick = {
                clearDisclosure()
                status = null
                busy = true
                scope.launch {
                    try {
                        preview = progress.counts()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        status = "AtlasCraft couldn't open the progress export preview."
                    } finally {
                        busy = false
                    }
                }
            }) { Text("Preview progress export") }
            if (busy) Text("Preparing progress data.")
            status?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
    }
    preview?.let { count ->
        fun cancel() {
            preview = null
            clearDisclosure()
        }
        AlertDialog(
            onDismissRequest = ::cancel,
            title = { Text("Export progress data") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${count.facts} studied facts, ${count.attempts} learning attempts, ${count.skills} reviewed skills, and ${count.sets} saved sets.")
                    Text("The ZIP also includes daily activity totals. It is not encrypted and cannot restore AtlasCraft. A cloud-backed folder may sync through its provider.")
                    Text("Optional details (off by default):")
                    ProgressExportOption("Display name", name) { name = it }
                    ProgressExportOption("Exact timestamps", timestamps) { timestamps = it }
                    ProgressExportOption("Submitted and expected answers", answers) { answers = it }
                    ProgressExportOption("Saved-set labels", setLabels) { setLabels = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    preview = null
                    picking = true
                    try {
                        picker.launch("AtlasCraft-progress.zip")
                    } catch (_: IllegalStateException) {
                        picking = false
                        clearDisclosure()
                        status = "AtlasCraft couldn't open the file picker."
                    } catch (_: android.content.ActivityNotFoundException) {
                        picking = false
                        clearDisclosure()
                        status = "No compatible file picker is available."
                    }
                }) { Text("Choose destination") }
            },
            dismissButton = { TextButton(onClick = ::cancel) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProgressExportOption(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChecked, modifier = Modifier.semantics { contentDescription = label })
        Text(label, Modifier.padding(start = 4.dp))
    }
}
