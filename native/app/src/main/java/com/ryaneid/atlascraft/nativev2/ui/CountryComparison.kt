package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.domain.Country
import java.text.NumberFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CountryComparison(
    countries: List<Country>, data: GeographyData?, map: MapContent, audio: Boolean, canPractice: Boolean,
    back: () -> Unit, open: (String) -> Unit, practice: (Set<String>) -> Unit,
) {
    var one by rememberSaveable { mutableStateOf<String?>(null) }
    var two by rememberSaveable { mutableStateOf<String?>(null) }
    var slot by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val lookup = remember(countries) { countries.associateBy { it.code } }
    val left = lookup[one]
    val right = lookup[two]
    val pair = remember(one, two) { setOfNotNull(one, two) }
    val filtered = remember(countries, query, one, two, slot) {
        countries.filter { it.code != (if (slot == 1) two else one) && it.matches(query) }
    }
    val nf = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            TextButton(onClick = back) { Text("Back to Atlas") }
            Text("Compare countries", style = MaterialTheme.typography.headlineMedium)
            Text("Read the differences, then test what you remember.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { slot = 1; query = "" }) { Text(left?.let { "Replace ${it.name}" } ?: "Choose first country") }
                TextButton(onClick = { slot = 2; query = "" }) { Text(right?.let { "Replace ${it.name}" } ?: "Choose second country") }
                if (pair.size == 2) TextButton(onClick = { val prev = one; one = two; two = prev; slot = 0 }) { Text("Swap countries") }
            }
        }
        if (slot != 0) {
            item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text(if (slot == 1) "Search first country" else "Search second country") }, singleLine = true)
            }
            if (filtered.isEmpty()) item { Text("No matching countries.") }
            items(filtered, key = { it.code }) { country ->
                TextButton(modifier = Modifier.fillMaxWidth(), onClick = { if (slot == 1) one = country.code else two = country.code; slot = 0 }) {
                    CountryFlag(country.code, Modifier.size(35.dp, 24.dp), null)
                    Text(country.name, Modifier.padding(start = 8.dp))
                }
            }
        } else {
            items(listOfNotNull(left, right), key = { it.code }) { country ->
                val stat = data?.countries?.get(country.code)
                val people = stat?.population
                val land = stat?.landKm2?.takeIf { it > 0 }
                Card(Modifier.fillMaxWidth(),
                    colors = if (country.code == one) CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) else CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        CountryFlag(country.code, Modifier.size(64.dp, 42.dp), "Flag of ${country.name}")
                        Text(country.name, style = MaterialTheme.typography.titleLarge)
                        Text("${country.continent} • ${country.subregion}")
                        Text("Capital: ${country.capital}")
                        country.capitalRoles.forEach { (city, role) -> Text("$city • $role") }
                        Text(if (people == null) "Population: not available" else "Population (${data?.year}): ${nf.format(people)}")
                        Text(if (land == null) "Land area: not available" else "Land area (${data?.year}): ${nf.format(land)} km²")
                        Text(if (people != null && land != null) "Density: ${nf.format(people / land)} people per km² of land"
                            else "Density: not available")
                        Text(when {
                            stat == null -> "Land-border data: not available"
                            stat.neighbors.isEmpty() -> "No land neighbors in the bundled roster"
                            else -> "Mapped land neighbors: ${stat.neighbors.joinToString { lookup[it]?.name ?: it }}"
                        })
                        if (people != null || land != null) Text("Source: World Bank. Land area excludes inland water.",
                            style = MaterialTheme.typography.bodySmall)
                        PronunciationActions(country, audio)
                        TextButton(onClick = { open(country.code) }) { Text("Open ${country.name} in Atlas") }
                    }
                }
            }
            if (pair.size == 2) item {
                val a = data?.countries?.get(one)
                val b = data?.countries?.get(two)
                if (a != null && b != null) {
                    val border = two in a.neighbors || one in b.neighbors
                    Text(if (border) "These countries share a mapped land border." else "No shared land border in the bundled reference.")
                }
                map.geometry?.let { geometry ->
                    QuizMap(geometry, emptySet(), countries, MapHighlights(found = pair), focusCodes = pair) {}
                }
                TextButton(enabled = canPractice, onClick = { practice(pair) }) { Text("Practice these two countries") }
            }
        }
    }
}
