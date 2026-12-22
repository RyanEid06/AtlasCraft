package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.RoadmapChapter
import com.ryaneid.atlascraft.nativev2.domain.RoadmapLevel
import com.ryaneid.atlascraft.nativev2.domain.RoadmapState
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.countryRoadmap
import com.ryaneid.atlascraft.nativev2.domain.featureRoadmap
import com.ryaneid.atlascraft.nativev2.domain.roadmapFeatureChapters
import com.ryaneid.atlascraft.nativev2.domain.roadmapFeatureRooms
import com.ryaneid.atlascraft.nativev2.domain.roadmapStates
import com.ryaneid.atlascraft.nativev2.ui.FocusedStudyScreen
import com.ryaneid.atlascraft.nativev2.ui.MapContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val ROADMAP_DIRECTORY = "roadmaps"
internal const val ROADMAP_ROUTE = "roadmap/{room}"
internal const val ROADMAP_ROUND_ROUTE = "roadmap-round/{room}"

@Composable
internal fun StudyRoadmapDirectory(open: (String) -> Unit, openCustom: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Choose a subject", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text("Study a short level, then practice it. Review any completed level.")
        }
        itemsIndexed(indexedRoomKeys, key = { _, key -> key }) { _, key ->
            val subject = roomDirectory.getValue(key)
            OutlinedCard(onClick = { open(key) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(subject.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Image(painterResource(subject.room.art), null, Modifier.size(34.dp))
                }
            }
        }
        item { RoomRow("Other learning tools", openCustom) }
    }
}

