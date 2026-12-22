package com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.CountryStatistics
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.normalize
import com.ryaneid.atlascraft.nativev2.domain.StudyRegion
import com.ryaneid.atlascraft.nativev2.ui.ForegroundStudyCredit
import com.ryaneid.atlascraft.nativev2.ui.studyViewport
import com.ryaneid.atlascraft.nativev2.ui.rooms.StudyRegionControls
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomRow
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone
import java.text.NumberFormat

internal const val FACT_LEARN = "learn/world-facts"
internal const val FACT_PRACTICE = "practice/world-facts"
internal const val FACT_SETUP = "practice/world-facts/setup"

internal val worldFactRoom = PracticeRoomSpec(
    "world-facts", "Practice world facts", "Fact modes", "Compare sourced numbers, not guesses",
    listOf(PracticeMode.POPULATION, PracticeMode.AREA, PracticeMode.HIGHER_LOWER, PracticeMode.RANK_POPULATION,
        PracticeMode.ESTIMATE_POPULATION, PracticeMode.RANK_AREA, PracticeMode.RANK_DENSITY),
    R.drawable.art_facts_room, { content -> WorldFactSurface(content) }, compactScope = true, previewMap = false,
)

internal enum class CountryMeasure(val skill: String, val label: String, val unit: String) {
    Population("population", "Population", "people"),
    Area("area", "Land area", "km² of land"),
    Density("density", "Population density", "people per km² of land");

    fun read(stats: CountryStatistics?): Number? = when (this) {
        Population -> stats?.population
        Area -> stats?.landKm2
        Density -> stats?.landKm2?.takeIf { it > 0.0 }?.let { area -> stats.population?.div(area) }
    }
}

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFE8D49F, 0xFF3D2F14),
        primaryContainer = tone(0xFF4E432A, 0xFFFFF1CF),
        secondary = tone(0xFFC1D1B5, 0xFF273824),
        secondaryContainer = tone(0xFF354637, 0xFFEBF0E5),
        background = tone(0xFF262620, 0xFFF6F3E6),
        surface = tone(0xFF33332A, 0xFFF6F3E6),
        surfaceVariant = tone(0xFF404133, 0xFFE7E3CD),
        outline = 0xFFACA78D, outlineVariant = 0xFF736E57,
    ),
    light = RoomColors(
        primary = tone(0xFF6F5729, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF3E8C4, 0xFF3C301B),
        secondary = tone(0xFF48604A, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFE5ECD9, 0xFF2C3C2D),
        background = tone(0xFFFAF8EE, 0xFF34342B),
        surface = tone(0xFFFFFDF7, 0xFF34342B),
        surfaceVariant = tone(0xFFEFEDDF, 0xFF4A493D),
        outline = 0xFF827659, outlineVariant = 0xFFACA181,
    ),
)

@Composable
internal fun WorldFactSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorldFactLearning(
    countries: List<Country>, data: GeographyData?, failed: Boolean, retry: () -> Unit,
    studied: List<String>?, study: (Set<String>) -> Unit, practice: (String) -> Unit,
) {
    var measure by rememberSaveable { mutableStateOf(CountryMeasure.Population) }
    var query by rememberSaveable { mutableStateOf("") }
    var selection by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf("") }
    var intentionalLookup by rememberSaveable { mutableStateOf(false) }
    var chooserObscures by remember { mutableStateOf(false) }
    val known = remember(studied) { studied?.toHashSet() }
    val results = remember(countries, data, query, measure, scope) {
        val term = normalize(query)
        val region = StudyRegion.fromKey(scope) ?: StudyRegion.World
        countries.asSequence().filter { region.contains(it) && measure.read(data?.countries?.get(it.code)) != null }
            .filter { term.isEmpty() || normalize(it.name).contains(term) || normalize(it.code) == term }
            .sortedBy { it.name }.toList()
    }
    val selected = countries.firstOrNull { it.code == selection }
    val list = rememberLazyListState()
    LaunchedEffect(selection) { list.scrollToItem(0) }
    val formatter = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    WorldFactSurface {
        LazyColumn(Modifier.fillMaxSize().imePadding(), state = list, contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (selected == null && query.isBlank()) item("banner") {
                RoomBanner(R.drawable.art_facts_room, "World facts lab", "Study the numbers behind the map")
            }
            item("region") {
                StudyRegionControls(countries, scope, choose = {
                    scope = it
                    selection = ""
                    query = ""
                    intentionalLookup = false
                }, reportChooserVisible = { chooserObscures = it })
            }
            item("measures") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CountryMeasure.entries.forEach { topic ->
                        FilterChip(selected = topic == measure, onClick = { measure = topic },
                            label = { Text(topic.label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
            if (data == null) item("loading") {
                if (failed) OutlinedButton(onClick = retry) { Text("Retry offline facts") }
                else Text("Opening the offline facts.")
            } else if (selected != null) {
                item("detail") {
                    val value = measure.read(data.countries[selected.code])
                    val key = "country.${selected.code}.${measure.skill}"
                    var valueVisible by remember(key) { mutableStateOf(false) }
                    val recorded = known?.contains(key) == true
                    ForegroundStudyCredit(key, !intentionalLookup && !chooserObscures && !recorded &&
                        known != null && value != null && valueVisible) { study(setOf(key)) }
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(selected.name, style = MaterialTheme.typography.titleLarge)
                            Text(measure.label, style = MaterialTheme.typography.labelLarge)
                            if (value == null) Text("No value in this snapshot.")
                            else {
                                Text(formatter.format(value), Modifier.studyViewport(0.8f) { valueVisible = it },
                                    style = MaterialTheme.typography.headlineMedium)
                                Text(measure.unit)
                                if (measure == CountryMeasure.Density) Text("Population divided by land area.")
                                Text("World Bank, ${data.year} observations", style = MaterialTheme.typography.bodySmall)
                                if (recorded) Text("Studied",
                                    Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                                else if (intentionalLookup) Button(onClick = { study(setOf(key)) }, enabled = known != null,
                                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) { Text("Mark studied") }
                            }
                        }
                    }
                }
                item("change-country") { RoomRow("Choose another country") { selection = ""; query = ""; intentionalLookup = false } }
                item("practice") { RoomRow("Practice world facts") { practice(scope) } }
            } else {
                item("search") {
                    OutlinedTextField(query, { query = it.take(80) }, Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text("Search countries to study") })
                }
                if (results.isEmpty()) item("empty") { Text("No matching country with this fact.") }
                items(results, key = Country::code) { country ->
                    RoomRow(country.name) {
                        intentionalLookup = query.isNotBlank()
                        selection = country.code
                        query = ""
                    }
                }
            }
        }
    }
}
