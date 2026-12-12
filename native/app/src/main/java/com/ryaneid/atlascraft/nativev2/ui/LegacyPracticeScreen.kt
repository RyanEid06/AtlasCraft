package com.ryaneid.atlascraft.nativev2.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeAnswerKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.practicePool
import kotlinx.coroutines.delay

@Composable
fun LegacyPracticeScreen(
    countries: List<Country>,
    geography: MapContent,
    loadMap: () -> Unit,
    model: PracticeViewModel,
    profile: ProfilePreferences,
) {
    val run by model.run.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val current = run
    val scroll = rememberScrollState()
    LaunchedEffect(current?.row?.id, current?.done, current?.takeUnless { it.typeAll }?.row?.position) {
        scroll.scrollTo(0)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Practice", style = MaterialTheme.typography.headlineMedium)
        message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        when {
            countries.isEmpty() -> Text("Opening the country catalog…")
            current == null -> PracticeSetup(countries, model, busy)
            current.done -> PracticeResult(current, countries, geography, loadMap, model, busy)
            else -> LivePractice(current, countries, geography, loadMap, model, busy, profile)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeSetup(countries: List<Country>, model: PracticeViewModel, busy: Boolean) {
    val sets by model.sets.collectAsStateWithLifecycle()
    val records by model.setRecords.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(PracticeMode.CAPITAL_MATCH) }
    var scopeValue by rememberSaveable { mutableStateOf("[]") }
    var roundLength by rememberSaveable { mutableStateOf(10) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var showMode by remember { mutableStateOf(false) }
    var showRegions by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedPracticeSet?>(null) }
    val scopes = remember(scopeValue) { decodeScopes(scopeValue) }
    val config = PracticeConfig(mode = mode, scopes = scopes, questionCount = roundLength.takeIf { it > 0 })
    val available = remember(countries, config) { practicePool(countries, config).size }
    val continents = remember(countries) { countries.groupBy { it.continent } }
    fun toggleScope(value: String) {
        scopeValue = encodeScopes(if (value in scopes) scopes - value else scopes + value)
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("New round", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { showMode = true }) { Text(mode.title) }
            DropdownMenu(expanded = showMode, onDismissRequest = { showMode = false }) {
                PracticeMode.entries.filter { it != PracticeMode.REVIEW && DailyKind.entries.none { daily -> daily.mode == it } }.forEach { item ->
                    DropdownMenuItem(text = { Text(item.title) }, onClick = {
                        mode = item
                        showMode = false
                    })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { scopeValue = "[]" }) { Text("World") }
                TextButton(onClick = { scopeValue = encodeScopes(setOf("c:North America", "c:South America")) }) { Text("Americas") }
                TextButton(onClick = { scopeValue = encodeScopes(setOf("c:Europe", "c:Asia")) }) { Text("Europe + Asia") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                continents.keys.forEach { label ->
                    val key = "c:$label"
                    FilterChip(selected = key in scopes, onClick = { toggleScope(key) }, label = { Text(label) })
                }
            }
            TextButton(onClick = { showRegions = !showRegions }) {
                Text(if (showRegions) "Hide subregions" else "Choose subregions")
            }
            if (showRegions) {
                for ((continent, members) in continents) {
                    val subregions = members.map { it.subregion }.distinct()
                    if (subregions.size < 2) continue
                    Text(continent, style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subregions.forEach { region ->
                            val key = "r:$continent|$region"
                            FilterChip(selected = key in scopes, onClick = { toggleScope(key) }, label = { Text(region) })
                        }
                    }
                }
            }
            if (mode != PracticeMode.TYPE_ALL) {
                Text("Round length")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 0).forEach { length ->
                        FilterChip(selected = roundLength == length, onClick = { roundLength = length },
                            label = { Text(if (length == 0) "All" else length.toString()) })
                    }
                }
            }
            Text("$available countries available")
            Button(enabled = !busy && available > 0, onClick = { model.start(countries, config) }) { Text("Start round") }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (editing == null) "Save this setup" else "Edit practice set", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(name, { if (it.length <= 60) name = it }, Modifier.fillMaxWidth(),
                label = { Text("Set name") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(enabled = !busy && name.isNotBlank() && available > 0, onClick = {
                    model.saveSet(editing, name, config)
                    editing = null
                    name = ""
                }) { Text(if (editing == null) "Save set" else "Update set") }
                if (editing != null) TextButton(onClick = { editing = null; name = "" }) { Text("Cancel") }
            }
        }
    }
    if (sets.isNotEmpty()) Text("Saved sets", style = MaterialTheme.typography.titleLarge)
    for (set in sets) {
        val setMode = PracticeMode.valueOf(set.mode)
        val setScopes = remember(set.scopeKeys) { decodeScopes(set.scopeKeys) }
        val record = records.firstOrNull { it.setId == set.id }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(set.name, style = MaterialTheme.typography.titleLarge)
                Text(setMode.title)
                if (setScopes.isEmpty()) Text("World")
                else Text(setScopes.joinToString(" · ") { it.substringAfter(':').substringAfterLast('|') })
                record?.let {
                    Text("${it.completions} completed · Best ${it.bestScore} points · ${it.bestAccuracy}% accuracy")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(enabled = !busy, onClick = {
                        model.start(countries, PracticeConfig(setMode, setScopes, set.length.takeIf { it > 0 }), set)
                    }) { Text("Play") }
                    TextButton(onClick = {
                        mode = setMode
                        scopeValue = set.scopeKeys
                        roundLength = set.length
                        editing = set.id
                        name = set.name
                    }) { Text("Edit") }
                    TextButton(enabled = !busy, onClick = { model.duplicate(set) }) { Text("Duplicate") }
                    TextButton(enabled = !busy, onClick = { deleting = set }) { Text("Delete") }
                }
            }
        }
    }
    deleting?.let { set ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${set.name}?") },
            text = { Text("Completed rounds will stay in History.") },
            confirmButton = { TextButton(onClick = { model.delete(set); deleting = null }) { Text("Delete set") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LivePractice(
    run: PracticeRun,
    countries: List<Country>,
    geography: MapContent,
    loadMap: () -> Unit,
    model: PracticeViewModel,
    busy: Boolean,
    profile: ProfilePreferences,
) {
    val sound = profile.quizSound
    var input by rememberSaveable(run.row.id, run.row.position) { mutableStateOf("") }
    var showHint by rememberSaveable { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = !busy, onClick = model::togglePause) { Text(if (run.paused) "Resume" else "Pause") }
        if (!run.daily) TextButton(enabled = !busy, onClick = { discard = true }) { Text("End round") }
    }
    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text("End this round?") },
            text = { Text(if (run.typeAll) "See the countries you missed." else "Progress from this active round will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    if (run.typeAll) model.finishTyping() else model.discard()
                    discard = false
                }) { Text(if (run.typeAll) "Reveal missed countries" else "Discard round") }
            },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("Continue") } },
        )
    }
    var elapsed by remember(run) { mutableLongStateOf(model.elapsed(run)) }
    LaunchedEffect(run) {
        if (!run.paused && run.feedback == null) {
            while (true) {
                elapsed = model.elapsed(run)
                delay(250)
            }
        }
    }
    val seconds = elapsed / 1000
    Text("Score ${run.row.score} · Best streak ${run.row.bestStreak} · ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}")
    LinearProgressIndicator(progress = { run.attempts.size.toFloat() / run.row.total }, Modifier.fillMaxWidth())
    val feedback = run.feedback
    var advanceRemaining by rememberSaveable(run.row.id, run.row.position) { mutableLongStateOf(1_500L) }
    LaunchedEffect(run.row.id, run.row.position, feedback, run.paused, busy, profile.autoAdvance) {
        if (!run.paused && !busy && feedback != null && profile.autoAdvance) {
            val start = SystemClock.elapsedRealtime()
            try {
                delay(advanceRemaining)
                model.next()
            } finally {
                advanceRemaining = (advanceRemaining - (SystemClock.elapsedRealtime() - start)).coerceAtLeast(0L)
            }
        }
    }
    if (run.paused) {
        Text("Round paused")
        return
    }
    if (run.typeAll) {
        val found = remember(run.attempts) { run.attempts.mapTo(mutableSetOf()) { it.targetCode } }
        Text("Type all countries", style = MaterialTheme.typography.titleLarge)
        Text("${found.size} of ${run.row.total} found")
        val add = { if (!busy && input.isNotBlank()) model.submit(input, sound) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), label = { Text("Country name") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }))
            Button(enabled = !busy && input.isNotBlank(), onClick = add) { Text("Add") }
        }
        FilterChip(selected = showHint && run.row.guided, enabled = !busy, onClick = {
            showHint = !showHint
            if (showHint) model.enableTypingHints()
        }, label = { Text("First-letter hints") })
        TypingMap(run, countries, geography, loadMap, found)
        for ((region, questions) in run.questions.groupBy { it.target.subregion }) {
            Text(region, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                questions.forEach { question ->
                    val country = question.target
                    Text(when {
                        country.code in found -> "✓ ${country.name}"
                        showHint && run.row.guided -> "${country.name.first()}…"
                        else -> "•••"
                    }, Modifier.padding(vertical = 4.dp))
                }
            }
        }
        return
    }

    val question = run.question ?: return
    Text("Question ${run.row.position + 1} of ${run.row.total}", style = MaterialTheme.typography.labelLarge)
    Text(question.prompt, style = MaterialTheme.typography.titleLarge)
    question.flagCode?.let { code ->
        CountryFlag(code, Modifier.fillMaxWidth().heightIn(max = 120.dp), description = "Flag in the question")
    }
    val map = question.mode.answerKind == PracticeAnswerKind.MAP
    if (map || question.highlightedCode != null) {
        LaunchedEffect(Unit) { loadMap() }
        geography.geometry?.let { geometry ->
            QuizMap(geometry, decodeScopes(run.row.scopeKeys), countries,
                MapHighlights(
                    selection = question.highlightedCode,
                    correct = if (feedback != null) question.target.code else null,
                    incorrect = feedback?.submitted?.takeIf { map && !feedback.correct },
                ),
                onSelect = { if (map && feedback == null && !busy) model.submit(it, sound) },
            )
        } ?: Text(if (geography.failed) "The map couldn’t open" else "Opening the map…")
    }
    if (feedback == null) {
        when (question.mode.answerKind) {
            PracticeAnswerKind.CHOICE -> {
                for (choice in question.choices) {
                    OutlinedButton(
                        onClick = { model.submit(choice.value, sound) }, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        val code = choice.flagCode
                        if (code != null) CountryFlag(code, Modifier.size(88.dp, 48.dp),
                            description = "Flag option ${question.choices.indexOf(choice) + 1}")
                        else Text(choice.label)
                    }
                }
            }
            PracticeAnswerKind.TEXT -> {
                OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(),
                    label = { Text("Country name") }, singleLine = true)
                Button(enabled = !busy && input.isNotBlank(), onClick = { model.submit(input, sound) }) { Text("Check answer") }
            }
            PracticeAnswerKind.MAP -> Unit
        }
        TextButton(enabled = !busy, onClick = { model.submit(null, sound) }) { Text("Skip question") }
    } else {
        Text(if (feedback.correct) "Correct · ${feedback.points} points" else "Answer: ${feedback.expected}",
            style = MaterialTheme.typography.titleMedium,
            color = if (feedback.correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        Button(enabled = !busy, onClick = model::next) {
            Text(if (run.row.position + 1 == run.row.total) "See results" else "Next question")
        }
    }
}

@Composable
private fun PracticeResult(
    run: PracticeRun, countries: List<Country>, geography: MapContent, loadMap: () -> Unit,
    model: PracticeViewModel, busy: Boolean,
) {
    Text("Round results", style = MaterialTheme.typography.titleLarge)
    Text("${run.row.correct} / ${run.row.total} correct · ${run.row.score} points")
    Text("Best streak ${run.row.bestStreak} · ${run.row.elapsedMs / 1000}s")
    val correct = run.attempts.filter { it.correct }.mapTo(mutableSetOf()) { it.targetCode }
    val missed = run.questions.filter { it.target.code !in correct }
    if (run.typeAll) TypingMap(run, countries, geography, loadMap, correct, missed.mapTo(mutableSetOf()) { it.target.code })
    if (missed.isNotEmpty()) {
        Text("Missed", style = MaterialTheme.typography.titleMedium)
        missed.forEach {
            if (run.row.mode == PracticeMode.DAILY_PUZZLE.name) Text("${it.prompt} ${it.answerLabel}. ${it.target.name} is in ${it.target.subregion}.")
            else Text(it.answerLabel)
        }
        Button(enabled = !busy, onClick = model::retryMisses) { Text("Retry misses") }
    }
    TextButton(enabled = !busy, onClick = model::playAgain) { Text(if (run.daily) "Practice again" else "Play again") }
    TextButton(enabled = !busy, onClick = model::leaveFinished) { Text("Back to practice") }
}

@Composable
private fun TypingMap(
    run: PracticeRun, countries: List<Country>, geography: MapContent, loadMap: () -> Unit,
    found: Set<String>, missed: Set<String> = emptySet(),
) {
    LaunchedEffect(Unit) { loadMap() }
    geography.geometry?.let { geometry ->
        QuizMap(geometry, decodeScopes(run.row.scopeKeys), countries, MapHighlights(found = found, missed = missed)) {}
    }
}