@Composable
internal fun StudyRoadmapScreen(
    subject: SubjectDestination,
    countries: List<Country>,
    data: GeographyData?,
    dataFailed: Boolean,
    map: MapContent,
    introductions: List<String>?,
    completed: Set<String>,
    busy: Boolean,
    activeRound: Boolean,
    loadGeography: () -> Unit,
    loadMap: () -> Unit,
    markStudied: (Set<String>) -> Unit,
    openCustom: () -> Unit,
    resumeRound: () -> Unit,
    start: (RoadmapLevel, (String?) -> Unit) -> Unit,
) {
    val roomKey = subject.room.key
    val physical = roomKey in roadmapFeatureRooms
    val needsData = physical || roomKey == "world-facts"
    LaunchedEffect(roomKey) { if (needsData) loadGeography(); if (physical) loadMap() }
    val chapters by produceState<List<RoadmapChapter>?>(initialValue = null, key1 = roomKey, key2 = countries, key3 = data to if (physical) map else null) {
        value = if (countries.isEmpty() || (needsData && data == null) || (physical && map.geometry == null && !map.failed)) null else withContext(Dispatchers.Default) {
            if (physical) {
                val features = data?.features.orEmpty()
                featureRoadmap(roomKey, features, roadmapFeatureChapters(features, countries, map.geometry))
            }
            else countryRoadmap(roomKey, countries, data?.countries.orEmpty().filterValues { it.population != null }.keys)
        }
    }
    val facts = remember(introductions) { StudiedFacts(introductions.orEmpty()) }
    var chapterTitle by rememberSaveable(roomKey) { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable(roomKey) { mutableStateOf<String?>(null) }
    var listView by rememberSaveable(roomKey) { mutableStateOf(false) }
    var message by rememberSaveable(roomKey) { mutableStateOf<String?>(null) }
    val chapter = chapters?.firstOrNull { it.title == chapterTitle }
    val selected = chapter?.levels?.firstOrNull { it.id == selectedId }
    val roomy = LocalDensity.current.fontScale < 1.5f
    BackHandler(selectedId != null || chapterTitle != null) {
        if (selectedId != null) selectedId = null else chapterTitle = null
    }
    subject.room.surface {
        if (selected != null) {
            val replay = selected.id in completed
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(selected.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        Text(if (replay) "Review level" else "Study level", style = MaterialTheme.typography.bodySmall)
                    }
                    Image(painterResource(subject.room.art), null, Modifier.size(34.dp))
                }
                key(selected.id, replay) {
                    FocusedStudyScreen(selected.facts, countries, data, map, introductions,
                        if (replay || activeRound || busy) "Back to trail" else "Start level practice",
                        loadGeography, loadMap, markStudied, replay = replay,
                        mapFocus = if (physical) emptySet() else selected.targetIds) {
                        if (replay || activeRound || busy) selectedId = null
                        else {
                            selectedId = null
                            start(selected) { result -> message = result }
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item("header") {
                    RoadmapHeading(subject.room.art, chapter?.title ?: "${subject.label} roadmap",
                        if (chapter == null) {
                            if (roomy) "Study, practice, and review at your pace" else "Choose a chapter"
                        } else if (roomy) {
                            "${chapter.levels.count { it.id in completed }} of ${chapter.levels.size} levels complete"
                        } else "${chapter.levels.count { it.id in completed }}/${chapter.levels.size} complete")
                }
                message?.let { notice -> item("notice") { Text(notice) } }
                if (activeRound && chapter?.levels?.any { level -> level.id !in completed && level.facts.all { it in facts } } == true) {
                    item("active") { RoomRow("Return to active practice", resumeRound) }
                }
                if (chapter == null) {
                    item("custom") { RoomRow("Custom study", openCustom) }
                    if (dataFailed && needsData) item("retry") { RoomRow("Retry opening the catalog", loadGeography) }
                    else if (chapters == null || introductions == null) item("loading") { Text("Opening your roadmap.") }
                    else if (chapters.orEmpty().isEmpty()) item("empty") { Text("No levels are available for this subject.") }
                    itemsIndexed(chapters.orEmpty(), key = { _, entry -> entry.title }) { _, entry ->
                        val count = entry.levels.count { it.id in completed }
                        OutlinedCard(onClick = { chapterTitle = entry.title },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(entry.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                Text("$count/${entry.levels.size}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else {
                    val states = roadmapStates(chapter.levels, facts, completed)
                    item("controls") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { chapterTitle = null; message = null },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Chapters") }
                            if (roomy) OutlinedButton(onClick = { listView = !listView },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(if (listView) "Trail view" else "List view")
                            }
                        }
                    }
                    itemsIndexed(chapter.levels, key = { _, level -> level.id }) { index, level ->
                        val state = states[index]
                        RoadmapStop(index, level.title, state, subject.room.art, roomy && !listView,
                            enabled = introductions != null && !busy && state != RoadmapState.LOCKED &&
                                (state != RoadmapState.PRACTICE || !activeRound)) {
                            message = null
                            if (state == RoadmapState.PRACTICE) {
                                start(level) { result -> message = result }
                            } else selectedId = level.id
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapHeading(art: Int, title: String, subtitle: String) {
    val c = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = c.primaryContainer, contentColor = c.onPrimaryContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            if (LocalDensity.current.fontScale < 1.5f) {
                Image(painterResource(art), null, Modifier.size(52.dp).alpha(.8f))
            }
        }
    }
}

@Composable
private fun RoadmapStop(
    index: Int, title: String, state: RoadmapState, art: Int, trail: Boolean, enabled: Boolean, click: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme
    val points = floatArrayOf(24f, 39f, 25f, 13f)
    val ready = state == RoadmapState.READY || state == RoadmapState.PRACTICE
    val done = state == RoadmapState.COMPLETE
    val lineColor = if (ready || done) tint.primary else tint.outline
    Box(Modifier.fillMaxWidth()) {
        if (trail) {
            Canvas(Modifier.matchParentSize()) {
                val previous = points[(index + 3) % 4].dp.toPx()
                val current = points[index % 4].dp.toPx()
                val next = points[(index + 1) % 4].dp.toPx()
                val start = Offset((previous + current) / 2, 0f)
                val center = Offset(current, size.height / 2)
                val end = Offset((current + next) / 2, size.height)
                val path = Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(current, size.height * .24f, center.x, center.y)
                    quadraticTo(current, size.height * .76f, end.x, end.y)
                }
                drawPath(path, lineColor, style = Stroke(2.dp.toPx()))
                drawCircle(tint.background, 8.dp.toPx(), center)
                drawCircle(lineColor, 6.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                if (ready || done) drawCircle(lineColor, 3.dp.toPx(), center)
            }
            if (index % 4 == 2) Image(painterResource(art), null,
                Modifier.align(Alignment.BottomStart).padding(start = 3.dp).size(17.dp).alpha(.44f))
        }
        OutlinedCard(onClick = click, enabled = enabled,
            modifier = Modifier.fillMaxWidth().padding(start = if (trail) 56.dp else 0.dp).heightIn(min = 56.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = if (ready) tint.primaryContainer else tint.surface,
                disabledContainerColor = tint.surfaceVariant,
                disabledContentColor = tint.onSurfaceVariant)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(shape = MaterialTheme.shapes.medium, color = tint.secondaryContainer, contentColor = tint.onSecondaryContainer) {
                    Text("${index + 1}", Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = MaterialTheme.typography.titleMedium)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(when (state) {
                        RoadmapState.READY -> "Study"
                        RoadmapState.PRACTICE -> "Practice"
                        RoadmapState.COMPLETE -> "Complete · Review"
                        RoadmapState.LOCKED -> "Locked · Finish the previous level"
                    }, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
