package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.normalize

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AtlasDirectory(
    catalog: CatalogState,
    studiedCountries: Set<String>,
    retry: () -> Unit,
    select: (Country) -> Unit,
    features: List<GeographyFeature>,
    geometry: com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry?,
    layer: String?,
    chooseLayer: (String?) -> Unit,
    openFeature: (String) -> Unit,
    query: String,
    updateQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
    scope: String = "",
    onFlashcards: () -> Unit,
    onGeography: (String) -> Unit,
    onCompare: () -> Unit,
    map: (@Composable () -> Unit)? = null,
) {
    val mapFirst = LocalDensity.current.fontScale >= 1.5f
    var hideNames by rememberSaveable { mutableStateOf(false) }
    var hideFlags by rememberSaveable { mutableStateOf(false) }
    var layerPicker by rememberSaveable { mutableStateOf(false) }
    var layerQuery by rememberSaveable { mutableStateOf("") }
    val layers = remember(features) {
        listOf("Countries") + features.flatMap { listOfNotNull(it.category, it.collection) }
            .distinct().sorted()
    }
    val results = remember(catalog.countries, query, scope, layer) {
        if (layer == null || layer == "Countries") catalog.countries.filter { it.inScope(scope) && it.matches(query) }
        else emptyList()
    }
    val featureResults = remember(features, query, layer, scope, geometry) {
        val term = normalize(query)
        if (layer == "Countries" || (layer == null && term.isEmpty())) emptyList()
        else features.filter { feature ->
            atlasLayerMatches(feature, layer) && atlasFeatureInScope(feature, geometry, scope) &&
                (term.isEmpty() || normalize(feature.name).contains(term))
        }.let { if (term.isEmpty()) it else it.sortedBy { feature -> normalize(feature.name) != term } }
    }
    LazyColumn(
        modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(query, updateQuery, Modifier.fillMaxWidth(),
                    label = { Text("Search countries, capitals or regions") },
                    placeholder = { Text("Search the Atlas, including features") }, singleLine = true,
                    trailingIcon = if (query.isNotEmpty()) {
                        { TextButton(onClick = { updateQuery("") }) { Text("Clear") } }
                    } else null,
                )
                if (query.isBlank()) {
                    if (mapFirst) map?.invoke()
                    OutlinedButton(onClick = { layerQuery = ""; layerPicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (layer == null) "Map layers · All features" else "Map layers · $layer")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (layer == null || layer == "Rivers") TextButton(onClick = { onGeography("Rivers") }) { Text("Rivers") }
                        if (layer == null || layer == "Mountain ranges") TextButton(onClick = { onGeography("Mountain ranges") }) { Text("Mountain ranges") }
                        TextButton(onClick = { onGeography(layer?.takeUnless { it == "Countries" }.orEmpty()) }) {
                            Text("Geography directory")
                        }
                    }
                    if (!mapFirst) map?.invoke()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (layer == null || layer == "Countries") OutlinedButton(onClick = onFlashcards) { Text("Flashcards") }
                        if (layer == null || layer == "Countries") OutlinedButton(onClick = onCompare) { Text("Compare countries") }
                    }
                    if (layer == null) TextButton(onClick = { onGeography("3D expeditions") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("3D expeditions") }
                }
                Text(when {
                    query.isNotBlank() -> "Search results"
                    layer == null || layer == "Countries" -> "Browse countries"
                    else -> "Browse $layer"
                },
                    style = MaterialTheme.typography.titleLarge)
                if (layer == null || layer == "Countries") {
                    if (query.isBlank()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = hideNames, onClick = { hideNames = !hideNames }, label = { Text("Hide names") })
                            FilterChip(selected = hideFlags, onClick = { hideFlags = !hideFlags }, label = { Text("Hide flags") })
                        }
                    }
                    if (catalog.countries.isEmpty()) CatalogStatus(catalog, retry)
                    else if (results.isNotEmpty()) Text(when (results.size) {
                        1 -> "1 country"
                        else -> "${results.size} countries"
                    }, style = MaterialTheme.typography.bodySmall)
                }
                if (featureResults.isNotEmpty()) Text(
                    if (featureResults.size == 1) "1 geographic feature" else "${featureResults.size} geographic features",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (results.isEmpty() && featureResults.isEmpty() && catalog.countries.isNotEmpty()) {
                    Text("Try a different search, region, or map layer.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(results, key = { "country-${it.code}" }) { country ->
            Card(onClick = { select(country) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!hideFlags || query.isNotBlank()) CountryFlag(country.code, Modifier.size(36.dp, 26.dp),
                        if (hideNames && query.isBlank()) null else "Flag of ${country.name}")
                    Column(Modifier.weight(1f)) {
                        val revealName = !hideNames || query.isNotBlank()
                        Text(if (revealName) country.name else "Reveal country", style = MaterialTheme.typography.titleMedium)
                        if (revealName) Text(country.capital, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (country.code in studiedCountries && revealName) Text("Studied",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("›", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        items(featureResults, key = { "feature-${it.id}" }) { feature ->
            Card(onClick = { openFeature(feature.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(34.dp).clip(MaterialTheme.shapes.small).background(subjectSurface(feature.category)),
                        contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_nav_atlas), null,
                            Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) }
                    Column(Modifier.weight(1f)) {
                        Text(feature.name, style = MaterialTheme.typography.titleMedium)
                        val region = feature.region?.takeUnless { it.isBlank() || it.equals(feature.category, ignoreCase = true) }
                        val subtitle = if (region == null) feature.category else "${feature.category} · $region"
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
    if (layerPicker) ModalBottomSheet(onDismissRequest = { layerPicker = false }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.78f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Map layers", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(layerQuery, { layerQuery = it }, Modifier.fillMaxWidth(),
                label = { Text("Find a layer") }, singleLine = true)
            val options = listOf("All features") + layers
            val filtered = options.filter { normalize(it).contains(normalize(layerQuery)) }
            if (filtered.isEmpty()) Text("No layers match. Try a shorter search.")
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(filtered) { name ->
                    val choice = name.takeUnless { it == "All features" }
                    FilterChip(selected = layer == choice,
                        label = { Text(name, Modifier.padding(vertical = 8.dp)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        onClick = { chooseLayer(choice); layerPicker = false })
                }
            }
        }
    }
}
