package com.ryaneid.atlascraft.nativev2.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.PracticeAnswerKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.accessibleMapAnswers
import com.ryaneid.atlascraft.nativev2.domain.describeMapPosition
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.countryPracticeModes
import kotlinx.coroutines.delay

@Composable
private fun ExpandablePracticeMap(prompt: String, answered: Boolean, map: @Composable (Modifier) -> Unit) {
    var expanded by rememberSaveable(prompt) { mutableStateOf(false) }
    LaunchedEffect(answered) { if (answered) expanded = false }
    map(Modifier.fillMaxWidth().heightIn(max = 350.dp).aspectRatio(1.22f))
    TextButton(onClick = { expanded = true }) { Text("Expand practice map") }
    if (expanded) Dialog(onDismissRequest = { expanded = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { expanded = false }) { Text("Close expanded map") }
                Text(prompt, style = MaterialTheme.typography.titleMedium)
                map(Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}

@Composable
private fun RoundScoreClock(run: PracticeRun, model: PracticeViewModel) {
    var displaySeconds by remember(run) { mutableLongStateOf(roundClockSeconds(model.elapsed(run), run.timed)) }
    LaunchedEffect(run) {
        if (!run.paused && run.feedback == null) {
            while (true) {
                val elapsed = model.elapsed(run)
                displaySeconds = roundClockSeconds(elapsed, run.timed)
                if (run.timed && elapsed >= timedRoundLimitMs) {
                    model.expireTimedRound()
                    break
                }
                // Keep elapsed timing independent of display cadence. The header alone reads this state.
                delay(nextClockTick(elapsed, run.timed))
            }
        }
    }
    val clock = "${displaySeconds / 60}:${(displaySeconds % 60).toString().padStart(2, '0')}"
    Text("Score ${run.row.score} · Best streak ${run.row.bestStreak} · $clock${if (run.timed) " left" else ""}")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LivePractice(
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
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(enabled = !busy, onClick = model::togglePause) { Text(if (run.paused) "Resume" else "Pause") }
        TextButton(enabled = !busy, onClick = model::shelve) { Text("Save for later") }
        TextButton(enabled = !busy, onClick = { discard = true }) { Text("End round") }
    }
    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text("End this round?") },
            text = { Text(if (run.typeAll) "See the items you missed." else "Your answers stay in your learning history.") },
            confirmButton = {
                TextButton(onClick = {
                    if (run.typeAll) model.finishTyping() else model.discard()
                    discard = false
                }) { Text(if (run.typeAll) "Reveal missed items" else "Leave round") }
            },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("Continue") } },
        )
    }
    if (run.questions.none { it.guessLimit > 1 }) RoundScoreClock(run, model)
    val stageLabel = if (run.typeAll) "Recall ${run.row.total} items" else "Question ${run.row.position + 1} of ${run.row.total}"
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Text(stageLabel, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
    }
    LinearProgressIndicator(progress = { (run.attempts.size.toFloat() / run.row.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
        Modifier.fillMaxWidth())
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
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Round paused", style = MaterialTheme.typography.titleLarge)
                Text("Resume when you're ready, or save your place for later.")
            }
        }
        return
    }
    if (run.typeAll) {
        val found = remember(run.attempts) { run.attempts.mapTo(mutableSetOf()) { it.targetCode } }
        Text(if (run.typeAllCapitals) "Type all capitals" else "Type all countries", style = MaterialTheme.typography.titleLarge)
        Text("${found.size} of ${run.row.total} found")
        val add = { if (!busy && input.isNotBlank()) model.submit(input, sound) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f),
                label = { Text(if (run.typeAllCapitals) "Capital name" else "Country name") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }))
            Button(enabled = !busy && input.isNotBlank(), onClick = add) { Text("Add") }
        }
        FilterChip(selected = showHint && run.row.guided, enabled = !busy, onClick = {
            showHint = !showHint
            if (showHint) model.enableTypingHints()
        }, label = { Text("First-letter hints") })
        TypingMap(run, countries, geography, loadMap, found)
        for ((region, questions) in run.questions.groupBy { it.target?.subregion.orEmpty() }) {
            Text(region, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                questions.forEach { question ->
                    Text(when {
                        question.subjectId in found -> "✓ ${question.answerLabel}"
                        showHint && run.row.guided -> "${question.answerLabel.first()}."
                        else -> "•••"
                    }, Modifier.padding(vertical = 4.dp))
                }
            }
        }
        return
    }

    val question = run.question ?: return
    Text(question.prompt, Modifier.fillMaxWidth().semantics { heading() }, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineSmall)
    if (question.guessLimit > 1 && feedback == null) {
        val remaining = question.guessLimit - run.wrongPuzzleGuesses.size
        Text(if (remaining == 1) "1 guess left" else "$remaining guesses left",
            Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
    }
    if (question.clues.isNotEmpty()) {
        var reveal by rememberSaveable(run.row.id, run.row.position) { mutableStateOf(1) }
        val shown = if (run.row.guided) maxOf(2, reveal) else 1
        question.clues.take(shown).forEach { Text(it) }
        if (shown < question.clues.size && feedback == null) {
            TextButton(enabled = !busy, onClick = {
                reveal = shown + 1
                model.enableQuestionHint()
            }) { Text("Show another clue") }
        }
    }
    if (question.mode == PracticeMode.SILHOUETTE) {
        LaunchedEffect(Unit) { loadMap() }
        geography.geometry?.let { CountryOutline(it, question.subjectId) }
    }
    question.flagCode?.let { code ->
        CountryFlag(code, Modifier.fillMaxWidth().heightIn(max = 120.dp), description = "Flag in the question")
    }
    val map = question.mode.answerKind == PracticeAnswerKind.MAP
    if (map && feedback == null) {
        val scopes = remember(run.row.scopeKeys) { decodeScopes(run.row.scopeKeys) }
        val mapGeometry = geography.geometry
        val options = remember(mapGeometry, countries, scopes) {
            mapGeometry?.let { accessibleMapAnswers(it, countries, scopes) }.orEmpty()
        }
        var choosingPosition by rememberSaveable(run.row.id, run.row.position) { mutableStateOf(false) }
        OutlinedButton(onClick = { choosingPosition = true }, enabled = options.isNotEmpty() && !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Choose an answer") }
        if (choosingPosition && options.isNotEmpty()) AccessibleMapChoiceSheet(
            question.prompt, options, run.wrongPuzzleGuesses.toSet(), busy,
            onDismiss = { choosingPosition = false },
            onChoose = { code ->
                choosingPosition = false
                model.submit(code, sound, alternateMapInput = true)
            },
        )
    }
    val markerButtons = question.locations.size > 1 && question.choices.isNotEmpty() &&
        question.choices.all { it.label.startsWith("Marker ") }
    val canDescribeLocation = !map && (question.locations.isNotEmpty() ||
        question.mode in setOf(PracticeMode.NAME_HIGHLIGHT, PracticeMode.TYPE_HIGHLIGHT, PracticeMode.NEIGHBOR))
    var describesLocation by rememberSaveable(run.row.id, run.row.position) { mutableStateOf(false) }
    var revealedLocation by rememberSaveable(run.row.id, run.row.position) { mutableStateOf(false) }
    if (canDescribeLocation && feedback == null && geography.geometry != null) {
        val geometry = geography.geometry
        val toggle: () -> Unit = {
            describesLocation = !describesLocation
            if (describesLocation) revealedLocation = true
        }
        val label = if (describesLocation) "Hide map descriptions" else "Describe map positions"
        if (markerButtons) OutlinedButton(onClick = toggle, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(label)
        } else TextButton(onClick = toggle, modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
        if (describesLocation) {
            val world = geometry.frame(emptySet())
            if (question.locations.isNotEmpty()) {
                question.locations.forEach { marker ->
                    val title = marker.label.takeIf(String::isNotBlank)?.let { "Marker $it" } ?: "Highlighted location"
                    Text("$title. ${describeMapPosition(marker.shape.anchor, world, "World map")}")
                }
            } else {
                question.highlightedCode?.let { code ->
                    geometry.world.countries.firstOrNull { it.code == code }?.let {
                        Text("Highlighted location. ${describeMapPosition(it.anchor, world, "World map")}")
                    }
                }
            }
        }
    }
    val usedLocationDescription = canDescribeLocation && revealedLocation
    if (markerButtons && feedback == null) {
        // Keep the four map labels within one thumb-reachable row before the gesture surface.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
            question.choices.forEach { choice ->
                OutlinedButton(
                    enabled = !busy,
                    onClick = { model.submit(choice.value, sound, alternateMapInput = usedLocationDescription) },
                    modifier = Modifier.size(48.dp).semantics { contentDescription = choice.label },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text(choice.label.substringAfterLast(' '), Modifier.clearAndSetSemantics {}) }
            }
        }
    }
    val showFeedbackBeforeMap = map || question.locations.isNotEmpty() || question.highlightedCode != null
    if (feedback != null && showFeedbackBeforeMap) {
        PracticeAnswerFeedback(run, feedback, busy, model::next, bringActionIntoView = true)
    }
    if (question.locations.isNotEmpty()) {
        LaunchedEffect(Unit) { loadMap() }
        geography.geometry?.let { geometry ->
            val terrain = question.locations.first().value.startsWith("mountain-") ||
                question.mode == PracticeMode.FIND_RANGE || question.mode == PracticeMode.FIND_PEAK
            val water = question.locations.first().value.substringBefore('-') in
                setOf("rivers", "lakes", "oceans", "seas", "bays", "straits", "waterfall")
            ExpandablePracticeMap(question.prompt, feedback != null) { viewport ->
                if (question.locations.size == 1) GeographyMap(geometry, countries, question.locations.first().shape,
                    pacific = false, river = water, terrain = terrain, modifier = viewport, boundedRegion = true)
                else PracticeLocationMap(geometry, countries, question.locations,
                    correct = question.answer.takeIf { feedback != null },
                    incorrect = feedback?.takeUnless { it.correct }?.let { wrong ->
                        question.choices.firstOrNull { it.label == wrong.submitted }?.value
                    },
                    terrain = terrain, modifier = viewport, boundedRegion = true,
                    select = { if (feedback == null && !busy) model.submit(it, sound, alternateMapInput = usedLocationDescription) },
                )
            }
        }
    }
    if (map || question.highlightedCode != null) {
        val fixedFocus = remember(run.row.setId, run.questions) {
            if (run.row.setId == null) emptySet() else run.questions.mapNotNull { it.target?.code }.toSet()
        }
        LaunchedEffect(Unit) { loadMap() }
        geography.geometry?.let { geometry ->
            ExpandablePracticeMap(question.prompt, feedback != null) { viewport ->
                val scopes = decodeScopes(run.row.scopeKeys)
                QuizMap(geometry, scopes, countries,
                    keepScope = scopes.isNotEmpty() || question.mode in countryPracticeModes,
                    focusCodes = fixedFocus,
                    viewport = viewport,
                    highlights = MapHighlights(
                        selection = question.highlightedCode ?: question.answer.takeIf { map && run.row.guided && feedback == null },
                        correct = if (feedback == null) null else if (question.mode == PracticeMode.NEIGHBOR) question.answer
                            else question.subjectId,
                        incorrect = feedback?.submitted?.takeIf { map && !feedback.correct },
                        missed = run.wrongPuzzleGuesses.toSet(),
                    ),
                    onSelect = { if (map && feedback == null && !busy) model.submit(it, sound) },
                )
            }
        } ?: Text(if (geography.failed) "The map couldn't open" else "Opening the map.")
    }
    if (map && feedback == null && !run.row.guided && question.guessLimit == 1) {
        TextButton(enabled = !busy, onClick = model::enableQuestionHint) { Text("Hint") }
    }
    if (feedback == null) {
        when (question.mode.answerKind) {
            PracticeAnswerKind.CHOICE -> if (!markerButtons) {
                for (choice in question.choices) {
                    OutlinedButton(
                        onClick = { model.submit(choice.value, sound, alternateMapInput = usedLocationDescription) }, enabled = !busy,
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
                val submitAnswer = {
                    if (!busy && input.isNotBlank()) model.submit(input, sound, alternateMapInput = usedLocationDescription)
                }
                OutlinedTextField(input, { input = it.take(160) }, Modifier.fillMaxWidth(),
                    label = { Text(if (question.mode == PracticeMode.TYPE_ALL_CAPITALS) "Capital name" else "Country name") },
                    singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitAnswer() }))
                Button(enabled = !busy && input.isNotBlank(), onClick = submitAnswer) { Text("Check answer") }
            }
            PracticeAnswerKind.MAP -> if (question.guessLimit > 1) {
                Text("Tap a country on the map, or choose a map position above.", style = MaterialTheme.typography.bodySmall)
            } else Unit
            PracticeAnswerKind.NUMBER -> {
                OutlinedTextField(input, { if (it.length <= 22) input = it }, Modifier.fillMaxWidth(),
                    label = { Text("Your estimate") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (!busy && input.isNotBlank()) model.submit(input, sound)
                    }))
                Button(enabled = !busy && input.isNotBlank(), onClick = { model.submit(input, sound) }) { Text("Check estimate") }
            }
            PracticeAnswerKind.ORDERED -> {
                var order by rememberSaveable(run.row.id, run.row.position) { mutableStateOf("") }
                val picks = order.split('|').filter(String::isNotEmpty)
                if (picks.isNotEmpty()) Text(picks.mapNotNull { value ->
                    question.choices.firstOrNull { it.value == value }?.label
                }.joinToString(" → "))
                val matching = question.mode == PracticeMode.MATCH_CAPITALS
                if (matching) {
                    val capitals = question.prompt.substringAfter(": ").removeSuffix(".").split(" → ")
                    val current = capitals.getOrNull(picks.size)
                    if (current != null) Text("Match ${picks.size + 1} of ${capitals.size}: $current")
                    Text("Each capital is graded separately. Choices stay available for every match.")
                }
                val availableChoices = when {
                    matching && picks.size < question.choices.size -> question.choices
                    matching -> emptyList()
                    else -> question.choices.filter { it.value !in picks }
                }
                availableChoices.forEach { choice ->
                    OutlinedButton(enabled = !busy, onClick = { order = (picks + choice.value).joinToString("|") }) {
                        Text(choice.label)
                    }
                }
                if (picks.isNotEmpty()) TextButton(onClick = { order = picks.dropLast(1).joinToString("|") }) { Text("Undo last choice") }
                Button(enabled = !busy && picks.size == question.choices.size, onClick = { model.submit(order, sound) }) {
                    Text(if (matching) "Check matches" else "Check order")
                }
            }
        }
        TextButton(enabled = !busy, onClick = { model.submit(null, sound) }) {
            Text(if (question.guessLimit > 1) "Give up" else "Skip question")
        }
    } else if (!showFeedbackBeforeMap) {
        PracticeAnswerFeedback(run, feedback, busy, model::next)
    }
}

