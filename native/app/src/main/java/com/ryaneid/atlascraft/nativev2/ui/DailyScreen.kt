package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.data.isFeaturedPuzzleSnapshot
import com.ryaneid.atlascraft.nativev2.data.questionSnapshot
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import org.json.JSONArray

@Composable
fun DailyScreen(
    kind: DailyKind, assignment: DailyAssignment?, countries: List<Country>, map: MapContent, loadMap: () -> Unit,
    run: PracticeRun?, busy: Boolean, message: String?,
    features: List<GeographyFeature>, loadGeography: () -> Unit, onAdvance: (DailyAssignment) -> Unit,
    start: (DailyAssignment) -> Unit, resume: (String?) -> Unit, shelve: () -> Unit,
    back: () -> Unit, startLearning: () -> Unit, rewardXp: Int?, replay: (String) -> Unit,
    featuredStreak: Int = 0, openExtras: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = back) { Text("Back to Home") }
        if (kind == DailyKind.PUZZLE) {
            Text("Puzzle streak: $featuredStreak ${if (featuredStreak == 1) "day" else "days"}",
                style = MaterialTheme.typography.titleMedium)
        }
        if (assignment == null) {
            Text(if (busy || message == null) "Opening today’s assignment…" else message)
            if (kind == DailyKind.EXTRAS && !busy && message != null) {
                Button(onClick = startLearning) { Text("Start learning") }
            }
            return@Column
        }
        val featured = remember(assignment.questions) { isFeaturedPuzzleSnapshot(assignment.questions) }
        if (assignment.endedAt != null) {
            Text("Completed · ${assignment.correct} of ${assignment.total} correct")
            if (rewardXp != null) Text("$rewardXp XP earned")
            assignment.sessionId?.let { id ->
                TextButton(onClick = { replay(id) }, enabled = !busy && run?.done != false) { Text("Review this round") }
            }
            openExtras?.let { TextButton(onClick = it) { Text("Practice challenges") } }
            return@Column
        }
        if (run?.done == false && run.row.id != assignment.sessionId) {
            Text("You have a round in progress.")
            Button(onClick = { resume(null) }) { Text("Resume practice") }
            TextButton(onClick = shelve, enabled = !busy) { Text("Save it for later") }
            return@Column
        }
        if (assignment.sessionId != null) {
            Button(onClick = { resume(assignment.sessionId) }) { Text("Resume today’s round") }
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
        val skills = if (position < introductions.length()) dailyIntroductionSkills(assignment) else emptyList()
        if (position < introductions.length()) {
            val lesson = if (skills.size == 3 && country != null) "New country" else "Learn"
            Text("$lesson ${position + 1} of ${introductions.length()}", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { position.toFloat() / introductions.length() }, Modifier.fillMaxWidth())
            Button(onClick = { onAdvance(assignment) }, enabled = !busy && skills.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()) {
                Text(if (position + 1 == introductions.length()) "Ready to recall" else "Continue")
            }
        }
        if (country != null && position < introductions.length()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(country.name, style = MaterialTheme.typography.headlineMedium)
                    Text("Capital · ${country.capital}")
                    Text("${country.subregion} · ${country.continent}")
                    item?.optString("detail")?.takeIf(String::isNotBlank)?.let { Text("Population · $it") }
                }
                CountryFlag(country.code, Modifier.size(96.dp, 60.dp), "Flag of ${country.name}")
            }
            LaunchedEffect(Unit) { loadMap() }
            map.geometry?.let {
                QuizMap(it, setOf("c:${country.continent}"), countries, MapHighlights(selection = country.code)) {}
            }
        } else if (featureId.isNotEmpty() && item != null && position < introductions.length()) {
            LaunchedEffect(Unit) { loadMap(); loadGeography() }
            Text(item.getString("name"), style = MaterialTheme.typography.headlineMedium)
            Text(item.getString("category"))
            item.optString("region").takeIf(String::isNotBlank)?.let { Text(it) }
            item.optString("fact").takeIf(String::isNotBlank)?.let { Text(it) }
            item.optString("detail").takeIf(String::isNotBlank)?.let { Text(it) }
            val feature = features.firstOrNull { it.id == featureId }
            if (feature != null) map.geometry?.let { GeographyMap(it, countries, feature.maps.first(), false) }
        } else if (position < introductions.length()) {
            Text("This lesson item is unavailable.")
        } else {
            Text(when {
                kind == DailyKind.PUZZLE && featured -> "Find the country in five guesses. Solve it to keep your puzzle streak going."
                kind == DailyKind.PUZZLE -> "This saved puzzle uses the previous practice format."
                kind == DailyKind.EXTRAS -> "Optional practice from topics you've studied. No effect on your puzzle streak."
                introductions.length() == 0 -> "Reinforce skills from your current curriculum."
                else -> "Recall what you just studied."
            })
            assignment.questions.takeIf(String::isNotBlank)?.let { snapshot ->
                val count = remember(snapshot) { questionSnapshot(snapshot).length() }
                Text(if (count == 1) "1 question" else "$count questions")
            }
            Button(onClick = { start(assignment) }, enabled = !busy) {
                Text(when (kind) {
                    DailyKind.PUZZLE -> "Start puzzle"
                    DailyKind.EXTRAS -> "Start practice"
                    DailyKind.LESSON -> "Start recall"
                })
            }
            openExtras?.let { TextButton(onClick = it) { Text("Practice challenges") } }
        }
    }
}
