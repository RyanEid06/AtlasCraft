package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.MasteryLevel
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeDifficulty
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import com.ryaneid.atlascraft.nativev2.domain.StudyEvidence
import com.ryaneid.atlascraft.nativev2.domain.confusions
import com.ryaneid.atlascraft.nativev2.domain.coreSkills
import com.ryaneid.atlascraft.nativev2.domain.delayedRecall
import com.ryaneid.atlascraft.nativev2.domain.masteryLevel
import com.ryaneid.atlascraft.nativev2.domain.mistakes
import com.ryaneid.atlascraft.nativev2.domain.normalize
import java.text.DateFormat
import java.util.Date
import java.util.TimeZone

private val forest = Color(0xFFE6F4E8)
private val amber = Color(0xFFFFF1D8)
private val purple = Color(0xFFF1EAF8)
private val teal = Color(0xFFE2F3F4)
private val masteryColors = listOf(Color(0xFFE5E9E8), Color(0xFFF6DE9E), Color(0xFFD9C2ED),
    Color(0xFF8ACCCA), Color(0xFF2B9068))

// A study grouping, not another continent. World counts always use distinct catalog IDs.
private val middleEast = setOf("BH","CY","EG","IR","IQ","IL","JO","KW","LB","OM","PS","QA","SA","SY","TR","AE","YE")
internal enum class StudyPage(val label: String) {
    MAP("Mastery map"), NOTEBOOK("Mistake notebook"), PATHS("Learning paths"), RETENTION("Retention"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LearningStudio(
    page: StudyPage, countries: List<Country>, evidence: List<StudyEvidence>?, progress: Map<String, RecallState>,
    exposed: Set<String>, today: Long, map: MapContent, canStart: Boolean,
    back: () -> Unit, switch: (StudyPage) -> Unit, loadMap: () -> Unit,
    atlas: (String?) -> Unit, feature: (String) -> Unit, start: (PracticeConfig) -> Unit,
    review: (Set<String>, String?, Boolean, Int, PracticeDifficulty, Boolean) -> Unit,
) {
    var region by rememberSaveable(page) { mutableStateOf("World") }
    var layer by rememberSaveable(page) { mutableStateOf("Overall") }
    var search by rememberSaveable(page) { mutableStateOf("") }
    var outcome by rememberSaveable(page) { mutableStateOf("Unresolved") }
    var period by rememberSaveable(page) { mutableStateOf("Any time") }
    var ordering by rememberSaveable(page) { mutableStateOf("Newest") }
    var selected by rememberSaveable(page, region) { mutableStateOf<String?>(null) }
    var difficulty by rememberSaveable(page) { mutableStateOf(PracticeDifficulty.STANDARD) }
    var length by rememberSaveable(page) { mutableStateOf(8) }
    val world = remember(countries) { countries.mapTo(mutableSetOf()) { it.code } }
    val regions = remember(countries) { listOf("World") + countries.map { it.continent }.distinct().sorted() + "Middle East" }
    val visible = remember(countries, region) {
        when (region) {
            "World" -> countries
            "Middle East" -> countries.filter { it.code in middleEast }
            else -> countries.filter { it.continent == region }
        }
    }
    val codes = remember(visible) { visible.mapTo(mutableSetOf()) { it.code } }
    val countryByCode = remember(countries) { countries.associateBy { it.code } }
    val levelIds = remember(evidence) { evidence.orEmpty().asSequence().filter { it.independentRecall && it.outcome == RecallOutcome.CORRECT }
        .map { it.skillId }.toSet() }
    val levels = remember(visible, progress, exposed, levelIds, today) {
        visible.associate { country -> country.code to coreSkills.associateWith { skill ->
            val id = "country.${country.code}.$skill"
            masteryLevel(progress[id], id in exposed, id in levelIds, today)
        } }
    }
    val selectedSkill = layer.lowercase()
    val filteredEvidence = remember(evidence, codes, world, selectedSkill) {
        evidence.orEmpty().filter { (it.code in codes || codes == world && it.code == null) &&
            (selectedSkill == "overall" || it.skillId.endsWith(".$selectedSkill")) }
    }
    val records = remember(filteredEvidence, page) { if (page == StudyPage.NOTEBOOK) mistakes(filteredEvidence) else emptyList() }
    val pairs = remember(countries, filteredEvidence, page) { if (page == StudyPage.NOTEBOOK) confusions(countries, filteredEvidence).filter { it.count >= 2 }.take(4) else emptyList() }
    val format = remember { DateFormat.getDateInstance(DateFormat.MEDIUM).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    fun day(number: Long?) = number?.let { format.format(Date(it * 86_400_000L)) } ?: "No date"
    val mapScope = if (region in listOf("World", "Middle East")) "" else "c:$region"
    LaunchedEffect(page) { if (page == StudyPage.MAP) loadMap() }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            TextButton(onClick = back) { Text("Back") }
            Text(page.label, style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudyPage.entries.forEach { option ->
                    FilterChip(page == option, { if (page != option) switch(option) }, label = { Text(option.label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudyChoice(region, regions) { region = it }
                if (page != StudyPage.PATHS) StudyChoice(layer, listOf("Overall", "Location", "Flag", "Capital")) { layer = it }
            }
            if (region == "Middle East") Text("Study grouping across Asia, Europe and Africa; not a continent.",
                style = MaterialTheme.typography.bodySmall)
        }
        when (page) {
            StudyPage.MAP -> {
                val mappedLevels = levels.mapValues { (_, values) -> values[selectedSkill] ?: values.values.minOrNull() ?: MasteryLevel.UNSEEN }
                item {
                    StudioCard(forest, "Your geography footprint") {
                        Text("Overall uses your lowest of the three core skills. Familiar and Mastered need observed recall. Due skills move back to Learning.")
                        Text(MasteryLevel.entries.joinToString("  •  ") { "${it.label}: ${mappedLevels.count { (_, value) -> value == it }}" })
                        Text(if (region == "Oceania") "Pacific projection • ${codes.size} countries" else "World projection • ${codes.size} countries")
                    }
                }
                item {
                    val geometry = map.geometry
                    if (geometry == null) {
                        Text(if (map.failed) "Map unavailable." else "Opening map…")
                        if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
                    } else MasteryCanvas(geometry, mapScope, codes, mappedLevels.mapValues { masteryColors[it.value.ordinal] }, selected) { selected = it }
                }
                item {
                    val person = countryByCode[selected]
                    StudioCard(teal, person?.name ?: "Explore a country") {
                        if (person != null) {
                            coreSkills.forEach { skill ->
                                val id = "country.${person.code}.$skill"
                                val state = progress[id]
                                Text("${skill.replaceFirstChar(Char::uppercase)}: ${levels[person.code]?.get(skill)?.label ?: "Unseen"}" +
                                    (state?.dueDay?.let { " • review ${day(it)}" } ?: "") +
                                    (state?.lastReviewDay?.let { " • last answered ${day(it)}" } ?: ""))
                            }
                            FlowRow {
                                TextButton(onClick = { atlas(person.code) }) { Text("View in Atlas") }
                                TextButton(enabled = canStart, onClick = { review(setOf(person.code), "country.${person.code}.${selectedSkill.takeIf { it in coreSkills } ?: "location"}", false, 1, difficulty, false) }) { Text("Practice this skill") }
                            }
                        } else {
                            Text("Tap the map or search below. No color is needed to read a status.")
                            if (levelIds.isEmpty()) TextButton(enabled = canStart,
                                onClick = { start(PracticeConfig(PracticeMode.FIND_COUNTRY, countryCodes = codes, questionCount = 5)) }) { Text("Try five map questions") }
                        }
                    }
                    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Find a country") }, singleLine = true)
                }
                items(visible.filter { it.matches(search) }.sortedBy { it.name }, key = { it.code }) { country ->
                    TextButton(onClick = { selected = country.code }) { Text("${country.name} • ${mappedLevels[country.code]?.label ?: "Unseen"}") }
                }
            }
            StudyPage.NOTEBOOK -> {


                item {
                    StudioCard(amber, "A second look") {
                        Text(if (evidence == null) "Reading local practice history…"
                            else "${records.count { !it.recovered }} to revisit • ${records.count { it.recovered }} recovered")
                        Text("Drills prioritize overdue skills and repeated mistakes. Skips and assisted answers are excluded.")
                        if (records.any { !it.recovered }) TextButton(enabled = canStart,
                            onClick = { review(codes, null, true, length, difficulty, false) }) { Text("Practice my weaknesses") }
                        else TextButton(enabled = canStart, onClick = { start(PracticeConfig(PracticeMode.FIND_COUNTRY, countryCodes = codes, questionCount = 5)) }) {
                            Text("Try a short map round")
                        }
                        FlowRow {
                            StudyChoice("$length questions", listOf("5 questions", "8 questions", "12 questions")) { length = it.substringBefore(' ').toInt() }
                            StudyChoice(difficulty.label, PracticeDifficulty.entries.map { it.label }) { label ->
                                difficulty = PracticeDifficulty.entries.first { it.label == label }
                            }
                        }
                    }
                }
                if (pairs.isNotEmpty()) item {
                    StudioCard(purple, "Commonly mixed up") {
                        for (pair in pairs) {
                            val a = countryByCode[pair.first] ?: continue
                            val b = countryByCode[pair.second] ?: continue
                            Text("${a.name} and ${b.name} • ${pair.count} recorded mix-ups")
                            Text("${a.capital} (${a.subregion}) / ${b.capital} (${b.subregion})")
                            TextButton(enabled = canStart, onClick = { review(setOf(a.code,b.code), null, false, 2, difficulty, true) }) { Text("Contrast these countries") }
                        }
                    }
                }
                item {
                    FlowRow {
                        StudyChoice(outcome, listOf("Unresolved", "Recovered", "All mistakes")) { outcome = it }
                        StudyChoice(period, listOf("Any time", "Last 7 days", "Last 30 days")) { period = it }
                        StudyChoice(ordering, listOf("Newest", "Most frequent")) { ordering = it }
                    }
                    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Search mistakes") }, singleLine = true)
                }
                val days = when (period) { "Last 7 days" -> 7; "Last 30 days" -> 30; else -> Int.MAX_VALUE }
                val matches = records.filter {
                    (outcome == "All mistakes" || (outcome == "Recovered") == it.recovered) &&
                        (days == Int.MAX_VALUE || it.last.localDay >= today - days + 1) &&
                        listOfNotNull(it.last.expected, it.last.prompt, it.last.submitted, countryByCode[it.last.code]?.name)
                            .any { value -> normalize(value).contains(normalize(search)) }
                }.let { if (ordering == "Most frequent") it.sortedByDescending { item -> item.count } else it }
                if (matches.isEmpty()) item { StudioCard(teal, "Nothing to revisit here") { Text("Try another filter, or come back after your next round.") } }
                items(matches, key = { it.last.skillId }) { group ->
                    val entry = group.last
                    val country = countryByCode[entry.code]
                    StudioCard(if (group.recovered) forest else amber, country?.name ?: entry.expected) {
                        Text("${entry.skillId.substringAfterLast('.')} • ${group.count} misses • ${day(entry.localDay)}")
                        entry.prompt?.let { Text(it) }
                        Text("Your answer: ${entry.submitted ?: "Not recorded"}")
                        Text("Expected: ${entry.expected}")
                        if (entry.skillId.endsWith(".capital") && !country?.alternateCapitals.isNullOrEmpty()) {
                            Text("Other capitals: ${country?.alternateCapitals.orEmpty().joinToString()}")
                        }
                        Text(if (group.recovered) "Recovered on two later independent-recall days." else "Ready to revisit.")
                        FlowRow {
                            TextButton(enabled = canStart, onClick = { review(codes, entry.skillId, false, 1, difficulty, false) }) { Text("Practice this") }
                            if (country != null) TextButton(onClick = { atlas(country.code) }) { Text("View in Atlas") }
                            else if (entry.skillId.startsWith("feature.")) TextButton(onClick = {
                                feature(entry.skillId.removePrefix("feature.").substringBeforeLast('.'))
                            }) { Text("View feature in Atlas") }
                        }
                    }
                }
            }
            StudyPage.PATHS -> {
                val routeSteps = listOf("Orient in Atlas", "Find countries", "Recall flags", "Recall capitals", "Mix the skills", "Consolidate", "Mastery check")
                val stageMode = listOf(PracticeMode.FIND_COUNTRY, PracticeMode.FIND_COUNTRY, PracticeMode.TYPE_FLAG,
                    PracticeMode.TYPE_ALL_CAPITALS, PracticeMode.MIXED_EXAM, PracticeMode.FIND_COUNTRY, PracticeMode.MIXED_EXAM)
                val mastered = levels.count { (_, values) -> values.values.all { it == MasteryLevel.MASTERED } }
                val next = visible.firstOrNull { country -> levels[country.code]?.values?.any { it != MasteryLevel.MASTERED } == true }
                item {
                    StudioCard(teal, "$region journey") {
                        Text("$mastered of ${codes.size} countries currently mastered across all three core skills.")
                        LinearProgressIndicator(progress = { if (codes.isEmpty()) 0f else mastered.toFloat() / codes.size }, modifier = Modifier.fillMaxWidth())
                        if (next != null) Text("Next country to build on: ${next.name}")
                        Text("Mastery advances on demonstrated recall, not XP or by opening a step. You can practice any step.")
                    }
                }
                items(routeSteps.size) { index ->
                    StudioCard(if (index % 2 == 0) forest else purple, "${index + 1}. ${routeSteps[index]}") {
                        if (index == 0) TextButton(onClick = { atlas(next?.code) }) { Text("Explore in Atlas") }
                        else {
                            val practiceCodes = if (index <= 3) visible.filter {
                                val axis = coreSkills[index - 1]
                                levels[it.code]?.get(axis) != MasteryLevel.MASTERED
                            }.map { it.code }.toSet() else codes
                            val target = practiceCodes.ifEmpty { codes }
                            val stepCount = if (index == 3) 8 else 10
                            Text(if (practiceCodes.isEmpty()) "All countries meet this skill’s milestone. Revisit anytime."
                                else "${target.size} countries are eligible. A short round fits this step.")
                            TextButton(enabled = canStart && target.isNotEmpty(), onClick = {
                                val mixed = if (stageMode[index] == PracticeMode.MIXED_EXAM)
                                    setOf(PracticeMode.FIND_COUNTRY, PracticeMode.TYPE_FLAG, PracticeMode.CAPITAL_MATCH) else emptySet()
                                start(PracticeConfig(stageMode[index], countryCodes = target.take(stepCount).toSet(),
                                    questionCount = stepCount, additionalModes = mixed,
                                    difficulty = if (index == 6) PracticeDifficulty.ADVANCED else PracticeDifficulty.STANDARD))
                            }) { Text("Practice this step") }
                        }
                    }
                }
            }
            StudyPage.RETENTION -> {
                item {
                    StudioCard(purple, "What stayed with you") {
                        Text("Each result uses the first eligible unassisted recall for a skill near the interval, after a previous correct recall. Same-day retries, skips, hints and recognition choices don’t count.")
                        val workload = progress.count { (id, state) ->
                            id.startsWith("country.") && id.substringAfter('.').substringBefore('.') in codes &&
                                (selectedSkill == "overall" || id.endsWith(".$selectedSkill")) && (state.dueDay ?: Long.MAX_VALUE) <= today
                        }
                        Text("$workload country skills due for review • checked over the latest 12 months")
                    }
                }
                items(listOf(7,30,90)) { horizon ->
                    val stats = remember(filteredEvidence, horizon, today) { delayedRecall(filteredEvidence,horizon,today-364) }
                    StudioCard(if (horizon == 7) teal else if (horizon == 30) forest else amber, "$horizon-day recall") {
                        if (stats.total < 3) Text("Not enough data")
                        else {
                            val ratio = stats.correct.toFloat()/stats.total
                            Text("${(100 * ratio).toInt()}% • ${stats.correct} of ${stats.total} skills recalled")
                            LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                            Text("${day(stats.firstDay)} to ${day(stats.lastDay)}")
                        }
                        Text("${stats.total} eligible observations • at least 3 needed")
                    }
                }
            }
        }
        item { Text("Learning evidence is stored on this device.", Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun StudyChoice(current: String, options: List<String>, choose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        TextButton(onClick = { open = true }) { Text(current) }
        DropdownMenu(open, { open = false }) {
            options.forEach { label -> DropdownMenuItem(text = { Text(label) }, onClick = { choose(label); open = false }) }
        }
    }
}

@Composable
private fun StudioCard(tint: Color, title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = tint)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
