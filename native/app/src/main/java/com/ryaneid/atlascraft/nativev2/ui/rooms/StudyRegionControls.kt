package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.studySubregion
import com.ryaneid.atlascraft.nativev2.domain.StudyRegion

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudyRegionControls(
    countries: List<Country>, scope: String, choose: (String) -> Unit, includeAntarctica: Boolean = false,
    reportChooserVisible: ((Boolean) -> Unit)? = null,
) {
    val selected = StudyRegion.fromKey(scope) ?: StudyRegion.World
    val continents = remember(countries, includeAntarctica) {
        (countries.map(Country::continent).filter(String::isNotBlank) +
            if (includeAntarctica) listOf("Antarctica") else emptyList()).distinct().sorted()
    }
    val subregions = remember(countries, selected.continent) {
        countries.filter { it.continent == selected.continent }.map(Country::studySubregion)
            .filter(String::isNotBlank).distinct().sorted()
    }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    if (reportChooserVisible != null) LaunchedEffect(dialog) { reportChooserVisible(dialog != null) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { dialog = "continent" }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Region: " + selected.continent.ifEmpty { "World" })
        }
        if (subregions.isNotEmpty()) {
            OutlinedButton(onClick = { dialog = "subregion" }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(selected.subregion.ifEmpty { "Choose subregion" })
            }
        }
    }
    dialog?.let { level ->
        val options = if (level == "continent") {
            listOf(StudyRegion.World) + continents.map(StudyRegion::continent)
        } else listOf(StudyRegion.continent(selected.continent)) +
            subregions.map { StudyRegion.subregion(selected.continent, it) }
        AlertDialog(onDismissRequest = { dialog = null }, title = {
            Text(if (level == "continent") "Choose continent" else "Choose subregion")
        }, text = {
            LazyColumn(Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(options, key = StudyRegion::key) { region ->
                    RoomRow(if (level == "subregion" && region.subregion.isEmpty()) "All " + region.continent else region.name) {
                        choose(region.key)
                        dialog = null
                    }
                }
            }
        }, confirmButton = {
            OutlinedButton(onClick = { dialog = null }) { Text("Close") }
        })
    }
}
