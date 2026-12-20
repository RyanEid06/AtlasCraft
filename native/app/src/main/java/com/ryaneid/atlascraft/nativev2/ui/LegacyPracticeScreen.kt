package com.ryaneid.atlascraft.nativev2.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.accessibleMapAnswers
import com.ryaneid.atlascraft.nativev2.domain.describeMapPosition
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.PracticeAnswerKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeDifficulty
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeFocus
import com.ryaneid.atlascraft.nativev2.domain.PracticeEligibility
import com.ryaneid.atlascraft.nativev2.domain.searchPracticeModes
import com.ryaneid.atlascraft.nativev2.domain.StarterPractice
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.standaloneModes
import com.ryaneid.atlascraft.nativev2.domain.normalize
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LegacyPracticeScreen(
    countries: List<Country>,
    geography: MapContent,
    loadMap: () -> Unit,
    model: PracticeViewModel,
    profile: ProfilePreferences,
    studied: List<String>?,
    nextAction: String,
    onNext: () -> Unit,
    openStudy: (List<String>) -> Unit,
    openResumeStudy: (String, List<String>) -> Unit,
    openNotebook: () -> Unit,
) {
    val run by model.run.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val blockedRound by model.blockedRound.collectAsStateWithLifecycle()
    val current = run
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(current?.row?.id, current?.done, current?.takeUnless { it.typeAll }?.row?.position) {
        scroll.scrollTo(0)
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val recovery = blockedRound.takeIf { current == null }
        if (recovery != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved round: ${recovery.title}", style = MaterialTheme.typography.titleMedium)
                    Text("Study the missing facts to return to this round. Your answers so far are saved.")
                    Button(enabled = !busy, onClick = { openResumeStudy(recovery.id, recovery.facts) },
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Study to resume") }
                }
            }
        } else {
            message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        when {
            countries.isEmpty() -> Text("Opening the country catalog.")
            current == null -> PracticeSetup(countries, geography, loadMap, model, busy, studied, openNotebook, openStudy,
                onSetupOpened = { scope.launch { scroll.scrollTo(0) } })
            current.done -> PracticeResult(current, countries, geography, loadMap, model, busy,
                nextAction, onNext, openNotebook)
            else -> LivePractice(current, countries, geography, loadMap, model, busy, profile)
        }
    }
}

internal enum class HybridPracticeSubject(
    val label: String,
    val symbol: String,
    val accent: Color,
) {
    COUNTRIES("Countries", "🌍", Color(0xFF85B88B)),
    FLAGS("Flags", "🚩", Color(0xFFE98376)),
    CAPITALS("Capitals", "🏛", Color(0xFFA98AD6)),
    PHYSICAL("Physical geography", "⛰", Color(0xFF76AAC8)),
    WORLD_FACTS("World facts", "📊", Color(0xFFE9B657)),
    CHALLENGES("Challenges", "⚡", Color(0xFFE99465)),
}

internal fun hybridPracticeSubject(mode: PracticeMode): HybridPracticeSubject = when {
    "FLAG" in mode.name -> HybridPracticeSubject.FLAGS
    "CAPITAL" in mode.name -> HybridPracticeSubject.CAPITALS
    mode in physicalModes -> HybridPracticeSubject.PHYSICAL
    mode in setOf(PracticeMode.MIXED_EXAM, PracticeMode.TIMED, PracticeMode.SURVIVAL) -> HybridPracticeSubject.CHALLENGES
    "POPULATION" in mode.name || "AREA" in mode.name || "DENSITY" in mode.name ||
        mode == PracticeMode.HIGHER_LOWER -> HybridPracticeSubject.WORLD_FACTS
    else -> HybridPracticeSubject.COUNTRIES
}

@Composable
private fun practiceTint(accent: Color): Color {
    val surface = MaterialTheme.colorScheme.surface
    return lerp(surface, accent, if (surface.luminance() > .35f) .27f else .18f)
}

