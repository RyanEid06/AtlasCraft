package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.normalize
import java.text.NumberFormat

@Composable
fun GeographyDirectory(
    content: GeographyContent, retry: () -> Unit, back: () -> Unit,
    initialCategory: String = "", map: MapContent, loadMap: () -> Unit, select: (String) -> Unit,
) {
    var selected by rememberSaveable(initialCategory) { mutableStateOf(initialCategory) }
    var query by rememberSaveable { mutableStateOf("") }
    var opened by remember { mutableStateOf(false) }
    val features = content.data?.features.orEmpty()
    val riverCollection = selected == "Rivers" || selected == "Major rivers with reference lengths"
    val rivers = remember(features, selected, riverCollection) {
        if (!riverCollection) emptyList() else features.filter { it.category == selected || it.collection == selected }
    }
    var riverId by rememberSaveable(selected) { mutableStateOf<String?>(null) }
    val chosenRiver = rivers.firstOrNull { it.id == riverId }
    if (riverCollection) LaunchedEffect(Unit) { loadMap() }
    val categories = remember(features) { features.flatMap { listOfNotNull(it.category, it.collection) }.distinct() }
    val matches = remember(features, selected, query) {
        val term = normalize(query)
        val scoped = if (selected.isEmpty()) features else features.filter { it.category == selected || it.collection == selected }
        if (term.isEmpty()) scoped else {
            val (names, others) = scoped.partition { normalize(it.name).contains(term) }
            names.sortedBy { normalize(it.name) != term } +
                others.filter { normalize(it.region.orEmpty()).contains(term) || normalize(it.collection.orEmpty()).contains(term) }
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = back) { Text("Back to Atlas") }
                Text(if (riverCollection) selected else "Geography", style = MaterialTheme.typography.headlineMedium)
                if (content.data != null) {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                        label = { Text("Search geographic features") }, singleLine = true)
                    OutlinedButton(onClick = { opened = true }) { Text(selected.ifEmpty { "All categories" }) }
                    DropdownMenu(expanded = opened, onDismissRequest = { opened = false }) {
                        (listOf("") + categories).forEach { category ->
                            DropdownMenuItem(text = { Text(category.ifEmpty { "All categories" }) }, onClick = {
                                selected = category
                                opened = false
                            })
                        }
                    }
                    if (riverCollection) {
                        map.geometry?.let { geometry ->
                            key(selected) { RiverAtlasMap(geometry, rivers, riverId) { riverId = it } }
                            Text("Blue lines show generalized river courses. The selected course is thicker. Source: Natural Earth.",
                                style = MaterialTheme.typography.bodySmall)
                            if (rivers.any { it.maps.first().path.isBlank() }) {
                                Text("A dot marks a representative point where a course is unavailable.")
                            }
                        } ?: if (map.failed) {
                            TextButton(onClick = loadMap) { Text("Retry river map") }
                        } else Text("Opening the river map.")
                        chosenRiver?.let { river ->
                            Text(river.name, style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { select(river.id) }) { Text("Open river details") }
                        }
                    }
                    Text(when (matches.size) {
                        0 -> "No matches"
                        1 -> "1 feature"
                        else -> "${matches.size} features"
                    })
                } else if (content.failed) {
                    Text("AtlasCraft couldn’t open the geography catalog.")
                    TextButton(onClick = retry) { Text("Retry") }
                } else Text("Opening geography…")
            }
        }
        items(matches, key = { it.id }) { feature ->
            Card(onClick = { if (riverCollection) riverId = feature.id else select(feature.id) },
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(feature.name, style = MaterialTheme.typography.titleMedium)
                    if (riverCollection && feature.id == riverId) {
                        Text("Selected on map")
                        TextButton(onClick = { select(feature.id) }) { Text("Open details for ${feature.name}") }
                    }
                    Text(listOfNotNull(feature.category, feature.region).joinToString(" · "))
                }
            }
        }
    }
}

@Composable
fun GeographyDetails(
    feature: GeographyFeature?, map: MapContent, countries: List<Country>, loadMap: () -> Unit, back: () -> Unit,
    studied: Boolean, study: () -> Unit, practice: () -> Unit,
) {
    var pacific by rememberSaveable(feature?.id) { mutableStateOf(false) }
    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = back) { Text("Back to Geography") }
        if (feature == null) {
            Text("Opening geographic feature…")
            return@Column
        }
        Text(feature.name, style = MaterialTheme.typography.headlineMedium)
        Text(listOfNotNull(feature.category, feature.region).joinToString(" · "))
        feature.collection?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        feature.fact?.let { Text(it) }
        feature.lengthKm?.let { Text("Reference length ${format.format(it)} km · 2024 World Factbook") }
        feature.elevationM?.let { Text("Elevation ${format.format(it)} m") }
        feature.mappedAreaKm2?.let { Text("Approximate mapped area ${format.format(it)} km²") }
        Text(when {
            feature.category == "Wonders" && feature.collection?.startsWith("Seven Wonders of the Ancient") == true -> "Source · National Geographic"
            feature.category == "Wonders" -> "Source · New7Wonders Foundation"
            feature.category == "Volcanoes" -> "Source · Smithsonian Global Volcanism Program"
            feature.category == "Waterfalls" -> when (feature.id) {
                "waterfall-niagara" -> "Source · Canadian Geographical Names Database"
                "waterfall-yosemite" -> "Source · U.S. Geological Survey"
                else -> "Source · UNESCO World Heritage Centre"
            }
            feature.collection != null -> "Sources · UIAA and 8000ers.com"
            else -> "Map source · Natural Earth"
        })
        TextButton(onClick = study, enabled = !studied) { Text(if (studied) "Studied" else "Mark studied") }
        TextButton(onClick = practice) { Text("Practice this item") }
        FilterChip(selected = pacific, onClick = { pacific = !pacific }, label = { Text("Pacific projection") })
        val geometry = map.geometry
        if (geometry != null) GeographyMap(geometry, countries, feature.maps[if (pacific) 1 else 0], pacific, river = feature.category == "Rivers")
        else if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
        else Text("Opening the map…")
    }
}
