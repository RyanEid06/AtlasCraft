package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.Country
import kotlin.math.abs

private enum class DeckKind(val label: String, val skill: String) {
    Capitals("Capitals", "capital"), Flags("Flags", "flag"), Regions("Regions", "region"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Flashcards(
    countries: List<Country>,
    scope: String,
    introductions: List<String>,
    markStudied: (Country, String) -> Unit,
    close: () -> Unit,
) {
    val eligible = remember(countries, scope) { countries.filter { it.inScope(scope) } }
    var order by remember(eligible) { mutableStateOf(eligible) }
    var current by remember(eligible) { mutableIntStateOf(0) }
    var faceUp by rememberSaveable { mutableStateOf(false) }
    var deck by rememberSaveable { mutableStateOf(DeckKind.Capitals) }
    var drag by remember { mutableFloatStateOf(0f) }
    val card = order.getOrNull(current)

    fun move(delta: Int) {
        if (order.isEmpty()) return
        current = (current + delta + order.size) % order.size
        faceUp = false
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = close) { Text("Back to Atlas") }
        Text("Flashcards", style = MaterialTheme.typography.headlineMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeckKind.entries.forEach { choice ->
                FilterChip(
                    selected = deck == choice, onClick = { deck = choice; faceUp = false },
                    label = { Text(choice.label) },
                )
            }
        }
        if (card == null) {
            Text("No cards in this region.")
            return@Column
        }
        Text("Card ${current + 1} of ${order.size} · Swipe or use Previous and Next")
        Card(
            modifier = Modifier.fillMaxWidth().pointerInput(current, order) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (abs(drag) >= 36.dp.toPx()) move(if (drag > 0) -1 else 1) },
                ) { change, distance ->
                    change.consume()
                    drag += distance
                }
            },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (deck == DeckKind.Flags) CountryFlag(card.code, Modifier.size(160.dp, 96.dp),
                    description = if (faceUp) "Flag of ${card.name}" else "Flag to identify")
                else Text(card.name, style = MaterialTheme.typography.titleLarge)
                if (faceUp) {
                    val answer = when (deck) {
                        DeckKind.Capitals -> card.capital
                        DeckKind.Flags -> card.name
                        DeckKind.Regions -> "${card.subregion} · ${card.continent}"
                    }
                    Text(answer, style = MaterialTheme.typography.titleLarge)
                    if ("country.${card.code}.${deck.skill}" in introductions) Text("Studied")
                    else TextButton(onClick = { markStudied(card, deck.skill) }) { Text("Mark studied") }
                }
                Button(onClick = { faceUp = !faceUp }) { Text(if (faceUp) "Hide answer" else "Reveal answer") }
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { move(-1) }) { Text("Previous") }
            TextButton(onClick = { order = eligible.shuffled(); current = 0; faceUp = false }) { Text("Shuffle") }
            TextButton(onClick = { move(1) }) { Text("Next card") }
        }
    }
}