private val PracticeAnswerKind.formatLabel: String get() = when (this) {
    PracticeAnswerKind.MAP -> "Map interaction"
    PracticeAnswerKind.CHOICE -> "Multiple choice"
    PracticeAnswerKind.TEXT -> "Typed recall"
    PracticeAnswerKind.NUMBER -> "Estimate"
    PracticeAnswerKind.ORDERED -> "Ordering"
}

@Composable
private fun PracticeSubjectTile(
    subject: HybridPracticeSubject, count: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val chosen = selected
    Card(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = chosen },
        colors = CardDefaults.cardColors(containerColor = practiceTint(subject.accent), contentColor = colors.onSurface),
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 98.dp).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(subject.symbol, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
            Text(subject.label, style = MaterialTheme.typography.titleSmall)
            Text("$count modes", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PracticeModeRow(mode: PracticeMode, readiness: PracticeEligibility?, onClick: () -> Unit) {
    val subject = hybridPracticeSubject(mode)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = practiceTint(subject.accent)) {
                Text(subject.symbol, Modifier.clearAndSetSemantics {}.padding(7.dp), style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(mode.title, style = MaterialTheme.typography.titleSmall)
                Text(readiness?.let { practiceReadinessLabel(mode, it) } ?: mode.answerKind.formatLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun practiceReadinessLabel(mode: PracticeMode, status: PracticeEligibility): String = when {
    status.total == 0 -> "No items in this scope"
    status.ready == 0 && mode in setOf(PracticeMode.ESTIMATE_RIVER_LENGTH, PracticeMode.RANK_RIVER_LENGTH) ->
        "Study river lengths to unlock this practice"
    status.ready == 0 -> "Study the required facts to unlock this practice"
    status.ready < status.total -> "${status.ready} of ${status.total} ready"
    status.ready == 1 -> "1 question ready"
    else -> "${status.ready} questions ready"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeSetup(
    countries: List<Country>,
    geography: MapContent,
    loadMap: () -> Unit,
    model: PracticeViewModel,
    busy: Boolean,
    studied: List<String>?,
    openNotebook: () -> Unit,
    openStudy: (List<String>) -> Unit,
    onSetupOpened: () -> Unit,
) {
    val sets by model.sets.collectAsStateWithLifecycle()
    val records by model.setRecords.collectAsStateWithLifecycle()
    val paused by model.pausedRounds.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(PracticeMode.CAPITAL_MATCH) }
    var scopeValue by rememberSaveable { mutableStateOf("[]") }
    var roundLength by rememberSaveable { mutableStateOf(10) }
    var itemQuery by rememberSaveable { mutableStateOf("") }
    var itemKeys by rememberSaveable { mutableStateOf("[]") }
    var extraModeKeys by rememberSaveable { mutableStateOf("[]") }
    var focus by rememberSaveable { mutableStateOf(PracticeFocus.ALL) }
    var difficulty by rememberSaveable { mutableStateOf(PracticeDifficulty.STANDARD) }
    var oneMinute by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf<HybridPracticeSubject?>(HybridPracticeSubject.COUNTRIES) }
    var modeQuery by rememberSaveable { mutableStateOf("") }
    var showPaused by rememberSaveable { mutableStateOf(false) }
    val savedSetsAnchor = remember { BringIntoViewRequester() }
    val modeListAnchor = remember { BringIntoViewRequester() }
    val regionAnchor = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var configuring by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(configuring) { if (configuring) onSetupOpened() }
    BackHandler(enabled = configuring) { configuring = false }
    var showRegions by remember { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showSaveSet by rememberSaveable { mutableStateOf(false) }
    var showItemMap by rememberSaveable { mutableStateOf(false) }
    var showStarterSets by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedPracticeSet?>(null) }
    var historySetId by rememberSaveable { mutableStateOf<String?>(null) }
    val scopes = remember(scopeValue) { decodeScopes(scopeValue) }
    val codes = remember(itemKeys) { decodeScopes(itemKeys) }
    val extras = remember(extraModeKeys) { decodeScopes(extraModeKeys).mapTo(mutableSetOf(), PracticeMode::valueOf) }
    val config = PracticeConfig(mode, scopes, roundLength.takeIf { it > 0 }, codes, focus, extras, difficulty, oneMinute)
    val physical = mode in physicalModes || extras.any { it in physicalModes }
    val countryMode = mode !in physicalModes || extras.any { it !in physicalModes }
    var features by remember { mutableStateOf<List<GeographyFeature>>(emptyList()) }
    LaunchedEffect(configuring, physical, showFilters) {
        if (configuring && physical && showFilters && features.isEmpty()) features = model.practiceFeatures()
    }
    var eligibility by remember(config, countries, studied) { mutableStateOf<PracticeEligibility?>(null) }
    val available = eligibility?.ready
    val skills by model.skills.collectAsStateWithLifecycle()
    val preset by model.preset.collectAsStateWithLifecycle()
    LaunchedEffect(preset) {
        preset?.let {
            mode = it.mode
            scopeValue = encodeScopes(it.scopes)
            itemKeys = encodeScopes(it.countryCodes)
            extraModeKeys = encodeScopes(it.additionalModes.mapTo(mutableSetOf()) { mode -> mode.name })
            focus = it.focus
            difficulty = it.difficulty
            oneMinute = it.oneMinute
            roundLength = it.questionCount ?: 0
            configuring = true
            showFilters = it.countryCodes.isNotEmpty() || it.focus != PracticeFocus.ALL || it.additionalModes.isNotEmpty()
            model.consumePreset()
        }
    }
    LaunchedEffect(configuring, config, countries, skills, studied) {
        if (configuring && studied != null) eligibility = model.previewEligibility(countries, config)
    }
    val continents = remember(countries) { countries.groupBy { it.continent } }
    fun toggleScope(value: String) {
        scopeValue = encodeScopes(if (value in scopes) scopes - value else scopes + value)
    }
    fun toggleFixedItem(id: String) {
        val selected = decodeScopes(itemKeys)
        itemKeys = encodeScopes(if (id in selected) selected - id else selected + id)
    }
    if (!configuring) {
        val groups = remember { ordinaryModes.groupBy(::hybridPracticeSubject) }
        val term = normalize(modeQuery)
        val displayed = remember(modeQuery, subject) {
            if (term.isEmpty()) {
                subject?.let { groups[it].orEmpty() } ?: ordinaryModes
            } else searchPracticeModes(modeQuery) { hybridPracticeSubject(it).label }
        }
        val searchCandidates = if (term.isEmpty()) emptyList() else displayed.take(6)
        var rowStatus by remember(searchCandidates, scopes, studied) { mutableStateOf(emptyMap<PracticeMode, PracticeEligibility>()) }
        LaunchedEffect(searchCandidates, scopes, studied, countries) {
            if (studied != null && searchCandidates.isNotEmpty()) {
                delay(150)
                searchCandidates.forEach { candidate ->
                    val value = model.previewEligibility(countries, PracticeConfig(candidate, scopes, questionCount = 10))
                    rowStatus = rowStatus + (candidate to value)
                }
            }
        }
        val modeResults: @Composable () -> Unit = {
            if (displayed.isEmpty()) {
                Text("No modes match. Try a mode name or subject.")
                TextButton(onClick = { modeQuery = ""; subject = null }) { Text("Clear filters") }
            }
            displayed.forEach { item ->
                PracticeModeRow(item, rowStatus[item]) {
                    if ((mode in physicalModes) != (item in physicalModes)) itemKeys = "[]"
                    mode = item
                    extraModeKeys = "[]"
                    configuring = true
                }
            }
        }
        OutlinedTextField(modeQuery, { modeQuery = it.take(120) }, Modifier.fillMaxWidth(),
            label = { Text("Search practice") }, singleLine = true,
            trailingIcon = if (modeQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { modeQuery = "" }, modifier = Modifier.semantics { contentDescription = "Clear search" }) {
                        Text("×", style = MaterialTheme.typography.titleLarge)
                    }
                }
            } else null)
        if (term.isNotEmpty()) modeResults()
        if (term.isEmpty()) {
            Text("What will you master?", style = MaterialTheme.typography.headlineMedium)
            Text("Practice uses only facts you have already studied.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { scope.launch { savedSetsAnchor.bringIntoView() } }) { Text("Saved sets") }
            OutlinedButton(onClick = { showPaused = !showPaused }) { Text("Paused rounds") }
        }
        if (showPaused) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Paused rounds", style = MaterialTheme.typography.titleMedium)
                    if (paused.isEmpty()) Text("No paused rounds. Save a round for later to continue here.")
                    paused.forEach { round ->
                        TextButton(onClick = { model.resumeStored(countries, round.id) }, enabled = !busy) {
                            Text("${round.setName ?: PracticeMode.valueOf(round.mode).title} • ${round.position} of ${round.total}")
                        }
                    }
                }
            }
        }
        if (term.isEmpty()) HybridGrid(HybridPracticeSubject.entries, limit = 2) { topic, tile ->
            PracticeSubjectTile(topic, groups[topic].orEmpty().size, term.isEmpty() && subject == topic, tile) {
                modeQuery = ""
                subject = topic
                scope.launch { modeListAnchor.bringIntoView() }
            }
        }
        if (term.isEmpty()) {
            Text(subject?.let { "${it.label} modes" } ?: "All modes",
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.bringIntoViewRequester(modeListAnchor))
            if (subject != null) {
                TextButton(onClick = { subject = null }) { Text("All ${ordinaryModes.size} modes") }
            }
            modeResults()
        }
        OutlinedButton(onClick = { configuring = true }) { Text("Customize practice") }
        TextButton(onClick = { showStarterSets = !showStarterSets }) {
            Text(if (showStarterSets) "Hide starter sets" else "Browse starter sets")
        }
        if (showStarterSets) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StarterPractice.entries.forEach { starter ->
                    OutlinedButton(enabled = !busy, onClick = {
                        editing = null
                        showSaveSet = true
                        name = starter.label
                        model.configureStarter(starter)
                    }) { Text(starter.label) }
                }
            }
        }
    }
    if (configuring) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { configuring = false }) { Text("Browse modes") }
            val subjectMode = hybridPracticeSubject(mode)
            Surface(shape = MaterialTheme.shapes.medium, color = practiceTint(subjectMode.accent),
                contentColor = MaterialTheme.colorScheme.onSurface) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(subjectMode.symbol, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.headlineSmall)
                    Text("SET UP ROUND", style = MaterialTheme.typography.labelMedium)
                    Text(mode.title, style = MaterialTheme.typography.headlineSmall)
                    Text(mode.answerKind.formatLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val status = eligibility
            Text(status?.let { practiceReadinessLabel(mode, it) } ?: "Checking eligible questions.",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (status != null && status.nextFacts.isNotEmpty()) {
                val topic = when (mode) {
                    PracticeMode.ESTIMATE_RIVER_LENGTH, PracticeMode.RANK_RIVER_LENGTH -> "Study river lengths"
                    else -> if (status.ready == 0) "Study required facts" else "Study more"
                }
                OutlinedButton(onClick = { openStudy(status.nextFacts) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(topic) }
            }
            if (status?.total == 0) TextButton(onClick = {
                scope.launch { regionAnchor.bringIntoView() }
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Change scope") }
            Button(enabled = !busy && (available ?: 0) > 0, onClick = { model.start(countries, config) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Start round") }
            Text("Region", Modifier.bringIntoViewRequester(regionAnchor), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(scopes.isEmpty(), onClick = { scopeValue = "[]" }, label = { Text("World") })
                TextButton(onClick = { scopeValue = encodeScopes(setOf("c:North America", "c:South America")) }) { Text("Americas") }
                TextButton(onClick = { scopeValue = encodeScopes(setOf("c:Europe", "c:Asia")) }) { Text("Europe + Asia") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                continents.keys.forEach { label ->
                    val key = "c:$label"
                    FilterChip(selected = key in scopes, onClick = { toggleScope(key) }, label = { Text(label) })
                }
            }
            LaunchedEffect(Unit) { loadMap() }
            val preview = geography.geometry
            if (preview != null && !showItemMap) {
                QuizMap(preview, scopes, countries, MapHighlights(),
                    viewport = Modifier.fillMaxWidth().heightIn(max = 200.dp).aspectRatio(2f)) {}
            } else if (geography.failed) {
                TextButton(onClick = loadMap) { Text("Retry map preview") }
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
            TextButton(onClick = { showFilters = !showFilters }) {
                Text(if (showFilters) "Hide advanced customization" else "Advanced customization")
            }
            if (showFilters) {
                if (mode !in standaloneModes) {
                    Text("Additional modes", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ordinaryModes.filter { it != mode && it !in standaloneModes }.forEach { item ->
                            FilterChip(item in extras, onClick = {
                                extraModeKeys = encodeScopes(if (item in extras) extras.map { it.name }.toSet() - item.name
                                    else extras.map { it.name }.toSet() + item.name)
                            }, label = { Text(item.title) })
                        }
                    }
                }
                if (countryMode) {
                    TextButton(onClick = { showItemMap = !showItemMap }) {
                        Text(if (showItemMap) "Hide country picker" else "Choose countries on map")
                    }
                    if (showItemMap) {
                        LaunchedEffect(Unit) { loadMap() }
                        Text("Tap a country to add or remove it. You can also search by name below.")
                        val geometry = geography.geometry
                        if (geometry != null) {
                            QuizMap(
                                geometry, scopes, countries, MapHighlights(found = codes),
                                onSelect = ::toggleFixedItem,
                            )
                        } else if (geography.failed) {
                            TextButton(onClick = loadMap) { Text("Retry map") }
                        } else {
                            Text("Opening the map.")
                        }
                    }
                }
                OutlinedTextField(
                    itemQuery, { itemQuery = it }, Modifier.fillMaxWidth(),
                    label = { Text("Search items to include") }, singleLine = true,
                )
                val entries = remember(countries, features, physical, countryMode) {
                    (if (countryMode) countries.map { it.code to it.name } else emptyList()) +
                        (if (physical) features.filterNot { it.catalogOnly }.map { it.id to it.name } else emptyList())
                }
                val matches = remember(entries, itemQuery, codes) {
                    val term = normalize(itemQuery)
                    entries.filter { it.first in codes } +
                        if (term.isBlank()) emptyList() else entries.asSequence()
                            .filter { (id, label) -> id !in codes && (normalize(label).contains(term) || normalize(id) == term) }
                            .take(8).toList()
                }
                Text(if (codes.isEmpty()) "Dynamic set · all eligible items" else "Fixed items · ${codes.size} selected")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    matches.forEach { (id, label) ->
                        FilterChip(id in codes, onClick = { toggleFixedItem(id) },
                            label = { Text(label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PracticeFocus.entries.forEach { item ->
                        FilterChip(selected = focus == item, onClick = { focus = item }, label = { Text(item.label) })
                    }
                }
                if (mode.answerKind in setOf(PracticeAnswerKind.CHOICE, PracticeAnswerKind.NUMBER) || extras.isNotEmpty()) {
                    Text("Difficulty", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PracticeDifficulty.entries.forEach { filter ->
                            FilterChip(difficulty == filter, onClick = { difficulty = filter }, label = { Text(filter.label) })
                        }
                    }
                }
                if (mode !in standaloneModes) {
                    FilterChip(oneMinute, onClick = { oneMinute = !oneMinute }, label = { Text("60-second timer") })
                }
            }
            if (mode != PracticeMode.TYPE_ALL && mode != PracticeMode.TYPE_ALL_CAPITALS) {
                Text("Round length")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 0).forEach { length ->
                        FilterChip(selected = roundLength == length, onClick = { roundLength = length },
                            label = { Text(if (length == 0) "All" else length.toString()) })
                    }
                }
            }
             if (editing == null) {
                OutlinedButton(onClick = { showSaveSet = !showSaveSet },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (showSaveSet) "Hide set options" else "Save as set")
                }
            }
        }
    }
    if (configuring && (showSaveSet || editing != null)) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (editing == null) "Save this setup" else "Edit practice set", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(name, { if (it.length <= 60) name = it }, Modifier.fillMaxWidth(),
                label = { Text("Set name") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(enabled = !busy && name.isNotBlank() && (available ?: 0) > 0, onClick = {
                    model.saveSet(editing, name, config)
                    editing = null
                    name = ""
                }) { Text(if (editing == null) "Save set" else "Update set") }
                if (editing != null) TextButton(onClick = { editing = null; name = "" }) { Text("Cancel") }
            }
        }
    }
    Text("Saved sets", Modifier.bringIntoViewRequester(savedSetsAnchor), style = MaterialTheme.typography.titleLarge)
    if (sets.isEmpty()) {
        Text("Turn a favorite setup into a saved set to play it again later.")
        TextButton(onClick = { showSaveSet = true; configuring = true }) { Text("Create a set") }
    }
    for (set in sets) {
        val setConfig = remember(set) { savedConfig(set) }
        val setMode = setConfig.mode
        val setScopes = setConfig.scopes
        val record = records.firstOrNull { it.setId == set.id }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(set.name, style = MaterialTheme.typography.titleLarge)
                Text((listOf(setMode) + setConfig.additionalModes).joinToString(" · ") { it.title })
                if (setScopes.isEmpty()) Text("World")
                else Text(setScopes.joinToString(" · ") { it.substringAfter(':').substringAfterLast('|') })
                if (setConfig.countryCodes.isNotEmpty()) {
                    Text("${setConfig.countryCodes.size} fixed items")
                }
                if (setConfig.focus != PracticeFocus.ALL) Text(setConfig.focus.label)
                record?.let {
                    Text("${it.completions} completed · Best ${it.bestScore} points · ${it.bestAccuracy}% accuracy")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(enabled = !busy, onClick = {
                        model.start(countries, setConfig, set)
                    }) { Text("Play") }
                    TextButton(onClick = {
                        mode = setMode
                        scopeValue = encodeScopes(setScopes)
                        itemKeys = encodeScopes(setConfig.countryCodes)
                        extraModeKeys = encodeScopes(setConfig.additionalModes.mapTo(mutableSetOf()) { it.name })
                        focus = setConfig.focus
                        difficulty = setConfig.difficulty
                        oneMinute = setConfig.oneMinute
                        if (setConfig.countryCodes.isNotEmpty() || focus != PracticeFocus.ALL) showFilters = true
                        roundLength = set.length
                        editing = set.id
                        name = set.name
                        configuring = true
                    }) { Text("Edit") }
                    TextButton(onClick = { historySetId = set.id }) { Text("History") }
                    TextButton(enabled = !busy, onClick = { model.duplicate(set) }) { Text("Duplicate") }
                    TextButton(enabled = !busy, onClick = { deleting = set }) { Text("Delete") }
                }
            }
        }
    }
    TextButton(onClick = openNotebook) { Text("Mistake notebook") }
    sets.firstOrNull { it.id == historySetId }?.let { set ->
        SavedSetHistory(
            set = set,
            model = model,
            onDismiss = { historySetId = null },
            replay = { id ->
                historySetId = null
                model.replay(countries, id)
            },
            busy = busy,
        )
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

@Composable
private fun SavedSetHistory(
    set: SavedPracticeSet,
    model: PracticeViewModel,
    onDismiss: () -> Unit,
    replay: (String) -> Unit,
    busy: Boolean,
) {
    val history = remember(model, set.id) { model.historyForSet(set.id) }
    val rounds by history.collectAsStateWithLifecycle(initialValue = emptyList())
    val dates = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(set.name + " history") },
        text = {
            if (rounds.isEmpty()) {
                Text("No completed rounds for this set yet.")
            } else {
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rounds, key = { it.id }) { round ->
                        Column {
                            Text(dates.format(Date(round.endedAt)), style = MaterialTheme.typography.titleSmall)
                            Text("${round.correct}/${round.total} correct · ${round.score} points")
                            TextButton(enabled = !busy, onClick = { replay(round.id) }) { Text("Replay round") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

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
    val canDescribeLocation = !map && (question.locations.isNotEmpty() ||
        question.mode in setOf(PracticeMode.NAME_HIGHLIGHT, PracticeMode.TYPE_HIGHLIGHT, PracticeMode.NEIGHBOR))
    var describesLocation by rememberSaveable(run.row.id, run.row.position) { mutableStateOf(false) }
    var revealedLocation by rememberSaveable(run.row.id, run.row.position) { mutableStateOf(false) }
    if (canDescribeLocation && feedback == null && geography.geometry != null) {
        val geometry = geography.geometry
        TextButton(onClick = {
            describesLocation = !describesLocation
            if (describesLocation) revealedLocation = true
        },
            modifier = Modifier.heightIn(min = 48.dp)) {
            Text(if (describesLocation) "Hide map descriptions" else "Describe map positions")
        }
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
    val showFeedbackBeforeMap = map || question.locations.isNotEmpty() || question.highlightedCode != null
    if (feedback != null && showFeedbackBeforeMap) {
        PracticeAnswerFeedback(run, feedback, busy, model::next, bringActionIntoView = true)
    }
    if (question.locations.isNotEmpty()) {
        LaunchedEffect(Unit) { loadMap() }
        geography.geometry?.let { geometry ->
            val terrain = question.locations.first().value.startsWith("mountain-") ||
                question.mode == PracticeMode.FIND_RANGE || question.mode == PracticeMode.FIND_PEAK
            val water = question.locations.first().value.startsWith("rivers-") ||
                question.locations.first().value.startsWith("lakes-")
            ExpandablePracticeMap(question.prompt, feedback != null) { viewport ->
                if (question.locations.size == 1) GeographyMap(geometry, countries, question.locations.first().shape,
                    pacific = false, river = water, terrain = terrain, modifier = viewport)
                else PracticeLocationMap(geometry, countries, question.locations,
                    correct = question.answer.takeIf { feedback != null },
                    incorrect = feedback?.takeUnless { it.correct }?.let { wrong ->
                        question.choices.firstOrNull { it.label == wrong.submitted }?.value
                    },
                    terrain = terrain, modifier = viewport,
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
                QuizMap(geometry, decodeScopes(run.row.scopeKeys), countries,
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
            PracticeAnswerKind.CHOICE -> {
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
private fun PracticeResult(
    run: PracticeRun, countries: List<Country>, geography: MapContent, loadMap: () -> Unit,
    model: PracticeViewModel, busy: Boolean, nextAction: String, onNext: () -> Unit, openNotebook: () -> Unit,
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
    val correct = run.attempts.filter { it.correct }.mapTo(mutableSetOf()) { it.targetCode }
    val missed = run.missed()
    Button(enabled = !busy, onClick = {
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
                 TextButton(onClick = openNotebook) { Text("Mistake notebook") }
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
