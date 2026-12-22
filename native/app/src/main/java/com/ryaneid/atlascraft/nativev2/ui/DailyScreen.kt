package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.isFeaturedPuzzleSnapshot
import com.ryaneid.atlascraft.nativev2.data.questionSnapshot
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import org.json.JSONArray

@Composable
fun DailyScreen(
    kind: DailyKind, assignment: DailyAssignment?, countries: List<Country>, map: MapContent, loadMap: () -> Unit,
    run: PracticeRun?, busy: Boolean, message: String?,
    features: List<GeographyFeature>, loadGeography: () -> Unit, studied: List<String>?,
    onStudy: (Set<String>) -> Unit, onAdvance: (DailyAssignment) -> Unit,
    start: (DailyAssignment) -> Unit, resume: (String?) -> Unit, shelve: () -> Unit,
    back: () -> Unit, startLearning: () -> Unit, rewardXp: Int?, replay: (String) -> Unit,
    featuredStreak: Int = 0, openExtras: (() -> Unit)? = null, dayChanged: Boolean = false,
) {
    val scroll = rememberScrollState()
    val learned = remember(studied) { studied?.let(::StudiedFacts) }
    LaunchedEffect(assignment?.day, assignment?.guidedCount) { scroll.scrollTo(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("TODAY'S ADVENTURE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        if (kind == DailyKind.PUZZLE) {
            if (dayChanged) Text("A new day began while you studied. This is today's puzzle.")
            DailyCard(tinted = true) {
                Text("Puzzle streak: $featuredStreak ${if (featuredStreak == 1) "day" else "days"}",
                    style = MaterialTheme.typography.titleSmall)
            }
        }
        if (assignment == null) {
            DailyCard { Text(if (busy || message == null) "Opening today's assignment." else message) }
            if (kind != DailyKind.LESSON && !busy && message != null) {
                DailyAction("Start learning", onClick = startLearning)
            }
            return@Column
        }
        val featured = remember(assignment.questions) { isFeaturedPuzzleSnapshot(assignment.questions) }
        if (assignment.endedAt != null) {
            DailyCard(tinted = true) {
                Text("Completed • ${assignment.correct} of ${assignment.total} correct",
                    style = MaterialTheme.typography.titleLarge)
                if (rewardXp != null) Text("$rewardXp XP earned")
            }
            assignment.sessionId?.let { id ->
                OutlinedButton(onClick = { replay(id) }, enabled = !busy && run?.done != false,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Review this round") }
            }
            openExtras?.let { OutlinedButton(onClick = it, modifier = Modifier.heightIn(min = 48.dp)) { Text("Practice challenges") } }
            return@Column
        }
        if (run?.done == false && run.row.id != assignment.sessionId) {
            DailyCard { Text("You have a round in progress.") }
            DailyAction("Resume practice", onClick = { resume(null) })
            OutlinedButton(onClick = shelve, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) { Text("Save it for later") }
            return@Column
        }
        if (assignment.sessionId != null) {
            DailyCard { Text("Continue from where you left off.") }
            DailyAction("Resume today's round", onClick = { resume(assignment.sessionId) })
            return@Column
        }
        val introductions = remember(assignment.introductionCodes) { JSONArray(assignment.introductionCodes) }
        val position = assignment.guidedCount
        val item = introductions.optJSONObject(position)
        val featureId = item?.optString("feature").orEmpty()
        val country = if (featureId.isNotEmpty()) null else if (item == null) {
            countries.firstOrNull { it.code == introductions.optString(position) }
        } else Country(item.getString("code"), item.getString("name"), item.getString("capital"),
            item.getString("continent"), item.getString("subregion"), "", emptyList())
        val guided = position < introductions.length()
        val skills = if (guided) dailyIntroductionSkills(assignment) else emptyList()
        if (guided) {
            val showsLocation = skills.any { it.endsWith(".location") }
            val step = Triple(assignment.day, assignment.kind, position)
            var cardVisible by remember(step) { mutableStateOf(false) }
            var mapVisible by remember(step) { mutableStateOf(false) }
            val pending = skills.filterTo(mutableSetOf()) { learned != null && it !in learned }
            val guideLoaded = country != null || (featureId.isNotEmpty() && item != null)
            val canCredit = guideLoaded && cardVisible && (!showsLocation || (map.geometry != null && mapVisible))
            val recorded = learned != null && skills.isNotEmpty() && pending.isEmpty()
            ForegroundStudyCredit(step, !busy && pending.isNotEmpty() && canCredit) { onStudy(pending) }
            val lesson = if (showsLocation && country != null) "New country" else "Learn"
            Text("$lesson ${position + 1} of ${introductions.length()}", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { position.toFloat() / introductions.length() }, Modifier.fillMaxWidth())
            val studyCard = Modifier.studyViewport(0.6f) { cardVisible = it }
            val studyMap = Modifier.fillMaxWidth().heightIn(max = 245.dp).aspectRatio(1.55f)
                .studyViewport(0.5f) { mapVisible = it }
            if (country != null) {
                DailyCard(modifier = studyCard) {
                    CountryFlag(country.code, Modifier.size(84.dp, 52.dp), "Flag of " + country.name)
                    Text(country.name, style = MaterialTheme.typography.titleLarge)
                    Text("Capital: " + country.capital, style = MaterialTheme.typography.bodyLarge)
                    val region = listOf(country.subregion, country.continent).filter(String::isNotBlank).distinct()
                    if (region.isNotEmpty()) Text(region.joinToString(" / "), style = MaterialTheme.typography.bodyMedium)
                    item?.optString("detail")?.takeIf(String::isNotBlank)?.let { Text("Population: " + it) }
                }
                LaunchedEffect(Unit) { loadMap() }
                val geometry = map.geometry
                if (geometry != null) {
                    QuizMap(geometry, setOf("c:" + country.continent), countries, MapHighlights(selection = country.code),
                        focusCodes = setOf(country.code), viewport = studyMap, keepScope = true, showZoomControls = false) {}
                } else if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
                else Text("Opening the map.", style = MaterialTheme.typography.bodySmall)
            } else if (featureId.isNotEmpty() && item != null) {
                LaunchedEffect(Unit) { loadMap(); loadGeography() }
                DailyCard(modifier = studyCard) {
                    Text(item.getString("category"), style = MaterialTheme.typography.labelLarge)
                    Text(item.getString("name"), style = MaterialTheme.typography.titleLarge)
                    item.optString("region").takeIf(String::isNotBlank)?.let { Text(it) }
                    item.optString("detail").takeIf(String::isNotBlank)?.let { Text(it) }
                    item.optString("fact").takeIf(String::isNotBlank)?.let { StudyFactBullet(it) }
                }
                val feature = features.firstOrNull { it.id == featureId }
                if (feature != null) map.geometry?.let { geometry ->
                    feature.maps.firstOrNull()?.let { shape ->
                        GeographyMap(geometry, countries, shape, false, modifier = studyMap,
                            river = feature.category == "Rivers" || feature.category == "Lakes and reservoirs",
                            terrain = feature.category.startsWith("Mountain") || feature.category == "Volcanoes",
                            boundedRegion = true, showZoomControls = false)
                    }
                }
                if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
            } else {
                DailyCard { Text("This lesson item is unavailable.") }
            }
            if (recorded) Text("Study saved.", style = MaterialTheme.typography.labelLarge)
            DailyAction(if (position + 1 == introductions.length()) "Ready to recall" else "Continue",
                enabled = !busy && recorded && (!showsLocation || map.geometry != null),
                onClick = { onAdvance(assignment) })
            OutlinedButton(onClick = back, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Save for later")
            }
        } else {
            DailyCard(tinted = true) {
                Text(when {
                    kind == DailyKind.PUZZLE && featured -> "Find the country in five guesses. Solve it to keep your puzzle streak going."
                    kind == DailyKind.PUZZLE -> "This saved puzzle uses the previous practice format."
                    kind == DailyKind.EXTRAS -> "Optional practice from topics you've studied. No effect on your puzzle streak."
                    introductions.length() == 0 -> "Reinforce skills from your current curriculum."
                    else -> "Recall what you just studied."
                }, style = MaterialTheme.typography.titleMedium)
                assignment.questions.takeIf(String::isNotBlank)?.let { snapshot ->
                    val count = remember(snapshot) { questionSnapshot(snapshot).length() }
                    Text(if (count == 1) "1 question" else "$count questions")
                }
            }
            DailyAction(when (kind) {
                DailyKind.PUZZLE -> "Start puzzle"
                DailyKind.EXTRAS -> "Start practice"
                DailyKind.LESSON -> "Start recall"
            }, enabled = !busy, onClick = { start(assignment) })
            openExtras?.let { OutlinedButton(onClick = it, modifier = Modifier.heightIn(min = 48.dp)) { Text("Practice challenges") } }
        }
    }
}

@Composable
private fun DailyCard(tinted: Boolean = false, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (tinted) colors.secondaryContainer else colors.surface,
            contentColor = if (tinted) colors.onSecondaryContainer else colors.onSurface,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
private fun DailyAction(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label)
    }
}
