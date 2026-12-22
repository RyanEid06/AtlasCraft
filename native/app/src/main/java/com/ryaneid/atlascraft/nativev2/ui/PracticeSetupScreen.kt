package com.ryaneid.atlascraft.nativev2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.PracticeAnswerKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeDifficulty
import com.ryaneid.atlascraft.nativev2.domain.PracticeEligibility
import com.ryaneid.atlascraft.nativev2.domain.PracticeFocus
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.StarterPractice
import com.ryaneid.atlascraft.nativev2.domain.normalize
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import com.ryaneid.atlascraft.nativev2.domain.practiceFeatureChoices
import com.ryaneid.atlascraft.nativev2.domain.searchPracticeModes
import com.ryaneid.atlascraft.nativev2.domain.standaloneModes
import com.ryaneid.atlascraft.nativev2.domain.studySubregion
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomRow
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
internal fun PracticeSetup(
    countries: List<Country>,
    geography: MapContent,
    loadMap: () -> Unit,
    model: PracticeViewModel,
    busy: Boolean,
    studied: List<String>?,
    openNotebook: () -> Unit,
    openStudy: (List<String>) -> Unit,
    onSetupOpened: () -> Unit,
    room: PracticeRoomSpec?,
    openSubject: (HybridPracticeSubject) -> Boolean,
) {
    val lockedModes = room?.modes
    val compactScope = room?.compactScope == true
    val sets by model.sets.collectAsStateWithLifecycle()
    val records by model.setRecords.collectAsStateWithLifecycle()
    val paused by model.pausedRounds.collectAsStateWithLifecycle()
    var mode by rememberSaveable(room?.key) { mutableStateOf(lockedModes?.firstOrNull() ?: PracticeMode.CAPITAL_MATCH) }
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
    var subject by rememberSaveable(room?.key) { mutableStateOf<HybridPracticeSubject?>(HybridPracticeSubject.COUNTRIES) }
    var subjectLocked by rememberSaveable(room?.key) { mutableStateOf(lockedModes != null) }
    var modeQuery by rememberSaveable { mutableStateOf("") }
    var showPaused by rememberSaveable { mutableStateOf(false) }
    val savedSetsAnchor = remember { BringIntoViewRequester() }

    val regionAnchor = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var configuring by rememberSaveable(room?.key) { mutableStateOf(lockedModes != null) }
    LaunchedEffect(configuring) { if (configuring) onSetupOpened() }
    BackHandler(enabled = configuring) { configuring = false }
    var showRegions by remember { mutableStateOf(false) }
    var showScopeEditor by rememberSaveable(room?.key) { mutableStateOf(!compactScope) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var revealOptions by remember { mutableStateOf(false) }
    val optionsAnchor = remember { BringIntoViewRequester() }
    var showSaveSet by rememberSaveable { mutableStateOf(false) }
    var showItemMap by rememberSaveable { mutableStateOf(false) }
    var showItemPicker by rememberSaveable { mutableStateOf(false) }
    var showStarterSets by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedPracticeSet?>(null) }
    var historySetId by rememberSaveable { mutableStateOf<String?>(null) }
    val scopes = remember(scopeValue) { decodeScopes(scopeValue) }
    val codes = remember(itemKeys) { decodeScopes(itemKeys) }
    val extras = remember(extraModeKeys) { decodeScopes(extraModeKeys).mapTo(mutableSetOf(), PracticeMode::valueOf) }
    val physical = mode in physicalModes || extras.any { it in physicalModes }
    val countryMode = mode !in physicalModes || extras.any { it !in physicalModes }
    val needsRoomBank = room?.hasFixedCatalog == true
    var features by remember { mutableStateOf<List<GeographyFeature>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var retryBank by remember { mutableIntStateOf(0) }
    LaunchedEffect(configuring, physical, showFilters, needsRoomBank, retryBank) {
        if (configuring && physical && (showFilters || needsRoomBank) && !loaded) {
            failed = false
            try {
                features = model.practiceFeatures()
                loaded = true
            } catch (_: java.io.IOException) {
                failed = true
            } catch (_: org.json.JSONException) {
                failed = true
            }
        }
    }
    val roomCodes = remember(room, features, codes) { room?.scopedFeatures(features, codes) }
    val config = PracticeConfig(mode, scopes, roundLength.takeIf { it > 0 }, roomCodes ?: codes, focus, extras, difficulty, oneMinute)
    val validBank = roomCodes == null || roomCodes.isNotEmpty()
    val shownFeatures = remember(room, features) {
        val allowed = room?.scopedFeatures(features, emptySet())
        if (allowed == null) features else features.filter { it.id in allowed }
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
            showFilters = room == null && (it.countryCodes.isNotEmpty() || it.focus != PracticeFocus.ALL ||
                it.additionalModes.isNotEmpty())
            model.consumePreset()
        }
    }
    LaunchedEffect(configuring, config, countries, skills, studied, validBank) {
        if (configuring && studied != null && validBank) eligibility = model.previewEligibility(countries, config)
    }
    val continents = remember(countries) { countries.groupBy { it.continent } }
    fun toggleScope(value: String) {
        scopeValue = encodeScopes(if (value in scopes) scopes - value else scopes + value)
    }
    fun toggleFixedItem(id: String) {
        val selected = decodeScopes(itemKeys)
        itemKeys = encodeScopes(if (id in selected) selected - id else selected + id)
    }
    if (room != null && !configuring) {
        RoomBanner(room.art, room.title, room.description)
        room.modes.forEach { item ->
            RoomRow(room.modeLabel(item)) {
                mode = item
                itemKeys = "[]"
                extraModeKeys = "[]"
                configuring = true
            }
        }
    } else if (!configuring) {
        val groups = remember { ordinaryModes.groupBy(::hybridPracticeSubject) }
        val term = normalize(modeQuery)
        val displayed = remember(modeQuery, subject, subjectLocked) {
            if (term.isEmpty()) {
                subject?.let { groups[it].orEmpty() } ?: ordinaryModes
            } else searchPracticeModes(modeQuery) { hybridPracticeSubject(it).label }
                .filter { !subjectLocked || subject == hybridPracticeSubject(it) }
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
                Text(if (subjectLocked && subject != null) "No modes match in ${subject?.label}." else "No modes match. Try a mode name or subject.")
                TextButton(onClick = { modeQuery = ""; subject = null; subjectLocked = false }) { Text("Clear filters") }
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
        if (subjectLocked) {
            TextButton(onClick = { subjectLocked = false; subject = null; modeQuery = "" },
                modifier = Modifier.heightIn(min = 48.dp)) { Text("Change subject") }
        } else if (term.isEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HybridPracticeSubject.entries.forEach { topic ->
                    FilterChip(selected = subject == topic, label = { Text(topic.label) }, onClick = {
                        if (!openSubject(topic)) {
                            modeQuery = ""
                            subject = topic
                            subjectLocked = true
                            groups[topic]?.firstOrNull()?.let { mode = it }
                            itemKeys = "[]"
                            extraModeKeys = "[]"
                            editing = null
                        }
                    }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
        }
        if (term.isNotEmpty()) modeResults()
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
        if (term.isEmpty()) {
            Text(subject?.let { "${it.label} modes" } ?: "All modes",
                style = MaterialTheme.typography.titleLarge)
            if (subject != null && !subjectLocked) {
                TextButton(onClick = { subject = null; subjectLocked = false }) { Text("All ${ordinaryModes.size} modes") }
            }
            modeResults()
        }
        OutlinedButton(onClick = { configuring = true }) { Text("Customize practice") }
        if (!subjectLocked) TextButton(onClick = { showStarterSets = !showStarterSets }) {
            Text(if (showStarterSets) "Hide starter sets" else "Browse starter sets")
        }
        if (showStarterSets && !subjectLocked) {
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
            if (room != null) OutlinedButton(onClick = { configuring = false }) { Text(room.modeLabel) }
            else TextButton(onClick = { configuring = false }) { Text("Browse modes") }
            val subjectMode = hybridPracticeSubject(mode)
            if (room != null) RoomBanner(room.art, room.modeLabel(mode), mode.answerKind.formatLabel)
            else Surface(shape = MaterialTheme.shapes.medium, color = practiceTint(subjectMode.accent),
                contentColor = MaterialTheme.colorScheme.onSurface) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(subjectMode.symbol, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.headlineSmall)
                    Text("SET UP ROUND", style = MaterialTheme.typography.labelMedium)
                    Text(mode.title, style = MaterialTheme.typography.headlineSmall)
                    Text(mode.answerKind.formatLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val status = eligibility
            val statusText = when {
                failed && needsRoomBank -> "The offline lesson bank could not open."
                needsRoomBank && loaded && !validBank -> "No practice items match this scope."
                else -> status?.let { practiceReadinessLabel(mode, it) } ?: "Checking eligible questions."
            }
            Text(statusText, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (failed && needsRoomBank) OutlinedButton(onClick = { retryBank++ }) { Text("Retry lesson bank") }
            if (status != null && status.nextFacts.isNotEmpty()) {
                val topic = when (mode) {
                    PracticeMode.ESTIMATE_RIVER_LENGTH, PracticeMode.RANK_RIVER_LENGTH -> "Study river lengths"
                    else -> room?.studyLabel ?: if (status.ready == 0) "Study required facts" else "Study more"
                }
                OutlinedButton(onClick = { openStudy(status.nextFacts) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(topic) }
            }
            if (status?.total == 0 && !compactScope) TextButton(onClick = {
                scope.launch { regionAnchor.bringIntoView() }
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Change scope") }
            Button(enabled = !busy && validBank && (available ?: 0) > 0, onClick = { model.start(countries, config) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Start round") }
            if (compactScope) {
                val scopeLabel = scopes.joinToString(", ") { it.substringAfter(':').substringAfterLast('|') }
                    .ifBlank { "World" }
                OutlinedButton(onClick = { showScopeEditor = !showScopeEditor },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (showScopeEditor) "Done choosing region" else "Region: $scopeLabel")
                }
            }
            if (showScopeEditor) {
                Text("Region", Modifier.bringIntoViewRequester(regionAnchor), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(scopes.isEmpty(), onClick = { scopeValue = "[]" }, label = { Text("World") })
                    FilterChip(scopes == setOf("c:North America", "c:South America"),
                        onClick = { scopeValue = encodeScopes(setOf("c:North America", "c:South America")) }, label = { Text("Americas") })
                    FilterChip(scopes == setOf("c:Europe", "c:Asia"),
                        onClick = { scopeValue = encodeScopes(setOf("c:Europe", "c:Asia")) }, label = { Text("Europe + Asia") })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (continents.keys + if (physical) listOf("Antarctica") else emptyList()).distinct().forEach { label ->
                        val key = "c:$label"
                        FilterChip(selected = key in scopes, onClick = { toggleScope(key) }, label = { Text(label) })
                    }
                }
                if (room?.previewMap != false) {
                    LaunchedEffect(Unit) { loadMap() }
                    val preview = geography.geometry
                    if (preview != null && !showItemMap) {
                        QuizMap(preview, scopes, countries, MapHighlights(),
                            viewport = Modifier.fillMaxWidth().heightIn(max = 200.dp).aspectRatio(2f), keepScope = room != null) {}
                    } else if (geography.failed) {
                        OutlinedButton(onClick = loadMap) { Text("Retry map preview") }
                    }
                }
                OutlinedButton(onClick = { showRegions = !showRegions }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (showRegions) "Hide subregions" else "Choose subregions")
                }
                if (showRegions) {
                    for ((continent, members) in continents) {
                        val subregions = members.map(Country::studySubregion).distinct()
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
            }
            val optionsLabel = if (showFilters) "Hide round options" else "Round options"
            val toggleOptions: () -> Unit = {
                showFilters = !showFilters
                revealOptions = showFilters
                if (!showFilters && editing == null) showSaveSet = false
            }
            if (room != null && !showFilters && codes.isNotEmpty()) {
                Text(if (codes.size == 1) "1 selected item" else "${codes.size} selected items")
            }
            if (lockedModes != null) OutlinedButton(onClick = toggleOptions) { Text(optionsLabel) }
            else OutlinedButton(onClick = toggleOptions) {
                Text(if (showFilters) "Hide advanced customization" else "Advanced customization")
            }
            if (showFilters) {
                LaunchedEffect(revealOptions) {
                    if (revealOptions) {
                        withFrameNanos { }
                        optionsAnchor.bringIntoView()
                        revealOptions = false
                    }
                }
                OutlinedButton(
                    onClick = { showItemPicker = true },
                    modifier = Modifier.bringIntoViewRequester(optionsAnchor),
                ) { Text("Choose items") }
                Text(if (codes.isEmpty()) "Dynamic set · all eligible items" else "Fixed items · ${codes.size} selected")
                if (showItemPicker) {
                    val entries = remember(countries, shownFeatures, mode, extras, physical, countryMode, needsRoomBank) {
                        (if (countryMode) countries.map { it.code to it.name } else emptyList()) +
                            (if (physical) practiceFeatureChoices(shownFeatures, extras + mode, needsRoomBank)
                                .map { it.id to it.name } else emptyList())
                    }
                    val matches = remember(entries, itemQuery, codes) {
                        val term = normalize(itemQuery)
                        entries.filter { it.first in codes } +
                            if (term.isBlank()) emptyList() else entries.asSequence()
                                .filter { (id, label) -> id !in codes && (normalize(label).contains(term) || normalize(id) == term) }
                                .take(8).toList()
                    }
                    AlertDialog(
                        onDismissRequest = { showItemPicker = false },
                        title = { Text("Choose items") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = itemQuery,
                                    onValueChange = { itemQuery = it.take(80) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Search items to include") },
                                    singleLine = true,
                                )
                                if (itemQuery.isBlank() && matches.isEmpty()) {
                                    Text("Search by name to choose what this round can ask.",
                                        style = MaterialTheme.typography.bodySmall)
                                } else if (itemQuery.isNotBlank() && entries.isNotEmpty() &&
                                    matches.none { it.first !in codes }) {
                                    Text("No more matching items in this mode.", style = MaterialTheme.typography.bodySmall)
                                }
                                if (matches.isNotEmpty()) {
                                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 168.dp)) {
                                        items(matches, key = { it.first }) { (id, label) ->
                                            FilterChip(
                                                selected = id in codes,
                                                onClick = { toggleFixedItem(id) },
                                                label = { Text(label) },
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { showItemPicker = false }) { Text("Done") } },
                    )
                }
                val extraChoices = if (mode in standaloneModes) emptyList()
                    else (lockedModes ?: ordinaryModes).filter { it != mode && it !in standaloneModes }
                if (extraChoices.isNotEmpty()) {
                    Column {
                        Text("Additional modes", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            extraChoices.forEach { item ->
                                FilterChip(item in extras, onClick = {
                                    extraModeKeys = encodeScopes(if (item in extras) extras.map { it.name }.toSet() - item.name
                                        else extras.map { it.name }.toSet() + item.name)
                                }, label = { Text(room?.modeLabel(item) ?: item.title) })
                            }
                        }
                    }
                }
                if (countryMode) {
                    TextButton(onClick = { showItemMap = !showItemMap }) {
                        Text(if (showItemMap) "Hide country picker" else "Choose countries on map")
                    }
                    if (showItemMap) {
                        LaunchedEffect(Unit) { loadMap() }
                        Text("Tap a country to add or remove it. Use Choose items to search by name.")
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
             if (editing == null && (room == null || showFilters)) {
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
    val displayedSets = if (lockedModes != null) sets.filter { set ->
        val saved = savedConfig(set)
        saved.mode in lockedModes && saved.additionalModes.all { it in lockedModes } &&
                (!needsRoomBank || (saved.countryCodes.isNotEmpty() && saved.countryCodes.all { id ->
                    shownFeatures.any { it.id == id }
                }))
    } else sets
    if (lockedModes == null || displayedSets.isNotEmpty()) {
        Text("Saved sets",
            Modifier.bringIntoViewRequester(savedSetsAnchor), style = MaterialTheme.typography.titleLarge)
    }
    if (lockedModes == null && sets.isEmpty()) {
        Text("Turn a favorite setup into a saved set to play it again later.")
        TextButton(onClick = { showSaveSet = true; configuring = true }) { Text("Create a set") }
    }
    for (set in displayedSets) {
        val setConfig = remember(set) { savedConfig(set) }
        val setMode = setConfig.mode
        val setScopes = setConfig.scopes
        val record = records.firstOrNull { it.setId == set.id }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(set.name, style = MaterialTheme.typography.titleLarge)
                Text((listOf(setMode) + setConfig.additionalModes).joinToString(" · ") { it.title })
                if (setScopes.isEmpty()) {
                    Text("World")
                } else {
                    Text(setScopes.joinToString(" · ") { it.substringAfter(':').substringAfterLast('|') })
                }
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
    if (room == null) TextButton(onClick = openNotebook) { Text("Mistake notebook") }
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
