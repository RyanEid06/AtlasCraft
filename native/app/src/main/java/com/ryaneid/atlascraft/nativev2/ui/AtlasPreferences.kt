package com.ryaneid.atlascraft.nativev2.ui

import android.Manifest
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.BackupStore
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice
import com.ryaneid.atlascraft.nativev2.domain.DailyFocus
import com.ryaneid.atlascraft.nativev2.domain.dailyGoals
import com.ryaneid.atlascraft.nativev2.widget.canNotify

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Preferences(
    profile: ProfilePreferences, save: (String) -> Unit, setTheme: (ThemeChoice) -> Unit,
    setQuizSound: (Boolean) -> Unit, setAutoAdvance: (Boolean) -> Unit, setDailyGoal: (Int) -> Unit,
    setDailyFocus: (DailyFocus) -> Unit, setReminder: (Int?) -> Unit, backup: BackupStore,
    openAtlasReference: () -> Unit,
    onRestored: () -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    Page {
        Eyebrow("Make it yours")
        Heading("Preferences")
        OutlinedButton(onClick = openAtlasReference,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Map reference") }
        StudyCard {
            Text("Local profile", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = draft ?: profile.name, onValueChange = { if (it.length <= 32) draft = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Display name") }, singleLine = true,
            )
            Button(onClick = { draft?.let(save) }, enabled = draft != null && draft != profile.name) { Text("Save name") }
        }
        StudyCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Text("Choose a theme or follow Android.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChoice.entries.forEach { choice ->
                    FilterChip(selected = profile.theme == choice, onClick = { setTheme(choice) },
                        label = { Text(choice.label) })
                }
            }
        }
        StudyCard {
            Text("Practice preferences", style = MaterialTheme.typography.titleMedium)
            ProfileSwitch("Quiz sound", profile.quizSound, setQuizSound)
            ProfileSwitch("Auto-advance quiz questions", profile.autoAdvance, setAutoAdvance)
            Text("Offline pronunciation is available in supported country profiles.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StudyCard {
            Text("Daily focus", style = MaterialTheme.typography.titleMedium)
            var chooseFocus by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { chooseFocus = true }) { Text(profile.dailyFocus.label) }
                androidx.compose.material3.DropdownMenu(expanded = chooseFocus, onDismissRequest = { chooseFocus = false }) {
                    DailyFocus.entries.forEach { focus ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(focus.label) }, onClick = {
                            setDailyFocus(focus)
                            chooseFocus = false
                        })
                    }
                }
            }
            Text(if (profile.dailyFocus == DailyFocus.COUNTRIES) "New countries per day" else "New skills per day")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dailyGoals.forEach { goal ->
                    FilterChip(selected = profile.dailyGoal == goal, onClick = { setDailyGoal(goal) }, label = { Text(goal.toString()) })
                }
            }
        }
        ReminderSettings(profile.reminderMinute, setReminder)
        StudyCard {
            Text("Home-screen widget", style = MaterialTheme.typography.titleMedium)
            Text("Long-press your Android home screen, open Widgets, then choose AtlasCraft. Tap the widget once to start or resume.")
        }
        Text("Data and privacy", style = MaterialTheme.typography.titleLarge)

        BackupSettings(backup) {
            draft = null
            onRestored()
        }
    }
}

@Composable
private fun ReminderSettings(minute: Int?, setReminder: (Int?) -> Unit) {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<Int?>(null) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.let(setReminder)
        denied = !granted
        pending = null
    }
    StudyCard {
        Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
        val time = minute ?: (19 * 60)
        val label = "${time / 60}:${(time % 60).toString().padStart(2, '0')}"
        Text(if (minute == null) "Off" else label)
        if (denied) Text("Allow AtlasCraft notifications in Android settings to enable reminders.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                TimePickerDialog(context, { _, hour, selectedMinute ->
                    val chosen = hour * 60 + selectedMinute
                    if (canNotify(context)) setReminder(chosen)
                    else {
                        pending = chosen
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }, time / 60, time % 60, android.text.format.DateFormat.is24HourFormat(context)).show()
            }) { Text(if (minute == null) "Set reminder" else "Change time") }
            if (minute != null) TextButton(onClick = { setReminder(null) }) { Text("Turn off") }
        }
    }
}

@Composable
private fun ProfileSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = label })
    }
}
