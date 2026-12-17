package com.ryaneid.atlascraft.nativev2.domain

import java.util.TimeZone
import kotlin.random.Random

enum class DailyKind(val title: String, val mode: PracticeMode) {
    LESSON("Daily challenge", PracticeMode.DAILY_LESSON),
    PUZZLE("Daily puzzle", PracticeMode.DAILY_PUZZLE),
    EXTRAS("Practice challenges", PracticeMode.DAILY_EXTRAS),
}

val dailyGoals = listOf(1, 3, 5, 10)

enum class DailyFocus(val label: String) {
    COUNTRIES("Countries"), FLAGS("Flags"), CAPITALS("Capitals"), RECORDS("Population"),
    RIVERS("Major rivers"), MOUNTAINS("Mountain peaks"), PHYSICAL("Physical geography"),
    WONDERS("Wonders"), MIXED("Mixed"),
}

data class ActivityTime(val day: Long, val zone: String, val instant: Long) {
    companion object {
        fun now(): ActivityTime {
            val instant = System.currentTimeMillis()
            val zone = TimeZone.getDefault()
            return ActivityTime(localReviewDay(instant, zone), zone.id, instant)
        }
    }
}

val countryLessonSkills = listOf("location", "flag", "capital")

data class DailyContent(
    val introductions: List<Country>,
    val questions: List<PracticeQuestion>,
    val newSkills: Set<String> = emptySet(),
    val featureIntroductions: List<GeographyFeature> = emptyList(),
)

fun dailyContent(
    kind: DailyKind, day: Long, goal: Int, countries: List<Country>,
    learned: Set<String>, progress: Map<String, RecallState>,
    reference: PracticeReference = PracticeReference(),
    previousSkills: Set<String> = emptySet(),
    focus: DailyFocus = DailyFocus.COUNTRIES,
): DailyContent {
    val random = Random(day xor (kind.ordinal.toLong() shl 32))
    val priorities = prioritizeReview(learned, progress, day)
    if (kind == DailyKind.PUZZLE) {
        val all = countries.distinctBy { it.code }.sortedBy { it.code }
        val preferred = all.filter { "country.${it.code}.location" in learned }
        val pool = preferred
        val nonRepeating = pool.filterNot { "country.${it.code}.location" in previousSkills }.ifEmpty { pool }
        val target = nonRepeating.randomOrNull(random)
        val question = target?.let {
            practiceQuestion(all, PracticeConfig(PracticeMode.FIND_COUNTRY), it, random).copy(guessLimit = 5)
        }
        return DailyContent(emptyList(), listOfNotNull(question))
    }
    if (kind == DailyKind.EXTRAS) {
        return DailyContent(emptyList(), dailyPracticeChallenges(day, countries, learned, progress, reference, previousSkills))
    }
    if (focus != DailyFocus.COUNTRIES) {
        val countryTopic = when (focus) {
            DailyFocus.FLAGS -> "flag"
            DailyFocus.CAPITALS -> "capital"
            DailyFocus.RECORDS -> "population"
            DailyFocus.MIXED -> null
            else -> ""
        }
        val countryCandidates = countries.distinctBy { it.code }.flatMap { country ->
            val topics = if (countryTopic == null) countryLessonSkills else listOf(countryTopic)
            topics.filter { it.isNotEmpty() && (it != "population" || reference.statistics[country.code]?.population != null) }
                .map { "country.${country.code}.$it" }
        }
        val featureCandidates = reference.features.mapNotNull { feature ->
            val topic = when (feature.category) {
                "Rivers" -> "length".takeIf { feature.lengthKm != null && focus in setOf(DailyFocus.RIVERS, DailyFocus.PHYSICAL, DailyFocus.MIXED) }
                "Mountain peaks" -> "elevation".takeIf {
                    (feature.elevationM ?: 0) >= 6_000 && focus in setOf(DailyFocus.MOUNTAINS, DailyFocus.PHYSICAL, DailyFocus.MIXED)
                }
                "Lakes and reservoirs" -> "mappedArea".takeIf {
                    (feature.mappedAreaKm2 ?: 0.0) >= 1_000 && focus in setOf(DailyFocus.PHYSICAL, DailyFocus.MIXED)
                }
                "Wonders" -> "place".takeIf { focus in setOf(DailyFocus.WONDERS, DailyFocus.MIXED) }
                else -> null
            }
            topic?.let { "feature.${feature.id}.$it" }
        }
        val focused = (countryCandidates + featureCandidates).toSet()
        val unseenCountries = countryCandidates.filterNot(learned::contains).shuffled(random)
        val unseenFeatures = featureCandidates.filterNot(learned::contains).shuffled(random)
        val unseen = if (focus == DailyFocus.MIXED) buildList {
            repeat(maxOf(unseenCountries.size, unseenFeatures.size)) { index ->
                unseenCountries.getOrNull(index)?.let(::add)
                unseenFeatures.getOrNull(index)?.let(::add)
            }
        } else unseenCountries + unseenFeatures
        val newQuestions = skillReviewQuestions(countries, unseen, goal, random, reference, distinctSubjects = true)
        val new = newQuestions.mapTo(mutableSetOf()) { it.skillId }
        val countryItems = newQuestions.mapNotNull { it.target }.distinctBy { it.code }
        val byId = reference.features.associateBy { it.id }
        val featureItems = newQuestions.mapNotNull { byId[it.subjectId] }.distinctBy { it.id }
        val review = skillReviewQuestions(countries, priorities.filter { it in focused }, goal - newQuestions.size,
            random, reference, distinctSubjects = true)
        return DailyContent(countryItems, newQuestions + review, new, featureItems)
    }
    val candidates = countries.distinctBy { it.code }.map { country ->
        country to countryLessonSkills.map { "country.${country.code}.$it" }.filterNot(learned::contains)
    }.filter { (_, missing) -> missing.isNotEmpty() }
        .shuffled(random).sortedBy { (_, missing) -> missing.size }.take(goal)
    val introductions = candidates.map { it.first }
    val introducedSkills = candidates.flatMap { it.second }
    val review = skillReviewQuestions(countries, priorities, goal - introductions.size, random, reference, distinctSubjects = true)
    val recall = skillReviewQuestions(countries, introducedSkills, introducedSkills.size, random)
    return DailyContent(introductions, recall + review, introducedSkills.toSet())
}

