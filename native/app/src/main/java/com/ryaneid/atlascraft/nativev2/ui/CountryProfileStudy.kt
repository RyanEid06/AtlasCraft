package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.studySubregion
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun CountryProfileStudy(
    country: Country, countries: List<Country>, map: MapContent, data: GeographyData?,
    visit: GeographyVisit, studied: List<String>?, progress: Map<String, RecallState>, exposed: Set<String>,
    reviewDay: Long, sound: Boolean, retryMap: () -> Unit,
    study: (Set<String>) -> Unit, openCountry: (String) -> Unit, explorePlaces: () -> Unit,
    compare: () -> Unit, practice: () -> Unit,
) {
    var factsOpen by rememberSaveable(country.code) { mutableStateOf(false) }
    var expanded by rememberSaveable(country.code) { mutableStateOf(false) }
    var mapVisible by remember(country.code, factsOpen) { mutableStateOf(false) }
    var headerVisible by remember(country.code) { mutableStateOf(false) }
    var visibleFacts by remember(country.code, factsOpen) { mutableStateOf(emptySet<String>()) }
    val known = remember(studied) { studied?.let(::StudiedFacts) }
    val prefix = "country." + country.code + "."
    val stats = data?.countries?.get(country.code)
    val hasWorldBankFacts = stats?.population != null || stats?.landKm2 != null
    val region = listOf(country.studySubregion(), country.continent).filter(String::isNotBlank).distinct()
    val mapSkills = buildSet {
        if (headerVisible) {
            add(prefix + "name")
            add(prefix + "flag")
            if (country.capital.isNotBlank()) add(prefix + "capital")
            if (country.continent.isNotBlank()) add(prefix + "continent")
            if (country.studySubregion().isNotBlank()) add(prefix + "subregion")
        }
        if (mapVisible && map.geometry != null) add(prefix + "location")
    }
    val pending = (if (factsOpen) visibleFacts else mapSkills).filterTo(mutableSetOf()) { known != null && it !in known }
    ForegroundStudyCredit(country.code to pending, visit == GeographyVisit.STUDY && pending.isNotEmpty()) {
        study(pending)
    }

    val factsScroll = rememberScrollState()
    val mapScroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 360.dp || maxHeight < 430.dp || LocalDensity.current.fontScale > 1.3f
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val body = Modifier.fillMaxWidth().then(if (factsOpen || !compact) Modifier.weight(1f) else Modifier)
                .then(if (factsOpen || compact) Modifier.verticalScroll(if (factsOpen) factsScroll else mapScroll) else Modifier)
            Column(body, verticalArrangement = Arrangement.spacedBy(8.dp)) {

                StudyIdentityHeader(
                    title = country.name,
                    modifier = Modifier.studyViewport(0.65f) { headerVisible = it },
                    subtitle = country.capital.takeUnless { factsOpen },
                    footer = region.joinToString(" / ").takeIf { !factsOpen && it.isNotBlank() },
                    leading = {
                        CountryFlag(country.code, Modifier.size(44.dp, 31.dp), description = "Flag of " + country.name)
                    },
                    trailing = {
                        if (visit == GeographyVisit.LOOKUP && pending.isNotEmpty()) {
                            OutlinedButton(onClick = { study(pending) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Mark studied")
                            }
                        }
                    },
                )
                if (!factsOpen) {
                    StudyPreviewDivider()
                    val geometry = map.geometry
                    if (geometry != null) {
                        QuizMap(geometry, setOf("c:" + country.continent), countries, MapHighlights(selection = country.code),
                            focusCodes = setOf(country.code), keepScope = true, showZoomControls = false,
                            viewport = Modifier.fillMaxWidth().then(if (compact) Modifier.height(230.dp) else Modifier.weight(1f))
                                .studyViewport(0.5f) { mapVisible = it },
                            onSelect = { code -> if (code != country.code) openCountry(code) })
                    } else if (map.failed) TextButton(onClick = retryMap) { Text("Retry map") }
                    else Text("Opening the country map.")
                    StudyMapActions(explorePlaces, "Explore places") { factsOpen = true }
                } else {
                    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
                    val population = stats?.population
                    val area = stats?.landKm2
                    val names = stats?.neighbors.orEmpty().mapNotNull { code -> countries.firstOrNull { it.code == code }?.name }
                    fun observeFact(id: String): Modifier = Modifier.studyViewport(0.8f) { visible ->
                        val key = prefix + id
                        if ((key in visibleFacts) != visible) visibleFacts = if (visible) visibleFacts + key else visibleFacts - key
                    }
                    StudyCard {
                        Text("Key facts", style = MaterialTheme.typography.titleLarge)
                        if (country.capital.isNotBlank()) StudyFactBullet("Capital: " + country.capital, observeFact("capital"))
                        country.capitalRoles.forEach { (city, role) -> StudyFactBullet(city + ": " + role) }
                        if (region.isNotEmpty()) StudyFactBullet("Region: " + region.joinToString(" / "))
                        if (country.fact.isNotBlank()) StudyFactBullet(country.fact)
                        population?.let { StudyFactBullet("Population (" + data?.year + "): " + format.format(it), observeFact("population")) }
                        area?.let { StudyFactBullet("Land area (" + data?.year + "): " + format.format(it) + " km²", observeFact("area")) }
                        if (population != null && area != null && area > 0) {
                            StudyFactBullet("Density: " + format.format(population / area) + " people per km² of land", observeFact("density"))
                        }
                        if (names.isNotEmpty()) StudyFactBullet("Mapped land neighbors: " + names.joinToString(), observeFact("neighbors"))
                    }
                    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (expanded) "Hide country details" else "More country details")
                    }
                    if (expanded) {
                        StudyCard {
                            country.capitalSource?.let { Text("Capital reference: " + it, style = MaterialTheme.typography.bodySmall) }
                            PronunciationActions(country, sound)
                            OutlinedButton(onClick = compare, modifier = Modifier.heightIn(min = 48.dp)) { Text("Compare countries") }
                            data?.territories?.get(country.code)?.let { details ->
                                Text("Languages and time zones", style = MaterialTheme.typography.titleMedium)
                                val label: (String) -> String = { tag ->
                                    Locale.forLanguageTag(tag.replace('_', '-')).displayName.ifBlank { tag }
                                }
                                if (details.officialLanguages.isNotEmpty()) Text("Official languages: " +
                                    details.officialLanguages.joinToString(", ", transform = label))
                                if (details.regionalOrDeFactoLanguages.isNotEmpty()) Text("Regional or de facto: " +
                                    details.regionalOrDeFactoLanguages.joinToString(", ", transform = label))
                                if (details.currencies.isNotEmpty()) Text("Currencies (" + data.currencyDate + "): " + details.currencies.joinToString(", "))
                                if (details.zones.isNotEmpty()) Text("IANA time zones: " + details.zones.joinToString(", "))
                            }
                        }
                        StudyCard {
                            Text("Learning progress", style = MaterialTheme.typography.titleMedium)
                            for (topic in listOf("location", "flag", "capital", "continent", "subregion", "population", "area", "neighbors")) {
                                val id = prefix + topic
                                val recall = progress[id] ?: RecallState()
                                Text(topic.replaceFirstChar { it.titlecase() } + ": " + recall.status(reviewDay, id in exposed).label)
                            }
                            if (known?.let { prefix + "location" in it } == true) {
                                OutlinedButton(onClick = practice, modifier = Modifier.heightIn(min = 48.dp)) { Text("Practice this country") }
                            }
                        }
                    }
                }
            }
            if (factsOpen) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically) {
                if (hasWorldBankFacts) {
                    Column(Modifier.weight(1f)) {
                        StudySourceLink("World Bank \u2197", "https://databank.worldbank.org/source/world-development-indicators")
                    }
                }
                OutlinedButton(onClick = { factsOpen = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Map") }
            }
        }
    }
}
