package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.DailyReward
import com.ryaneid.atlascraft.nativev2.data.PracticeHistoryRow
import com.ryaneid.atlascraft.nativev2.data.SkillReview
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.LearningStatus
import com.ryaneid.atlascraft.nativev2.domain.NextLearningAction
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import com.ryaneid.atlascraft.nativev2.domain.ReviewScheduleSummary
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.activityStreak
import com.ryaneid.atlascraft.nativev2.domain.prioritizeReview
import com.ryaneid.atlascraft.nativev2.domain.reviewEvidenceLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
private fun MasteryRows(countries: List<Country>, skills: Map<String, RecallState>, today: Long) {
    listOf("Locations" to "location", "Flags" to "flag", "Capitals" to "capital").forEach { (label, topic) ->
        val mastered = countries.count { skills["country.${it.code}.$topic"]?.status(today, true) == LearningStatus.MASTERED }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$mastered / ${countries.size}", style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { if (countries.isEmpty()) 0f else mastered.toFloat() / countries.size },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActivityCalendar(rewards: List<DailyReward>, today: Long) {
    val dateFormat = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }
    }
    val byDay = remember(rewards) { rewards.groupBy { it.day } }
    fun count(day: Long): Int = byDay[day].orEmpty().count { it.source.startsWith("activity:") }
        .takeIf { it > 0 } ?: byDay[day].orEmpty().size
    val first = today - Math.floorMod(today + 3, 7L) - 7 * 7
    var selected by rememberSaveable(today) { mutableStateOf(today) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val colors = listOf(
        MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.secondaryContainer,
        androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, .55f),
        MaterialTheme.colorScheme.primary,
    )
    fun date(day: Long) = dateFormat.format(Date(day * 86_400_000L))
    fun detail(day: Long): String {
        val earned = byDay[day].orEmpty()
        return if (earned.isEmpty()) "No completed activity" else "${count(day)} activities · ${earned.sumOf { it.xp }} XP earned"
    }
    Text("Activity calendar", style = MaterialTheme.typography.titleMedium)
    Text("${date(first)} – ${date(today)}", style = MaterialTheme.typography.bodySmall)
    // Color gives an overview only. The date picker and date controls expose the
    // same complete history as text without requiring taps on tightly spaced cells.
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (LocalDensity.current.fontScale <= 1.3f) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { letter ->
                Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                    Text(letter, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        repeat(8) { week ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { weekday ->
                    val day = first + 7 * week + weekday
                    val tint = if (day <= today) colors[count(day).coerceAtMost(3)] else Color.Transparent
                    Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(3.dp)).background(tint))
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Less", style = MaterialTheme.typography.labelSmall)
        colors.forEach { Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(it)) }
        Text("More", style = MaterialTheme.typography.labelSmall)
    }
    Text(date(selected), style = MaterialTheme.typography.titleSmall)
    Text(detail(selected), style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { selected-- }, enabled = selected > first,
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Previous day") }
        TextButton(onClick = { selected++ }, enabled = selected < today,
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Next day") }
        OutlinedButton(onClick = { pickingDate = true },
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Choose date") }
    }
    if (pickingDate) ModalBottomSheet(onDismissRequest = { pickingDate = false }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.78f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Activity by date", style = MaterialTheme.typography.titleLarge)
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items((today downTo first).toList(), key = { it }) { day ->
                    FilterChip(selected = day == selected, onClick = { selected = day; pickingDate = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), label = {
                            Column(Modifier.padding(vertical = 7.dp)) {
                                Text(date(day), style = MaterialTheme.typography.titleSmall)
                                Text(detail(day), style = MaterialTheme.typography.bodySmall)
                            }
                        })
                }
            }
        }
    }
}

internal data class RoomStudyTotals(val countries: Int, val capitals: Int, val highestPeaks: Int?)