fun dailyPracticeChallenges(
    day: Long, countries: List<Country>, learned: Set<String>, progress: Map<String, RecallState>,
    reference: PracticeReference = PracticeReference(), previousSkills: Set<String> = emptySet(),
): List<PracticeQuestion> {
    val random = Random(day xor 0x41544C4153L)
    val eligible = prioritizeReview(learned, progress, day).filter { it.substringAfterLast('.') in setOf(
        "capital", "flag", "location", "continent", "subregion", "silhouette", "identity",
        "place", "population", "elevation", "length", "mappedArea",
    ) }
    val (due, other) = eligible.partition { progress[it]?.dueDay?.let { date -> date <= day } == true }
    val recall = eligible.filterTo(mutableSetOf()) { (progress[it]?.intervalStep ?: -1) >= 2 }
    val urgent = skillReviewQuestions(countries, due, 3, random, reference, distinctSubjects = true, recallChallenges = recall, studied = StudiedFacts(learned))
    fun subject(id: String) = id.substringBeforeLast('.').substringAfter('.')
    val usedSubjects = urgent.mapTo(mutableSetOf()) { it.subjectId }
    val preferred = other.shuffled(random).sortedWith(
        compareBy<String> { it in previousSkills }
            .thenBy { progress[it]?.lastReviewDay ?: Long.MIN_VALUE }
            .thenByDescending { progress[it]?.difficulty ?: 0.5 },
    )
    val varied = skillReviewQuestions(countries, preferred.filterNot { subject(it) in usedSubjects },
        3 - urgent.size, random, reference, distinctSubjects = true, recallChallenges = recall, studied = StudiedFacts(learned))
    val selected = urgent + varied
    val usedSkills = selected.mapTo(mutableSetOf()) { it.skillId }
    return selected + skillReviewQuestions(countries, (due + preferred).filterNot { it in usedSkills },
        3 - selected.size, random, reference, distinctSubjects = false, recallChallenges = recall, studied = StudiedFacts(learned))
}

enum class MapPuzzlePick { IGNORED, TRY_AGAIN, SOLVED, FAILED }

fun classifyMapPuzzlePick(wrong: List<String>, countryCode: String, correct: Boolean, limit: Int): MapPuzzlePick = when {
    countryCode.isBlank() || countryCode in wrong || wrong.size >= limit -> MapPuzzlePick.IGNORED
    correct -> MapPuzzlePick.SOLVED
    wrong.size + 1 >= limit -> MapPuzzlePick.FAILED
    else -> MapPuzzlePick.TRY_AGAIN
}

data class Streak(val current: Int, val longest: Int)

fun activityStreak(dates: Collection<Long>, today: Long): Streak {
    val days = dates.distinct().filter { it <= today }.sorted()
    var length = 0
    var longest = 0
    var previous: Long? = null
    for (day in days) {
        length = if (previous == day - 1) length + 1 else 1
        longest = maxOf(length, longest)
        previous = day
    }
    return Streak(if (previous == today || previous == today - 1) length else 0, longest)
}
