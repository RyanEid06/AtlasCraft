package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.ryaneid.atlascraft.nativev2.ui.rooms.StudyRegionControls
import kotlin.math.abs

internal enum class DeckKind(val label: String, val skill: String) {
    Capitals("Capitals", "capital"), Flags("Flags", "flag"), Regions("Regions", "region"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Flashcards(
    countries: List<Country>,
    scope: String,
    introductions: List<String>?,
    markStudied: (Country, String) -> Unit,
    focusedDeck: DeckKind? = null,
    banner: (@Composable () -> Unit)? = null,
    openPractice: ((String) -> Unit)? = null,
    close: () -> Unit,
) {
    val focused = focusedDeck != null
    var activeScope by rememberSaveable(scope) { mutableStateOf(scope) }
    val eligible = remember(countries, activeScope) { countries.filter { it.inScope(activeScope) } }
    var order by remember(eligible) { mutableStateOf(eligible) }
    var current by rememberSaveable(activeScope) { mutableIntStateOf(0) }
    var faceUp by rememberSaveable(activeScope) { mutableStateOf(false) }
    var deck by rememberSaveable(focusedDeck) { mutableStateOf(focusedDeck ?: DeckKind.Capitals) }
    val known = remember(introductions) { introductions?.toHashSet() }
    var drag by remember { mutableFloatStateOf(0f) }
    val card = order.getOrNull(current)
    val creditKey = card?.let { "country." + it.code + "." + deck.skill }
    var chooserObscures by remember { mutableStateOf(false) }
    var answerVisible by remember(creditKey, faceUp) { mutableStateOf(false) }
    var promptVisible by remember(creditKey, faceUp) { mutableStateOf(false) }
    val studied = creditKey != null && known?.contains(creditKey) == true
    ForegroundStudyCredit(creditKey, known != null && !studied && faceUp && !chooserObscures && answerVisible && promptVisible) {
        card?.let { markStudied(it, deck.skill) }
    }

    fun move(delta: Int) {
        if (order.isEmpty()) return
        current = (current + delta + order.size) % order.size
        faceUp = false
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (focused) {
            banner?.invoke()
            StudyRegionControls(countries, activeScope, { activeScope = it }, reportChooserVisible = { chooserObscures = it })
        } else {
            OutlinedButton(onClick = close) { Text("Back to Atlas") }
            Text("Flashcards", style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckKind.entries.forEach { choice ->
                    FilterChip(
                        selected = deck == choice, onClick = { deck = choice; faceUp = false },
                        label = { Text(choice.label) },
                    )
                }
            }
        }
        if (card == null) {
            Text("No cards in this region.")
            return@Column
        }
        Text("${current + 1} of ${order.size}", style = MaterialTheme.typography.labelLarge)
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
            colors = CardDefaults.cardColors(
                containerColor = if (focused) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (deck == DeckKind.Flags) CountryFlag(card.code, Modifier.size(160.dp, 96.dp).studyViewport(0.65f) { promptVisible = it },
                    description = if (faceUp) "Flag of ${card.name}" else "Flag to identify")
                else {
                    if (focusedDeck == DeckKind.Capitals) Text("Capital of", style = MaterialTheme.typography.labelLarge)
                    Text(card.name, Modifier.studyViewport(0.75f) { promptVisible = it }, style = MaterialTheme.typography.titleLarge)
                }
                if (faceUp) {
                    val answer = when (deck) {
                        DeckKind.Capitals -> card.capital
                        DeckKind.Flags -> card.name
                        DeckKind.Regions -> listOf(card.subregion, card.continent).joinToString(" · ")
                    }
                    Text(answer, Modifier.studyViewport(0.75f) { answerVisible = it && answer.isNotBlank() },
                        style = MaterialTheme.typography.titleLarge)
                    if (studied) Text("Studied")
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                        OutlinedButton(onClick = { faceUp = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Hide answer")
                        }
                    }
                } else {
                    Button(onClick = { faceUp = true }, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                        Text(when (focusedDeck) {
                        DeckKind.Flags -> "Show country"
                        DeckKind.Capitals -> "Show capital"
                        else -> "Reveal answer"
                    })
                    }
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            OutlinedButton(onClick = { move(-1) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Previous") }
            if (!focused) OutlinedButton(onClick = { order = eligible.shuffled(); current = 0; faceUp = false },
                modifier = Modifier.heightIn(min = 48.dp)) { Text("Shuffle") }
            OutlinedButton(onClick = { move(1) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(when (focusedDeck) {
                    DeckKind.Flags -> "Next flag"
                    DeckKind.Capitals -> "Next capital"
                    else -> "Next card"
                })
            }
        }
        if (openPractice != null) OutlinedButton(onClick = { openPractice(activeScope) },
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
            Text(when (focusedDeck) {
                DeckKind.Flags -> "Practice these flags"
                DeckKind.Capitals -> "Practice these capitals"
                else -> "Practice this region"
            })
        }
    }
}
