package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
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
    val rangeCollection = selected == "Mountain ranges"
    val mappedCollection = riverCollection || rangeCollection
    val mapFeatures = remember(features, selected, mappedCollection) {
        if (!mappedCollection) emptyList() else features.filter { it.category == selected || it.collection == selected }
    }
    var selectedId by rememberSaveable(selected) { mutableStateOf<String?>(null) }
    val chosenFeature = mapFeatures.firstOrNull { it.id == selectedId }
    if (mappedCollection) LaunchedEffect(Unit) { loadMap() }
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
                Text(selected.ifEmpty { "Geography" }, style = MaterialTheme.typography.headlineMedium)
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
                    if (mappedCollection && query.isBlank()) {
                        map.geometry?.let { geometry ->
                            key(selected) { RiverAtlasMap(geometry, mapFeatures, selectedId, terrain = rangeCollection) { selectedId = it } }
                            Text(if (rangeCollection) "Warm outlines show generalized mountain ranges. Select one to focus the map."
                                else "Blue lines show generalized river courses. The selected course is thicker. Source: Natural Earth.",
                                style = MaterialTheme.typography.bodySmall)
                            if (mapFeatures.any { it.maps.first().path.isBlank() }) {
                                Text("A dot marks a representative point where a full outline is unavailable.")
                            }
                        } ?: if (map.failed) {
                            TextButton(onClick = loadMap) { Text("Retry collection map") }
                        } else Text("Opening the collection map.")
                        chosenFeature?.let { feature ->
                            Text(feature.name, style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { select(feature.id) }) {
                                Text(if (rangeCollection) "Explore this range" else "Open river details")
                            }
                        }
                    }
                    if (selected == "Volcanoes" || selected == "Holocene volcano reference") {
                        Text("Featured volcanoes and geological reference points. Not live eruption status.",
                            style = MaterialTheme.typography.bodySmall)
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
            Card(onClick = { if (riverCollection && query.isBlank()) selectedId = feature.id else select(feature.id) },
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(feature.name, style = MaterialTheme.typography.titleMedium)
                    if (mappedCollection && feature.id == selectedId) {
                        Text("Selected on map")
                        TextButton(onClick = { select(feature.id) }) { Text("Open details for ${feature.name}") }
                    }
                    Text(listOfNotNull(feature.category, feature.region).joinToString(" · "))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeographyDetails(
    feature: GeographyFeature?, map: MapContent, countries: List<Country>, loadMap: () -> Unit, back: () -> Unit,
    studied: Boolean, study: () -> Unit, practice: () -> Unit, explore: (() -> Unit)? = null,
    exploreLabel: String = "Explore in 3D",
    catalogueLoaded: Boolean = false, catalogueFailed: Boolean = false, retryCatalogue: () -> Unit = {},
) {
    var pacific by rememberSaveable(feature?.id) { mutableStateOf(false) }
    var showFacts by rememberSaveable(feature?.id) { mutableStateOf(false) }
    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    if (feature == null) {
        Column(Modifier.padding(16.dp)) {
            TextButton(onClick = back) { Text("Back to Geography") }
            when {
                catalogueFailed -> {
                    Text("The geography catalog couldn’t open.")
                    OutlinedButton(onClick = retryCatalogue) { Text("Retry geography catalog") }
                }
                catalogueLoaded -> Text("This place wasn’t found in the bundled atlas.")
                else -> Text("Opening geographic feature.")
            }
        }
        return
    }
    val window = LocalConfiguration.current
    val compactMap = window.screenWidthDp < 360 || window.screenHeightDp < 480 ||
        (window.screenWidthDp < 440 && LocalDensity.current.fontScale > 1.25f)
    val terrain = feature.category in setOf("Mountain ranges", "Mountain peaks", "Volcanoes", "Deserts")
    val water = feature.category in setOf("Rivers", "Lakes and reservoirs", "Oceans", "Seas", "Waterfalls")
    val referenceVisit = feature.catalogOnly || feature.category in setOf("World Heritage", "Landmarks", "Polar regions")
    val uriHandler = LocalUriHandler.current
    var failedSource by remember(feature.id) { mutableStateOf(false) }
    val source = when {
        feature.category == "Wonders" && feature.collection?.startsWith("Seven Wonders of the Ancient") == true -> "National Geographic"
        feature.category == "Wonders" -> "New7Wonders Foundation"
        feature.category == "Volcanoes" -> if (feature.source?.contains("usgs.gov") == true)
            "U.S. Geological Survey" else "Smithsonian Global Volcanism Program"
        feature.category == "Landmarks" -> "Official landmark sources"
        feature.category == "World Heritage" -> "UNESCO DataHub • World Heritage List • CC BY-SA 4.0"
        feature.category == "Polar regions" -> "NOAA ETOPO 2022"
        feature.category == "Waterfalls" -> when (feature.id) {
            "waterfall-niagara" -> "Canadian Geographical Names Database"
            "waterfall-yosemite" -> "U.S. Geological Survey"
            else -> "UNESCO World Heritage Centre"
        }
        feature.collection == "The 14 eight-thousanders" -> "UIAA and 8000ers.com"
        else -> "Natural Earth"
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = back) { Text(if (compactMap) "Back" else "Back to Geography") }
            TextButton(onClick = { showFacts = !showFacts }) {
                Text(if (showFacts) "Focused map" else if (referenceVisit) "Site details" else "Facts & practice")
            }
        }
        Text(feature.name, style = MaterialTheme.typography.titleLarge)
        Text(listOfNotNull(feature.category, feature.region).joinToString(" • "), style = MaterialTheme.typography.bodySmall)
        if (!showFacts) {
            val geometry = map.geometry
            if (geometry != null) GeographyMap(geometry, countries, feature.maps[if (pacific) 1 else 0], pacific,
                river = water, terrain = terrain, modifier = Modifier.weight(1f).fillMaxWidth(),
                showOverviewControl = true, animateFocus = true)
            else if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
            else Text("Opening the focused map.")
            if (explore != null) TextButton(onClick = explore) { Text(exploreLabel) }
            if (!compactMap) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = pacific, onClick = { pacific = !pacific }, label = { Text("Pacific projection") })
                    if (!referenceVisit) TextButton(onClick = practice) { Text("Practice this item") }
                }
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val tint = if (terrain) Color(0xFFF7EDE0) else if (water) Color(0xFFE5F5F4) else Color(0xFFEAF3EA)
                Card(colors = CardDefaults.cardColors(containerColor = tint)) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        feature.collection?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                        feature.fact?.let { Text(it) }
                        feature.lengthKm?.let { Text("Reference length ${format.format(it)} km • 2024 World Factbook") }
                        feature.elevationM?.let { Text("Elevation ${format.format(it)} m") }
                        feature.mappedAreaKm2?.let { Text("Approximate mapped area ${format.format(it)} km²") }
                        Text(if (feature.maps.first().path.isNotBlank()) "Map: generalized outline for study, not an exact boundary."
                            else "Map: representative point, not a full outline.")
                        Text("Source: $source", style = MaterialTheme.typography.bodySmall)
                        feature.source?.takeIf { it.startsWith("https://") }?.let { url ->
                            TextButton(onClick = { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }) {
                                Text("Open source (internet)")
                            }
                        }
                        feature.coordinateSource?.takeIf { it.startsWith("https://") && it != feature.source }?.let { url ->
                            TextButton(onClick = { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }) {
                                Text("Open map reference (internet)")
                            }
                        }
                        if (failedSource) Text("No app could open this source.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (explore != null) TextButton(onClick = explore) { Text(exploreLabel) }
                if (compactMap) {
                    FilterChip(selected = pacific, onClick = { pacific = !pacific },
                        label = { Text("Pacific projection") })
                }
                if (!referenceVisit) {
                    TextButton(onClick = study, enabled = !studied) { Text(if (studied) "Studied" else "Mark studied") }
                    TextButton(onClick = practice) { Text("Practice this item") }
                }
            }
        }
    }
}
