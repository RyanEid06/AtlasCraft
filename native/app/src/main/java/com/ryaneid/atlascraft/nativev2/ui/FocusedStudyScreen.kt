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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.CountryMeasure
import java.text.NumberFormat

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
    var replayIndex by rememberSaveable(ids) { mutableStateOf(0) }
    var pinnedId by rememberSaveable(ids) { mutableStateOf<String?>(null) }
    val remaining = learned?.let { facts -> ids.firstOrNull { it !in facts } }
    val activeId = if (replay) ids.getOrNull(replayIndex) else pinnedId ?: remaining
    val attribute = activeId?.substringAfterLast('.')
    val entity = activeId?.substringAfter('.')?.substringBeforeLast('.')
    val country = countries.firstOrNull { activeId?.startsWith("country.") == true && it.code == entity }
    val feature = geography?.features?.firstOrNull { activeId?.startsWith("feature.") == true && it.id == entity }
    val stat = country?.code?.let { geography?.countries?.get(it) }
    val formatter = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    var answerVisible by remember(activeId) { mutableStateOf(false) }
    var mapVisible by remember(activeId) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(activeId) {
        if (!replay && pinnedId == null) pinnedId = activeId
        scroll.scrollTo(0)
        if (activeId?.startsWith("feature.") == true || attribute in setOf("population", "area", "density", "neighbors")) loadGeography()
        if (attribute in setOf("location", "identity")) loadMap()
    }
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
                val needsMap = attribute == "location" || attribute == "identity"
                val needsFlag = attribute == "flag"
                val answerBounds = Modifier.onGloballyPositioned { coordinates ->
                    answerVisible = coordinates.size.height > 0 &&
                        coordinates.boundsInWindow().height >= coordinates.size.height * 0.75f
                }
                Text(fact ?: "This fact is not available in the local study view.",
                    modifier = if (needsFlag) Modifier else answerBounds)
                if (fact != null && CountryMeasure.entries.any { it.skill == attribute }) {
                    Text("World Bank, World Development Indicators", style = MaterialTheme.typography.bodySmall)
                }
                if (needsFlag && country != null) {
                    CountryFlag(country.code, Modifier.size(104.dp, 64.dp).then(answerBounds), fact)
                }
                val geometry = map.geometry
                if (needsMap && geometry != null) {
                    val mapViewport = Modifier.fillMaxWidth().heightIn(max = 200.dp).aspectRatio(1.65f)
                        .onGloballyPositioned { coordinates ->
                            mapVisible = coordinates.size.height > 0 &&
                                coordinates.boundsInWindow().height >= coordinates.size.height * 0.5f
                        }
                    if (country != null) QuizMap(geometry, setOf("c:${country.continent}"), countries,
                        MapHighlights(selection = country.code), focusCodes = mapFocus,
                        viewport = mapViewport, keepScope = true, showZoomControls = false) {}
                    else (feature?.fieldSection?.maps?.firstOrNull() ?: feature?.maps?.firstOrNull())?.let {
                        GeographyMap(geometry, countries, it, false, river = feature?.category == "Rivers",
                            modifier = mapViewport, boundedRegion = true, showZoomControls = false)
                    }
                } else if (needsMap && map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
                val recorded = activeId in learned
                val eligible = fact != null && answerVisible && (!needsMap || (geometry != null && mapVisible))
                ForegroundStudyCredit(activeId, !replay && !recorded && eligible) { onStudy(setOf(activeId)) }
                if (replay || recorded) {
                    if (!replay) Text("Study saved.", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    Button(onClick = {
                        if (replay) replayIndex++
                        else if (remaining != null) pinnedId = remaining
                        else onBack()
                    }, enabled = recorded || eligible, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (!replay && remaining == null) returnLabel else "Next fact")
                    }
                }
            }
        }
    }
}
