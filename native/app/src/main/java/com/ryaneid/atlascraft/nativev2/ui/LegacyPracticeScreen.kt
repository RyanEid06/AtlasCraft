package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.specialChallengeModes
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.mountainPracticeModes
import kotlinx.coroutines.launch

@Composable
internal fun LegacyPracticeScreen(
    countries: List<Country>,
    geography: MapContent,
    loadMap: () -> Unit,
    model: PracticeViewModel,
    profile: ProfilePreferences,
    studied: List<String>?,
    nextAction: String,
    onNext: () -> Unit,
    openStudy: (List<String>) -> Unit,
    openResumeStudy: (String, List<String>) -> Unit,
    room: PracticeRoomSpec? = null,
    roomForMode: (PracticeMode) -> PracticeRoomSpec?,
    openSubject: (HybridPracticeSubject) -> Boolean,
    openNotebook: () -> Unit,
    returnToRoadmap: (() -> Unit)? = null,
) {
    val run by model.run.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val pendingSetup by model.preset.collectAsStateWithLifecycle()
    val blockedRound by model.blockedRound.collectAsStateWithLifecycle()
    val current = run
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val setupState = rememberSaveableStateHolder()
    LaunchedEffect(current?.row?.id, current?.done, current?.takeUnless { it.typeAll }?.row?.position) {
        scroll.scrollTo(0)
    }
    val replacingRound = room != null && current?.done == false && pendingSetup != null
    val activityRoom = room ?: current?.let { round ->
        val outerMode = PracticeMode.valueOf(round.row.mode)
        if (outerMode in specialChallengeModes) roomForMode(outerMode)
        else round.questions.getOrNull(round.row.position)?.mode?.let(roomForMode) ?: roomForMode(outerMode)
    }
    val body: @Composable () -> Unit = {
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val recovery = blockedRound.takeIf { current == null }
        if (recovery != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved round: ${recovery.title}", style = MaterialTheme.typography.titleMedium)
                    Text("Study the missing facts to return to this round. Your answers so far are saved.")
                    Button(enabled = !busy, onClick = { openResumeStudy(recovery.id, recovery.facts) },
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Study to resume") }
                }
            }
        } else {
            message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        when {
            replacingRound -> {
                RoomBanner(room.art, room.title, "Start a new round")
                Text("Your other round is still saved. Move it to Paused rounds to start here.")
                Button(enabled = !busy, onClick = model::shelve,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Save other round and continue")
                }
            }
            countries.isEmpty() -> Text("Opening the country catalog.")
            current == null -> setupState.SaveableStateProvider("round-setup") {
                PracticeSetup(countries, geography, loadMap, model, busy, studied, openNotebook, openStudy,
                    onSetupOpened = { scope.launch { scroll.scrollTo(0) } }, room = room, openSubject = openSubject)
            }
            current.done -> PracticeResult(current, countries, geography, loadMap, model, busy,
                nextAction, onNext, openNotebook, scopedRoom = room != null, returnToRoadmap = returnToRoadmap)
            else -> LivePractice(current, countries, geography, loadMap, model, busy, profile)
        }
    }
    }
    if (activityRoom != null) activityRoom.surface(body) else body()
}

internal enum class HybridPracticeSubject(
    val label: String,
    val symbol: String,
    val accent: Color,
) {
    COUNTRIES("Countries", "🌍", Color(0xFF85B88B)),
    FLAGS("Flags", "🚩", Color(0xFFE98376)),
    CAPITALS("Capitals", "🏛", Color(0xFFA98AD6)),
    RIVERS("Rivers", "≈", Color(0xFF76AAC8)),
    MOUNTAINS("Mountains", "△", Color(0xFFB99F82)),
    PHYSICAL("Physical geography", "⛰", Color(0xFF76AAC8)),
    WORLD_FACTS("World facts", "📊", Color(0xFFE9B657)),
    CHALLENGES("Challenges", "⚡", Color(0xFFE99465)),
}

internal fun hybridPracticeSubject(mode: PracticeMode): HybridPracticeSubject = when {
    "FLAG" in mode.name -> HybridPracticeSubject.FLAGS
    "CAPITAL" in mode.name -> HybridPracticeSubject.CAPITALS
    "RIVER" in mode.name -> HybridPracticeSubject.RIVERS
    mode in mountainPracticeModes -> HybridPracticeSubject.MOUNTAINS
    mode in physicalModes -> HybridPracticeSubject.PHYSICAL
    mode in setOf(PracticeMode.MIXED_EXAM, PracticeMode.TIMED, PracticeMode.SURVIVAL) -> HybridPracticeSubject.CHALLENGES
    "POPULATION" in mode.name || "AREA" in mode.name || "DENSITY" in mode.name ||
        mode == PracticeMode.HIGHER_LOWER -> HybridPracticeSubject.WORLD_FACTS
    else -> HybridPracticeSubject.COUNTRIES
}
