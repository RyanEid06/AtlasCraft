package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ryaneid.atlascraft.nativev2.domain.Country
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.ui.rooms.lakes.lakeRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.waterfalls.waterfallRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.oceans.oceanRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.deserts.desertRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.volcanoes.volcanoRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.polar.polarRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.wonders.wonderRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.rivers.riverRoom

/** A subject owns its presentation and syllabus; the Atlas owns the underlying places. */
internal data class CatalogRoomSpec(
    val practice: PracticeRoomSpec,
    val label: String,
    val learnTitle: String,
    val learnDescription: String,
    val categories: Map<String, String>,
    val featured: Pair<String, String>? = null,
    val related: List<Pair<String, String>> = emptyList(),
    val subcollections: Set<String> = emptySet(),
) {
    val allCategories = categories.keys + subcollections
    val learnRoute = "learn/${practice.key}"
    val practiceRoute = "practice/${practice.key}"
    val setupRoute = "${practiceRoute}/setup"
}

internal val catalogRooms by lazy { listOf(riverRoom, wonderRoom, polarRoom, volcanoRoom, desertRoom, oceanRoom, waterfallRoom, lakeRoom) }
internal fun catalogRoomFor(category: String?) = catalogRooms.firstOrNull { category in it.allCategories }

@Composable
internal fun CatalogRoomMenu(
    room: CatalogRoomSpec, countries: List<Country>,
    availableInRegion: (String, String) -> Boolean,
    category: (String, String) -> Unit, feature: (String, String) -> Unit, practice: (String) -> Unit,
) {
    var scope by rememberSaveable(room.practice.key) { mutableStateOf("") }
    room.practice.surface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RoomBanner(room.practice.art, room.learnTitle, room.learnDescription)
            StudyRegionControls(countries, scope, choose = { scope = it }, includeAntarctica = true)
            (listOfNotNull(room.featured) + room.related)
                .filter { (id) -> scope.isBlank() || availableInRegion(id, scope) }
                .forEach { (id, label) -> RoomRow(label) { feature(id, scope) } }
            room.categories.forEach { (key, label) -> RoomRow(label) { category(key, scope) } }
            OutlinedButton(onClick = { practice(scope) }, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                Text(room.practice.title)
            }
        }
    }
}