@Composable
internal fun Progress(
    study: RoomStudyTotals?, totals: AttemptTotals?, history: List<PracticeHistoryRow>, badges: List<String>, reviewSchedule: ReviewScheduleSummary,
    assignments: List<DailyAssignment>, rewards: List<DailyReward>, today: Long, assignmentDay: Long,
    countries: List<Country>, skills: Map<String, RecallState>,
    next: String, actNext: () -> Unit,
    openSkills: () -> Unit, openLearning: (StudyPage) -> Unit, canReplay: Boolean, replay: (String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Eyebrow("Your journey")
                Heading("Look how far you’ve come.")
            }
        }
        item {
            StudyCard {
                Text("Next for you", style = MaterialTheme.typography.titleMedium)
                Button(onClick = actNext, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(next) }
                if (next != NextLearningAction.START_PATH.action) {
                    TextButton(onClick = { openLearning(StudyPage.PATHS) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Learning paths")
                    }
                }
                if (reviewSchedule.dueCount > 0 || reviewSchedule.nextDay != null) {
                    var explainReview by rememberSaveable { mutableStateOf(false) }
                    if (reviewSchedule.dueCount > 0) {
                        Text("Due for review: ${reviewSchedule.dueCount}")
                    } else {
                        val nextDay = reviewSchedule.nextDay
                        if (nextDay != null && nextDay in 0L..3_652_058L) {
                            val formatter = remember {
                                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
                                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                                }
                            }
                            Text("Next review: ${formatter.format(Date(nextDay * 86_400_000L))}")
                        }
                    }
                    TextButton(onClick = { explainReview = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Why this review?")
                    }
                    if (explainReview) {
                        AlertDialog(
                            onDismissRequest = { explainReview = false },
                            title = { Text("Why this review?") },
                            text = { Text("Reviews start with studied skills that are overdue. A correct answer when a skill is due can lengthen the wait until the next review. Hints and skipped answers do not advance it.") },
                            confirmButton = { TextButton(onClick = { explainReview = false }) { Text("Done") } },
                        )
                    }
                }
            }
        }
        item {
            val longest = activityStreak(rewards.map { it.day }, today)
            HybridGrid(
                listOf("Day streak" to longest.current, "XP" to rewards.sumOf { it.xp }, "Badges" to badges.size),
                limit = 3, minTileDp = 84f,
            ) { (label, value), tile ->
                Card(tile, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value.toString(), style = MaterialTheme.typography.titleLarge)
                        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        item {
            StudyCard {
                Text("Study and accuracy", style = MaterialTheme.typography.titleMedium)
                if (study == null || totals == null) Text("Opening progress.")
                else {
                    Text("Countries studied: " + study.countries)
                    Text("Capitals studied: " + study.capitals)
                    study.highestPeaks?.let { Text("Highest peaks studied: $it of 7") }
                    Text("Answers: " + totals.total + " · Correct: " + totals.correct)
                }
            }
        }
        item {
            StudyCard {
                Text("World mastery", style = MaterialTheme.typography.titleLarge)
                Text("Measured recall by skill")
                MasteryRows(countries, skills, today)
                OutlinedButton(onClick = { openLearning(StudyPage.MAP) },
                    modifier = Modifier.fillMaxWidth()) { Text("Open mastery map") }
            }
        }
        item { StudyCard { ActivityCalendar(rewards, today) } }
        item {
            StudyCard {
                Text("Learning tools", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = openSkills) { Text("Skill progress and answers") }
                StudyPage.entries.filter { it != StudyPage.MAP && it != StudyPage.PATHS }.forEach { page ->
                    TextButton(onClick = { openLearning(page) }) { Text(page.label) }
                }
            }
        }
        item {
            StudyCard {
                Text("Daily learning", style = MaterialTheme.typography.titleMedium)
                DailyOverview(assignments.filter { it.day == assignmentDay }, rewards, today)
                Text("Longest streak · ${activityStreak(rewards.map { it.day }, today).longest} days")
            }
        }

        item {
            StudyCard {
                Text("Badges", style = MaterialTheme.typography.titleMedium)
                var detail by rememberSaveable { mutableStateOf<String?>(null) }
                var showAll by rememberSaveable { mutableStateOf(false) }
                val longest = activityStreak(rewards.map { it.day }, today).longest
                val earned = badges.toSet()
                val main = linkedMapOf(
                    "First Voyage" to "Complete your first qualifying round.",
                    "Perfect daily puzzle" to "Answer every question correctly in an official daily puzzle.",
                    "7-day streak" to "Complete qualifying learning on seven consecutive local dates. Best streak · $longest days.",
                    "100 flags mastered" to "Reach a 30-day review interval for 100 different country flags.",
                )
                val names = if (showAll) (main.keys + badges).distinct() else main.keys.take(3)
                names.forEach { name ->
                    TextButton(onClick = { detail = name }) { Text("$name · ${if (name in earned) "Earned" else "Locked"}") }
                }
                TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show fewer badges" else "View all badges") }
                detail?.let { name ->
                    val date = when (name) {
                        "First Voyage" -> history.minOfOrNull { it.endedAt }
                        "Perfect daily puzzle" -> assignments.asSequence().filter { it.kind == DailyKind.PUZZLE &&
                            it.correct != null && it.correct == it.total }.mapNotNull { it.endedAt }.minOrNull()
                        else -> null
                    }
                    val formatted = date?.let { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(it)) }
                    AlertDialog(onDismissRequest = { detail = null }, title = { Text(name) },
                        text = { Text(listOfNotNull(
                            if (name in earned) formatted?.let { "Earned $it" } ?: "Earned" else "Locked",
                            main[name],
                        ).joinToString("\n\n")) },
                        confirmButton = { TextButton(onClick = { detail = null }) { Text("Done") } })
                }
            }
        }
        val weak = skills.entries
            .filter { (_, skill) -> skill.correct + skill.incorrect >= 3 && skill.difficulty >= 0.6 }
            .groupBy { it.key.substringAfterLast('.') }
            .entries.sortedByDescending { (_, items) -> items.size }.take(3)
        if (weak.isNotEmpty()) item {
            StudyCard {
                Text("Topics to review", style = MaterialTheme.typography.titleMedium)
                weak.forEach { (topic, items) ->
                    Text("${topic.replaceFirstChar { it.titlecase() }} · ${items.size} skills need practice")
                }
                TextButton(onClick = openSkills) { Text("Review progress") }
            }
        }
        item { Text("Round history", style = MaterialTheme.typography.titleLarge) }
        if (history.isEmpty()) item { Text("Completed rounds appear here.") }
        items(history, key = { it.id }) { round ->
            StudyCard {
                val mode = PracticeMode.valueOf(round.mode).title
                Text(round.setName ?: mode, style = MaterialTheme.typography.titleMedium)
                if (round.setName != null) Text(mode)
                Text("${round.correct} / ${round.total} correct · ${round.score} points")
                TextButton(onClick = { replay(round.id) }, enabled = canReplay) { Text("Replay round") }
            }
        }
    }
}

