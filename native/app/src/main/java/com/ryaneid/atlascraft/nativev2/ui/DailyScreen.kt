package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import org.json.JSONArray

@Composable
fun DailyScreen(
    kind: DailyKind, assignment: DailyAssignment?, countries: List<Country>, map: MapContent, loadMap: () -> Unit,
    run: PracticeRun?, busy: Boolean, message: String?,
    onAdvance: (DailyAssignment, Country) -> Unit,
    start: (DailyAssignment) -> Unit, resume: () -> Unit, back: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = back) { Text("Back to Home") }
        Text(kind.title, style = MaterialTheme.typography.headlineMedium)
        if (assignment == null) {
            Text(if (busy || message == null) "Opening today’s assignment…" else message)
            return@Column
        }
        if (assignment.endedAt != null) {
            Text("Completed · ${assignment.correct} of ${assignment.total} correct")
            TextButton(onClick = resume) { Text("Open practice") }
            return@Column
        }
        if (assignment.sessionId != null) {
            Button(onClick = resume) { Text("Resume today’s round") }
            return@Column
        }
        if (run?.done == false) {
            Text("You have a round in progress.")
            Button(onClick = resume) { Text("Resume practice") }
            return@Column
        }
        val introductions = remember(assignment.introductionCodes, countries) {
            val encoded = JSONArray(assignment.introductionCodes)
            List(encoded.length()) { index ->
                val item = encoded.optJSONObject(index)
                if (item == null) countries.firstOrNull { it.code == encoded.getString(index) }
                else Country(item.getString("code"), item.getString("name"), item.getString("capital"),
                    item.getString("continent"), item.getString("subregion"), "", emptyList())
            }
        }
        val country = introductions.getOrNull(assignment.guidedCount)
        if (country != null) {
            Text("New country ${assignment.guidedCount + 1} of ${introductions.size}")
            Text(country.name, style = MaterialTheme.typography.titleLarge)
            Text("Capital: ${country.capital}")
            Text("${country.subregion} · ${country.continent}")
            CountryFlag(country.code, Modifier.size(138.dp, 90.dp), "Flag of ${country.name}")
            LaunchedEffect(Unit) { loadMap() }
            map.geometry?.let {
                QuizMap(it, setOf("c:${country.continent}"), countries, MapHighlights(selection = country.code)) {}
            }
            Button(onClick = { onAdvance(assignment, country) }, enabled = !busy) { Text("Continue learning") }
        } else {
            Text(when {
                kind == DailyKind.PUZZLE -> "Recall geography you’ve already studied."
                introductions.isEmpty() -> "Reinforce skills from your current curriculum."
                else -> "Recall the countries you just studied."
            })
            Button(onClick = { start(assignment) }, enabled = !busy) {
                Text(if (kind == DailyKind.PUZZLE) "Start puzzle" else "Start recall")
            }
        }
    }
}
