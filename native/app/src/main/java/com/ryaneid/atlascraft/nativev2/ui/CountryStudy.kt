package com.ryaneid.atlascraft.nativev2.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.COUNTRY_STUDY_FINISHED
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.studySubregion
import com.ryaneid.atlascraft.nativev2.domain.nextCountryStudyPosition
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import androidx.glance.appwidget.updateAll
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomRow
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.CountryBanner
import com.ryaneid.atlascraft.nativev2.widget.AtlasWidget
import com.ryaneid.atlascraft.nativev2.widget.countryStudyViewPreferences
import com.ryaneid.atlascraft.nativev2.widget.readWidgetCountryStudyRegion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StudyPicker { CONTINENT, SUBREGION, COUNTRY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CountryStudy(
    countries: List<Country>,
    map: MapContent,
    studied: List<String>?,
    loadMap: () -> Unit,
    markStudied: (Set<String>) -> Unit,
    openRoom: () -> Unit,
    openCountryProfile: (String, GeographyVisit) -> Unit,
    openPractice: (Set<String>) -> Unit,
) {
    // This only restores the view. Actual learning evidence lives in the existing study store.
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences(countryStudyViewPreferences, Context.MODE_PRIVATE) }
    val widgetScope = rememberCoroutineScope()
    var continent by rememberSaveable { mutableStateOf(preferences.getString("continent", "").orEmpty()) }
    var subregion by rememberSaveable { mutableStateOf(preferences.getString("subregion", "").orEmpty()) }
    var selection by rememberSaveable { mutableStateOf(preferences.getString("selection", "").orEmpty()) }
    var intentionalLookup by rememberSaveable { mutableStateOf(preferences.getBoolean("intentionalLookup", false)) }
    var position by rememberSaveable { mutableIntStateOf(preferences.getInt("position", -1)) }
    var remainingOnly by rememberSaveable { mutableStateOf(preferences.getBoolean("remainingOnly", false)) }
    var picker by rememberSaveable { mutableStateOf<StudyPicker?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { loadMap() }

    fun persist() {
        val before = readWidgetCountryStudyRegion(preferences)
        preferences.edit().putString("continent", continent).putString("subregion", subregion)
            .putString("selection", selection).putInt("position", position).putBoolean("remainingOnly", remainingOnly)
            .putBoolean("intentionalLookup", intentionalLookup).apply()
        if (before != readWidgetCountryStudyRegion(preferences)) {
            widgetScope.launch { AtlasWidget().updateAll(context.applicationContext) }
        }
    }

    val continents = remember(countries) { countries.map(Country::continent).distinct().sorted() }
    val subregions = remember(countries, continent) {
        countries.filter { it.continent == continent }.map(Country::studySubregion)
            .filter(String::isNotBlank).distinct().sorted()
    }
    val scope = when {
        continent.isEmpty() -> ""
        subregion.isEmpty() -> "c:$continent"
        else -> "r:$continent|$subregion"
    }
    val scoped = remember(countries, scope) { countries.filter { it.inScope(scope) } }
    val counts = remember(studied) { StudiedFacts(studied.orEmpty()) }
    val guided = position in scoped.indices
    val current = if (guided) scoped[position] else scoped.firstOrNull { it.code == selection }
    fun field(country: Country) = "country.${country.code}.location"
    val locationIds = remember(scoped) { scoped.map(::field) }
    val learnedLocations = remember(locationIds, counts) { locationIds.filterTo(hashSetOf()) { it in counts } }
    val visibleCountryCodes = remember(scoped) { scoped.mapTo(hashSetOf(), Country::code) }
    val selectedScopes = remember(scope) { if (scope.isBlank()) emptySet() else setOf(scope) }
    val learnedCount = learnedLocations.size
    fun startRound(unstudiedOnly: Boolean) {
        remainingOnly = unstudiedOnly
        position = nextCountryStudyPosition(locationIds, learnedLocations, from = -1, remainingOnly = remainingOnly)
        selection = ""
        intentionalLookup = false
        persist()
    }
    fun moveNext() {
        if (guided) position = nextCountryStudyPosition(locationIds, learnedLocations, from = position,
            remainingOnly = remainingOnly)
        persist()
    }
    LaunchedEffect(pending, counts) {
        val id = pending ?: return@LaunchedEffect
        if (id in counts) {
            pending = null
        } else {
            delay(3_000)
            pending = null
        }
    }
    val geometry = map.geometry
    val list = rememberLazyListState()
    val mapVisible by remember(list) { derivedStateOf {
        val layout = list.layoutInfo
        layout.visibleItemsInfo.firstOrNull { it.key == "country-study-map" }?.let { item ->
            val visible = minOf(item.offset + item.size, layout.viewportEndOffset) -
                maxOf(item.offset, layout.viewportStartOffset)
            item.size > 0 && visible >= item.size / 2
        } == true
    } }
    val currentSkill = current?.let(::field)
    val credited = currentSkill != null && currentSkill in counts
    ForegroundStudyCredit(currentSkill,
        !intentionalLookup && !credited && picker == null && studied != null && geometry != null && mapVisible) {
        currentSkill?.let { markStudied(setOf(it)) }
    }
    // After selecting a country, bring its facts into view instead of keeping
    // the scroll position from a previous zoomed map or open picker.
    LaunchedEffect(selection, guided) {
        if (current != null) list.scrollToItem(0)
    }
    fun LazyListScope.countryStudyMap() {
        item("country-study-map") {
            if (geometry != null) {
                QuizMap(geometry, selectedScopes, countries, MapHighlights(selection = current?.code),
                    focusCodes = current?.let { setOf(it.code) }.orEmpty(),
                    viewport = Modifier.fillMaxWidth().heightIn(max = 360.dp).aspectRatio(1.45f),
                    keepScope = true, showZoomControls = current == null) { code ->
                    if (!guided && code in visibleCountryCodes) {
                        selection = code
                        intentionalLookup = false
                        position = -1
                        persist()
                    }
                }
            } else if (map.failed) {
                TextButton(onClick = loadMap) { Text("Retry map") }
            } else Text("Loading offline map.")
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = list,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (current == null && position != COUNTRY_STUDY_FINISHED) item {
            CountryBanner("Country atlas", "Learn one region at a time")
        }
        if (current != null) item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (guided) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(if (remainingOnly) "${scoped.size - learnedCount} to study" else "${position + 1} of ${scoped.size}",
                        style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(onClick = { position = -1; persist() },
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Stop study round") }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        CountryFlag(current.code, Modifier.size(38.dp, 27.dp), null)
                        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                            Text(current.name, style = MaterialTheme.typography.titleLarge)
                            Text(current.capital, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (current != null) countryStudyMap()
        if (current != null && currentSkill != null) item {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                itemVerticalAlignment = Alignment.CenterVertically) {
                if (guided) {
                    if (credited) Button(onClick = ::moveNext, modifier = Modifier.heightIn(min = 48.dp)) { Text("Next country") }
                    else OutlinedButton(onClick = ::moveNext, modifier = Modifier.heightIn(min = 48.dp)) { Text("Skip") }
                } else {
                    OutlinedButton(onClick = { openCountryProfile(current.code,
                                if (intentionalLookup) GeographyVisit.LOOKUP else GeographyVisit.STUDY) },
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Country profile") }
                    if (credited) Text("Studied", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    else if (intentionalLookup) OutlinedButton(
                        enabled = pending == null && studied != null && geometry != null,
                        onClick = { pending = currentSkill; markStudied(setOf(currentSkill)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(if (pending == currentSkill) "Saving" else "Mark studied") }
                }
            }
        }
        if (!guided) item {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScopeButton(continent.ifBlank { "Choose continent" }, "Choose continent") {
                    picker = StudyPicker.CONTINENT
                }
                if (subregions.isNotEmpty()) ScopeButton(subregion.ifBlank { "Choose subregion" }, "Choose subregion") {
                    picker = StudyPicker.SUBREGION
                }
            }
        }
        if (countries.isEmpty()) {
            item { Text("Opening the country catalog.") }
        } else {
            if (!guided) item {
                Text(if (scoped.size == 1) "1 country" else "${scoped.size} countries",
                    style = MaterialTheme.typography.labelLarge)
                if (scoped.isNotEmpty()) {
                    Text("$learnedCount studied", style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(progress = { learnedCount.toFloat() / scoped.size },
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp))
                }
            }
            if (!guided) item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hasRemaining = learnedCount in 1 until scoped.size
                    Button(onClick = { startRound(hasRemaining) },
                        enabled = scoped.isNotEmpty() && geometry != null && studied != null,
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (hasRemaining) "Study remaining" else if (learnedCount > 0) "Study this region again" else "Start study round")
                    }
                    OutlinedButton(onClick = { query = ""; picker = StudyPicker.COUNTRY },
                        enabled = scoped.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Choose a country")
                    }
                }
                if (learnedCount > 0) OutlinedButton(onClick = { openPractice(selectedScopes) },
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("Practice this region") }
                if (position == COUNTRY_STUDY_FINISHED) {
                    Text(if (learnedCount == scoped.size) "Region studied. Try recalling it in Practice."
                        else "${scoped.size - learnedCount} locations left to study.",
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (current == null && !guided) item { Text("Tap a country on the map to explore it.") }
            if (current == null) countryStudyMap()
            if (!guided) item {
                OutlinedButton(onClick = openRoom, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Practice countries")
                }
            }
        }
    }
    picker?.let { kind ->
        val choices = when (kind) {
            StudyPicker.CONTINENT -> listOf("" to "World") + continents.map { it to it }
            StudyPicker.SUBREGION -> listOf("" to "All $continent") + subregions.map { it to it }
            StudyPicker.COUNTRY -> scoped.sortedBy(Country::name)
                .filter { it.name.contains(query.trim(), ignoreCase = true) }.map { it.code to it.name }
        }
        AlertDialog(onDismissRequest = { picker = null }, title = {
            Text(when (kind) {
                StudyPicker.CONTINENT -> "Continent"
                StudyPicker.SUBREGION -> "Subregion"
                StudyPicker.COUNTRY -> "Countries"
            })
        }, text = {
            Column {
                if (kind == StudyPicker.COUNTRY) OutlinedTextField(query, { query = it.take(60) },
                    label = { Text("Search countries") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(choices, key = { it.first }) { (value, label) ->
                        RoomRow(label) {
                            when (kind) {
                                StudyPicker.CONTINENT -> { continent = value; subregion = ""; selection = "" }
                                StudyPicker.SUBREGION -> { subregion = value; selection = "" }
                                StudyPicker.COUNTRY -> selection = value
                            }
                            intentionalLookup = kind == StudyPicker.COUNTRY && query.isNotBlank()
                            position = -1
                            remainingOnly = false
                            persist()
                            picker = null
                        }
                    }
                }
            }
        }, confirmButton = { OutlinedButton(onClick = { picker = null }) { Text("Close") } })
    }
}

@Composable
private fun ScopeButton(label: String, description: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)
        .semantics { contentDescription = description; stateDescription = label }) { Text(label) }
}