@Composable
private fun DailyOverview(assignments: List<DailyAssignment>, rewards: List<DailyReward>, today: Long) {
    val xp = rewards.sumOf { it.xp }
    val streak = activityStreak(rewards.map { it.day }, today)
    Text("Level ${xp / 100 + 1} · $xp XP · ${streak.current}-day streak",
        style = MaterialTheme.typography.titleMedium)
    val completed = assignments.count { it.kind != DailyKind.EXTRAS && it.endedAt != null }
    if (completed > 0) Text("Today: $completed of 2 daily rounds completed")
}

@Composable
internal fun SkillProgressPage(
    countries: List<Country>, features: List<GeographyFeature>, progress: Map<String, RecallState>, exposed: Set<String>, studied: StudiedFacts, reviews: List<SkillReview>,
    today: Long, ready: Boolean, start: () -> Unit, back: () -> Unit,
) {
    val byCode = remember(countries) { countries.associateBy { it.code } }
    val byFeature = remember(features) { features.associateBy { it.id } }
    val ordered = remember(exposed, progress, today) { prioritizeReview(exposed, progress, today) }
    var showAnswers by rememberSaveable { mutableStateOf(false) }
    fun describe(id: String): String {
        if (id.startsWith("feature.")) {
            val feature = byFeature[id.removePrefix("feature.").substringBeforeLast('.')]
            return if (feature != null) "${feature.name} · Location" else "Physical geography · Location"
        }
        val code = id.substringAfter("country.").substringBefore('.')
        val topic = id.substringAfterLast('.').replaceFirstChar { it.titlecase() }
        return "${byCode[code]?.name ?: code} · $topic"
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = back) { Text("Back to Progress") }
                Heading("Skill progress")
                if (ordered.isEmpty()) Text("Study a country or answer a question to start skill review.")
                else Button(onClick = start, enabled = ready) { Text("Review skills") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !showAnswers, onClick = { showAnswers = false }, label = { Text("Skills") })
                    FilterChip(selected = showAnswers, onClick = { showAnswers = true }, label = { Text("Recent answers") })
                }
            }
        }
        if (!showAnswers) items(ordered, key = { it }) { id ->
            val state = progress[id] ?: RecallState()
            StudyCard {
                Text(describe(id), style = MaterialTheme.typography.titleMedium)
                Text(state.reviewEvidenceLabel(today, id in studied))
                if (state.status(today, id in studied) == LearningStatus.MASTERED) Text("Mastered")
                val attempts = state.correct + state.incorrect
                if (attempts > 0) Text("${state.correct} correct · ${state.incorrect} incorrect · ${state.responseTotalMs / attempts / 1000.0}s average")
                state.dueDay?.let { due ->
                    if (due == today + 1L) Text("Review tomorrow")
                    else if (due > today) Text("Review in ${due - today} days")
                }
            }
        }
        if (showAnswers && reviews.isEmpty()) item { Text("Your practice answers appear here.") }
        if (showAnswers) items(reviews, key = { "${it.sessionId}:${it.position}" }) { answer ->
            StudyCard {
                Text(describe(answer.skillId), style = MaterialTheme.typography.titleMedium)
                val label = when (answer.outcome) {
                    RecallOutcome.CORRECT -> "Correct"
                    RecallOutcome.INCORRECT -> "Incorrect"
                    RecallOutcome.OMITTED -> "Skipped"
                }
                Text(if (answer.assisted) "$label with assistance" else label)
                Text("Answer: ${answer.expected}")
                answer.submitted?.let { Text("You answered: $it") }
            }
        }
    }
}
