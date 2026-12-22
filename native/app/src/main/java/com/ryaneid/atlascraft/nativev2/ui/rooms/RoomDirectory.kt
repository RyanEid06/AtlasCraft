package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.ui.hybridColumnCount
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.CHALLENGE_LEARN
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.CHALLENGE_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.CHALLENGE_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.challengeRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.COUNTRY_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.COUNTRY_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.countryRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MOUNTAIN_LEARN
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MOUNTAIN_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MOUNTAIN_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.mountainRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.FACT_LEARN
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.FACT_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.FACT_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.worldFactRoom

internal data class SubjectDestination(
    val label: String, val learn: String, val practice: String, val setup: String, val room: PracticeRoomSpec,
)

internal val roomDirectory by lazy {
    (listOf(
        SubjectDestination("Countries", "country-study", COUNTRY_PRACTICE, COUNTRY_SETUP, countryRoomSpec),
        SubjectDestination("Mountains", MOUNTAIN_LEARN, MOUNTAIN_PRACTICE, MOUNTAIN_SETUP, mountainRoomSpec),
        SubjectDestination("World facts", FACT_LEARN, FACT_PRACTICE, FACT_SETUP, worldFactRoom),
        SubjectDestination("Challenges", CHALLENGE_LEARN, CHALLENGE_PRACTICE, CHALLENGE_SETUP, challengeRoom),
    ) + deckRooms.map { SubjectDestination(it.label, it.learnRoute, it.practiceRoute, it.setupRoute, it.practice) } +
        catalogRooms.map { SubjectDestination(it.label, it.learnRoute, it.practiceRoute, it.setupRoute, it.practice) })
        .associateBy { it.room.key }
}

private val roomGroups = linkedMapOf(
    "Map skills" to listOf("countries", "flags", "capitals", "world-facts"),
    "Land & water" to listOf("mountains", "rivers", "lakes", "waterfalls", "oceans", "deserts", "volcanoes", "polar"),
    "Places & play" to listOf("wonders", "challenges"),
)

internal val indexedRoomKeys = roomGroups.values.flatten()

@Composable
internal fun RoomDirectory(
    practice: Boolean, open: (String) -> Unit, tool: () -> Unit,
    status: String? = null, resumeRound: (() -> Unit)? = null,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = hybridColumnCount((maxWidth - 32.dp).value, LocalDensity.current.fontScale, 2, 148f)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (status != null) item { Text(status, style = MaterialTheme.typography.bodyMedium) }
            if (resumeRound != null) item { RoomRow("Resume a saved round", resumeRound) }
            if (practice) item("round-tools") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = tool, modifier = Modifier.heightIn(min = 48.dp)) { Text("Round tools") }
                }
            }
            roomGroups.forEach { (group, members) ->
                item(group) {
                    Text(group, Modifier.padding(top = 6.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                members.chunked(columns).forEach { row ->
                    item(row.joinToString("|")) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { key ->
                                val entry = roomDirectory.getValue(key)
                                OutlinedCard(onClick = { open(if (practice) entry.practice else entry.learn) },
                                    modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(entry.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                        Image(painterResource(entry.room.art), null, Modifier.size(32.dp))
                                    }
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            if (!practice) item("utility") {
                Column(Modifier.padding(top = 8.dp)) { RoomRow("Learning paths", tool) }
            }
        }
    }
}
