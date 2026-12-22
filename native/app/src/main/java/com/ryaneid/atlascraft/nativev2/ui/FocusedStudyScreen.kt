package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.CountryMeasure
import java.text.NumberFormat
import kotlinx.coroutines.delay

@Composable
internal fun FocusedStudyScreen(
    ids: List<String>,
    countries: List<Country>,
    geography: GeographyData?,
    map: MapContent,
    introductions: List<String>?,
    returnLabel: String,
    loadGeography: () -> Unit,
    loadMap: () -> Unit,
    onStudy: (Set<String>) -> Unit,
    replay: Boolean = false,
    mapFocus: Set<String> = emptySet(),
    onBack: () -> Unit,
) {
    val learned = remember(introductions) { introductions?.let(::StudiedFacts) }
    var replayIndex by rememberSaveable { mutableStateOf(0) }
    val activeId = if (replay) ids.getOrNull(replayIndex) else learned?.let { facts -> ids.firstOrNull { it !in facts } }
    val attribute = activeId?.substringAfterLast('.')
    val entity = activeId?.substringAfter('.')?.substringBeforeLast('.')
    val country = countries.firstOrNull { activeId?.startsWith("country.") == true && it.code == entity }
    val feature = geography?.features?.firstOrNull { activeId?.startsWith("feature.") == true && it.id == entity }
    val stat = country?.code?.let { geography?.countries?.get(it) }
    val formatter = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    var writing by remember(activeId) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(activeId) {
        scroll.scrollTo(0)
        if (activeId?.startsWith("feature.") == true || attribute in setOf("population", "area", "density", "neighbors")) loadGeography()
        if (attribute in setOf("location", "identity")) loadMap()
    }
    LaunchedEffect(writing) { if (writing) { delay(2_000); writing = false } }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
         when {
            learned == null || ids.isEmpty() -> Text("Opening the study plan.")
            activeId == null -> {
                Text(if (replay) "Review complete." else "Study saved.", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(returnLabel) }
            }
            else -> {
                val index = ids.indexOf(activeId) + 1
                Text("Fact $index of ${ids.size}", style = MaterialTheme.typography.labelLarge)
                val name = country?.name ?: feature?.name
                val place = country?.let { listOf(it.subregion, it.continent).filter(String::isNotBlank).distinct().joinToString(" · ") }
                    ?: feature?.let { listOfNotNull(it.region, it.continent).distinct().joinToString(" · ") }
                val fact = when (attribute) {
                    "capital" -> country?.let { "Capital: ${it.capital}" }
                    "flag" -> country?.let { "Flag of ${it.name}" }
                    "continent" -> country?.continent?.takeIf(String::isNotBlank)?.let { "Continent: $it" }
                    "subregion" -> country?.subregion?.takeIf(String::isNotBlank)?.let { "Subregion: $it" }
                    "population", "area", "density" -> CountryMeasure.entries.firstOrNull { it.skill == attribute }?.let { topic ->
                        topic.read(stat)?.let { value ->
                            topic.label + ": " + formatter.format(value) + " " + topic.unit + " (" + geography?.year + ")"
                        }
                    }
                    "neighbors" -> stat?.neighbors?.let { codes ->
                        val names = countries.filter { it.code in codes }.map(Country::name)
                        if (names.isEmpty()) "No land neighbors in this dataset." else "Land neighbors: ${names.joinToString()}"
                    }
                    "length" -> feature?.lengthKm?.let { "Reference length: ${formatter.format(it)} km. Rounded 2024 reference figure." }
                    "elevation" -> feature?.elevationM?.let { "Reference elevation: ${formatter.format(it)} m" }
                    "mappedArea" -> feature?.mappedAreaKm2?.let { "Approximate mapped area: ${formatter.format(it)} km²" }
                    "place" -> feature?.region?.let { "Location: $it" }
                    "location", "identity" -> place?.takeIf(String::isNotBlank) ?: feature?.category
                    else -> null
                }
                if (name != null) Text(name, style = MaterialTheme.typography.headlineSmall)
                Text(fact ?: "This fact is not available in the local study view.")
                if (fact != null && CountryMeasure.entries.any { it.skill == attribute }) {
                    Text("World Bank, World Development Indicators", style = MaterialTheme.typography.bodySmall)
                }
                if (attribute == "flag" && country != null) CountryFlag(country.code, Modifier.size(104.dp, 64.dp), fact)
                val geometry = map.geometry
                val needsMap = attribute == "location" || attribute == "identity"
                val hasStudyMap = geometry != null && (country != null || feature?.maps?.isNotEmpty() == true)
                if (needsMap && hasStudyMap) {
                    if (country != null) QuizMap(geometry, setOf("c:${country.continent}"), countries,
                        MapHighlights(selection = country.code), focusCodes = mapFocus,
                        viewport = Modifier.fillMaxWidth().heightIn(max = 200.dp).aspectRatio(1.65f),
                        keepScope = mapFocus.isNotEmpty()) {}
                    else (feature?.fieldSection?.maps?.firstOrNull() ?: feature?.maps?.firstOrNull())?.let {
                        GeographyMap(geometry, countries, it, false, river = feature?.category == "Rivers")
                    }
                } else if (needsMap && map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
                Button(onClick = {
                    if (replay) replayIndex++
                    else {
                        writing = true
                        onStudy(setOf(activeId))
                    }
                }, enabled = !writing && fact != null && (!needsMap || hasStudyMap),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (replay) "Next fact" else if (writing) "Saving study…" else "Mark studied")
                }
            }
        }
    }
}
