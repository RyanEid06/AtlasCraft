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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.data.LegacyImportArchiveSummary
import com.ryaneid.atlascraft.nativev2.data.LegacyImportDestination
import com.ryaneid.atlascraft.nativev2.data.LegacyImportPreview
import com.ryaneid.atlascraft.nativev2.data.LegacyImportReview
import com.ryaneid.atlascraft.nativev2.data.LegacyImportReviewChanged
import com.ryaneid.atlascraft.nativev2.data.LegacyImportReviewState
import com.ryaneid.atlascraft.nativev2.data.LegacyImportPreviewer
import com.ryaneid.atlascraft.nativev2.data.LegacyRowIssue
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LegacyHistoryPreviewSettings() {
    val app = LocalContext.current.applicationContext as AtlasApplication
    val store = app.legacyImportStore
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var archives by remember { mutableStateOf<List<LegacyImportArchiveSummary>?>(null) }
    var showArchive by remember { mutableStateOf(false) }

    // Not saved to the Bundle. Back/rotation/cancellation must not silently
    // carry an import confirmation or raw answers to another UI instance.
    var report by remember { mutableStateOf<LegacyImportPreview?>(null) }
    var destination by remember { mutableStateOf<LegacyImportDestination?>(null) }
    var review by remember { mutableStateOf<LegacyImportReview?>(null) }

    fun closeReview() {
        report = null
        destination = null
        review = null
    }
    LaunchedEffect(showArchive) {
        if (showArchive) {
            try { archives = store.summaries() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "AtlasCraft couldn't load archived history." }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            closeReview()
            status = null
            busy = true
            scope.launch {
                try {
                    // The reader closes/deletes its own private staging file.
                    // No SAF persistable permission is taken or file path kept.
                    report = withContext(Dispatchers.IO) {
                        val codes = app.catalog.load().map { it.code }.toSet()
                        val input = app.contentResolver.openInputStream(uri) ?: throw IOException()
                        input.use { LegacyImportPreviewer(app.cacheDir, codes).preview(it) }
                    }
                    archives = store.summaries()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: IllegalArgumentException) {
                    closeReview()
                    status = "This file is not a supported AtlasCraft SQLite export or is too large."
                } catch (_: Exception) {
                    closeReview()
                    status = "AtlasCraft couldn't preview this file. Your progress is unchanged."
                } finally {
                    busy = false
                }
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Legacy AtlasCraft history", style = MaterialTheme.typography.titleMedium)
            Text("Preview a SQLite export from the older app, up to 8 MiB. Importing keeps old activity in a separate archive, with no effect on practice, mastery, streaks, or XP.")
            TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("*/*")) }) { Text("Choose legacy file") }
            TextButton(enabled = !busy, onClick = { showArchive = !showArchive }) {
                Text(if (showArchive) "Hide archived history" else "View archived history")
            }
            if (showArchive) {
                Text("Archived history", style = MaterialTheme.typography.titleSmall)
                val saved = archives
                when {
                    saved == null -> Text("Opening the archive.")
                    saved.isEmpty() -> Text("No archived history yet.")
                    else -> saved.forEachIndexed { index, archive ->
                        Text("Archive ${index + 1}: ${archive.completedRounds} completed rounds, " +
                            "${archive.recordedAnswers} recorded answers, ${archive.studyMarks} country study marks.")
                    }
                }
            }
            (if (busy) "Working with legacy history..." else status)?.let {
                Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }

    val content = report ?: return
    val approved = review
    val candidates = archives.orEmpty()
    val compatible = candidates.withIndex().filter { (_, source) -> source.originalProfileUtc == content.legacyProfileCreatedAtUtc }
    if (approved == null) {
        AlertDialog(
            onDismissRequest = { if (!busy) closeReview() },
            title = { Text("Legacy history preview") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Completed rounds: ${content.sessions.size}. Recorded answers: ${content.attempts.size}.")
                    val unfinished = content.attempts.count { it.withoutCompletedSession }
                    if (unfinished > 0) Text("Answers from unfinished rounds: $unfinished.")
                    Text("Country study marks: ${content.exposures.size}. Historic badges: ${content.legacyAchievementCount} (not imported).")
                    Text("Skipped rows: ${content.skipped.values.sum()}.")
                    content.skipped.forEach { (issue, count) -> Text("${legacyIssueLabel(issue)}: $count") }
                    Text("Nothing has been imported. Choose where this old history belongs.")
                    if (compatible.isNotEmpty()) Text("Matching original dates do not prove the same old profile. Select an existing archive only if you recognize it as the same history.")
                    compatible.forEach { (index, archive) ->
                        val choice = LegacyImportDestination.ExistingSource(archive.id)
                        LegacyArchiveChoice("Archive ${index + 1} (${archive.completedRounds} rounds, ${archive.recordedAnswers} answers)",
                            destination == choice, !busy) { destination = choice }
                    }
                    LegacyArchiveChoice("Create a separate archive", destination == LegacyImportDestination.RegisterSeparateSource,
                        !busy) { destination = LegacyImportDestination.RegisterSeparateSource }
                }
            },
            confirmButton = {
                TextButton(enabled = destination != null && !busy, onClick = {
                    if (busy) return@TextButton
                    val choice = destination ?: return@TextButton
                    busy = true
                    scope.launch {
                        try {
                            review = store.review(content, choice)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            closeReview()
                            status = "The archive changed or isn't available. Choose the file again to review it."
                        } finally {
                            busy = false
                        }
                    }
                }) { Text("Review import") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = ::closeReview) { Text("Cancel") } },
        )
    } else {
        val targetIndex = candidates.indexOfFirst { it.id == approved.sourceId }
        val target = if (targetIndex >= 0) "Archive ${targetIndex + 1}" else "a separate archive"
        AlertDialog(
            onDismissRequest = { if (!busy) closeReview() },
            title = { Text("Review archive import") },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (approved.state) {
                        LegacyImportReviewState.ALREADY_ARCHIVED -> Text("This exact file is already saved. No duplicate copy will be imported.")
                        LegacyImportReviewState.NOTHING_TO_SAVE -> Text("There is no new or matching history to save. The original is unchanged.")
                        LegacyImportReviewState.STORAGE_LIMIT -> Text("This import exceeds the remaining local archive limit.")
                        LegacyImportReviewState.READY -> {
                            Text("Add to $target: ${approved.rounds} completed rounds, ${approved.answers} recorded answers, ${approved.marks} country study marks.")
                            Text("${approved.unchanged} matching rows already saved. ${approved.conflicts} conflicting rows will be skipped, not replaced.")
                            Text("Remaining space before this import: ${approved.remainingRounds} archived rounds, ${approved.remainingAnswers} answers, ${approved.remainingFileReceipts} file receipts.")
                            Text("The archive stays on this device and is included in your full backup. It cannot change Practice, XP, or mastery.")
                        }
                    }
                }
            },
            confirmButton = {
                if (approved.state == LegacyImportReviewState.READY) {
                    TextButton(enabled = !busy, onClick = {
                        if (busy) return@TextButton
                        val choice = destination ?: return@TextButton
                        busy = true
                        scope.launch {
                            try {
                                val receipt = store.applyConfirmed(content, choice, System.currentTimeMillis(), approved)
                                closeReview()
                                status = if (receipt.exactFilePreviouslyImported) "This exact file is already archived. Nothing was added."
                                else "Archived ${receipt.sessionsAdded} rounds, ${receipt.attemptsAdded} answers and ${receipt.studyMarksAdded} study marks. ${receipt.conflicting} conflicts skipped."
                                showArchive = true
                                // The transaction has already succeeded. A read
                                // refresh failure must not be reported as a failed commit.
                                try { archives = store.summaries() }
                                catch (cancelled: CancellationException) { throw cancelled }
                                catch (_: Exception) { archives = null; showArchive = false }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: LegacyImportReviewChanged) {
                                closeReview()
                                status = "The archive changed after review. Select the file again. Nothing was added."
                            } catch (_: Exception) {
                                closeReview()
                                status = "AtlasCraft couldn't save the archive. No partial import was applied."
                            } finally {
                                busy = false
                            }
                        }
                    }) { Text("Confirm history import") }
                } else {
                    TextButton(enabled = !busy, onClick = ::closeReview) { Text("Done") }
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { review = null }) { Text("Back") }
            },
        )
    }
}

@Composable
private fun LegacyArchiveChoice(label: String, selected: Boolean, enabled: Boolean, choose: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = choose)
        .padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(label, Modifier.padding(start = 10.dp))
    }
}

private fun legacyIssueLabel(issue: LegacyRowIssue): String = when (issue) {
    LegacyRowIssue.UNSUPPORTED_SESSION_MODE -> "Unsupported round mode"
    LegacyRowIssue.UNSUPPORTED_ATTEMPT_MODE -> "Unsupported answer mode"
    LegacyRowIssue.UNKNOWN_COUNTRY -> "Unrecognized country"
    LegacyRowIssue.INVALID_SESSION -> "Invalid round"
    LegacyRowIssue.INVALID_ATTEMPT -> "Invalid answer"
    LegacyRowIssue.INVALID_STUDY_MARK -> "Invalid study mark"
    LegacyRowIssue.CONFLICTING_SESSION -> "Answer conflicts with its round"
}