@Composable
private fun PracticeAnswerFeedback(
    run: PracticeRun,
    feedback: PracticeAttemptRow,
    busy: Boolean,
    next: () -> Unit,
    bringActionIntoView: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, colors = CardDefaults.cardColors(
        containerColor = if (feedback.correct) colors.primaryContainer else colors.errorContainer,
        contentColor = if (feedback.correct) colors.onPrimaryContainer else colors.onErrorContainer,
    )) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val title = when {
                feedback.correct && run.row.mode == PracticeMode.DAILY_REPLAY.name -> "Correct"
                feedback.correct -> "Correct · ${feedback.points} points"
                feedback.submitted == null -> "Skipped"
                else -> "Incorrect"
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!feedback.correct) feedback.submitted?.let { Text("Your answer · $it") }
            Text("Answer · ${feedback.expected}")
            if (run.row.guided) Text("Practiced with a hint")
        }
    }
    val advance = remember { BringIntoViewRequester() }
    Button(enabled = !busy, onClick = next, modifier = Modifier.fillMaxWidth().bringIntoViewRequester(advance)) {
        Text(if (run.row.position + 1 == run.row.total) "See results" else "Next question")
    }
    val recorded = run.question?.numericFacts.orEmpty()
    if (recorded.isNotEmpty()) {
        Text("Reference figures", style = MaterialTheme.typography.titleSmall)
        recorded.groupBy { it.source }.forEach { (source, items) ->
            items.forEach { item ->
                Text("${item.subjectName}: ${item.displayedValue}", style = MaterialTheme.typography.bodyMedium)
            }
            Text(listOfNotNull(source.name, source.edition, "Unit: ${source.unit}").joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Text(source.definition, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Text(source.limitation, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    } else if (run.question?.mode?.let { mode ->
        mode.answerKind == PracticeAnswerKind.NUMBER || when (mode) {
            PracticeMode.POPULATION, PracticeMode.AREA, PracticeMode.HIGHER_LOWER,
            PracticeMode.RANK_POPULATION, PracticeMode.RANK_AREA, PracticeMode.RANK_DENSITY,
            PracticeMode.RANK_ELEVATION, PracticeMode.RANK_RIVER_LENGTH, PracticeMode.COMPARE_ELEVATION -> true
            else -> false
        }
    } == true) {
        Text("Source edition unavailable for this round.", style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant)
    }
    LaunchedEffect(run.row.id, run.row.position, bringActionIntoView) {
        if (bringActionIntoView) {
            delay(90)
            advance.bringIntoView()
        }
    }
}

@Composable
internal fun PracticeResult(
    run: PracticeRun, countries: List<Country>, geography: MapContent, loadMap: () -> Unit,
    model: PracticeViewModel, busy: Boolean, nextAction: String, onNext: () -> Unit, openNotebook: () -> Unit,
    scopedRoom: Boolean,
    returnToRoadmap: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val percentage = if (run.row.total > 0) (run.row.correct * 100 / run.row.total).coerceIn(0, 100) else 0
    val expired = run.timed && run.row.position < run.row.total
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("🏆", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.displaySmall)
        Text("ROUND COMPLETE", style = MaterialTheme.typography.labelMedium, color = colors.primary)
        Text("Round results", Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(run.row.setName ?: PracticeMode.valueOf(run.row.mode).title, textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant)
    }
    if (run.row.abandoned) Text("This round earned no XP or streak credit. Submit at least one independent answer to qualify.")
    if (expired) Text("Time expired")
    if (run.survival && run.attempts.lastOrNull()?.correct == false) Text("Survival ended after a missed answer")
    val values = listOf("${run.row.correct}/${run.row.total}" to "Correct", "$percentage%" to "Accuracy",
        run.row.score.toString() to "Points")
    HybridGrid(values, limit = 3, minTileDp = 97f) { (value, label), tile ->
        PracticeMetric(value, label, tile)
    }
    Text("Best streak ${run.row.bestStreak} • ${run.row.elapsedMs / 1000}s", color = colors.onSurfaceVariant)
    if (run.row.setId?.startsWith(com.ryaneid.atlascraft.nativev2.domain.ROADMAP_SESSION_PREFIX) == true) {
        Text(if (!run.row.abandoned && run.row.position >= run.row.total && percentage >= 70)
            "Level complete" else "Get 70% correct to complete this level. You can try again from the roadmap.")
        Button(enabled = !busy, onClick = {
            model.leaveFinished()
            (returnToRoadmap ?: onNext)()
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Back to roadmap") }
        return
    }
    val correct = run.attempts.filter { it.correct }.mapTo(mutableSetOf()) { it.targetCode }
    val missed = run.missed()
    if (missed.isNotEmpty() || !scopedRoom) Button(enabled = !busy, onClick = {
        if (missed.isNotEmpty()) model.retryMisses()
        else {
            model.leaveFinished()
            onNext()
        }
    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(if (missed.isNotEmpty()) "Retry misses" else nextAction)
    }
    if (run.typeAll) TypingMap(run, countries, geography, loadMap, correct, missed.mapTo(mutableSetOf()) { it.subjectId })
    if (missed.isNotEmpty()) {
        Text("Keep improving", style = MaterialTheme.typography.titleLarge)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
            containerColor = colors.surface, contentColor = colors.onSurface,
        )) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${missed.size} items to revisit", style = MaterialTheme.typography.titleMedium)
                var showMissed by rememberSaveable(run.row.id) { mutableStateOf(run.daily) }
                TextButton(onClick = { showMissed = !showMissed }) {
                    Text(if (showMissed) "Hide missed items" else "Show missed items")
                }
                if (showMissed) missed.forEach {
                    if (run.row.mode == PracticeMode.DAILY_PUZZLE.name && it.target != null)
                        Text("${it.prompt} ${it.answerLabel}. ${it.target.name} is in ${it.target.subregion}.")
                    else Text(it.answerLabel)
                }
                if (!scopedRoom) TextButton(onClick = openNotebook) { Text("Mistake notebook") }
            }
        }
    }
    OutlinedButton(enabled = !busy, onClick = model::playAgain, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(if (run.daily) "Practice again" else "Play again")
    }
    OutlinedButton(enabled = !busy, onClick = model::leaveFinished, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Back to practice")
    }
}

@Composable
private fun PracticeMetric(value: String, label: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
            Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TypingMap(
    run: PracticeRun, countries: List<Country>, geography: MapContent, loadMap: () -> Unit,
    found: Set<String>, missed: Set<String> = emptySet(),
) {
    LaunchedEffect(Unit) { loadMap() }
    geography.geometry?.let { geometry ->
        val fixedFocus = remember(run.row.setId, run.questions) {
            if (run.row.setId == null) emptySet() else run.questions.mapNotNull { it.target?.code }.toSet()
        }
        QuizMap(geometry, decodeScopes(run.row.scopeKeys), countries, MapHighlights(found = found, missed = missed),
            focusCodes = fixedFocus) {}
    }
}
