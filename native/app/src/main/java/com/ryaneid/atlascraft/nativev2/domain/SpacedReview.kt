package com.ryaneid.atlascraft.nativev2.domain

import java.util.TimeZone
import kotlin.random.Random

enum class RecallOutcome { CORRECT, INCORRECT, OMITTED }
enum class LearningStatus(val label: String) {
    UNSEEN("Unseen"), INTRODUCED("Introduced"), LEARNING("Learning"), FAMILIAR("Familiar"),
    MASTERED("Mastered"), NEEDS_REVIEW("Needs review"),
}

private val recallIntervals = listOf(1L, 3L, 7L, 14L, 30L, 60L, 90L)

data class RecallState(
    val correct: Int = 0,
    val incorrect: Int = 0,
    val streak: Int = 0,
    val intervalStep: Int = -1,
    val dueDay: Long? = null,
    val lastReviewDay: Long? = null,
    val lastQualifiedDay: Long? = null,
    val responseTotalMs: Long = 0,
) {
    val difficulty: Double get() = (incorrect + 1.0) / (correct + incorrect + 2.0)
    val intervalDays: Long? get() = recallIntervals.getOrNull(intervalStep)

    fun status(today: Long, introduced: Boolean): LearningStatus = when {
        dueDay != null && dueDay <= today -> LearningStatus.NEEDS_REVIEW
        intervalStep >= 4 -> LearningStatus.MASTERED
        intervalStep >= 2 -> LearningStatus.FAMILIAR
        correct + incorrect > 0 -> LearningStatus.LEARNING
        introduced -> LearningStatus.INTRODUCED
        else -> LearningStatus.UNSEEN
    }

    fun answer(outcome: RecallOutcome, day: Long, responseMs: Long, assisted: Boolean = false): RecallState {
        if (outcome == RecallOutcome.OMITTED || assisted) return this
        val effectiveDay = maxOf(day, lastReviewDay ?: day)
        val timed = copy(lastReviewDay = effectiveDay, responseTotalMs = responseTotalMs + responseMs.coerceAtLeast(0L))
        if (outcome == RecallOutcome.INCORRECT) {
            val nextStep = (intervalStep - 2).coerceAtLeast(if (intervalStep < 0) -1 else 0)
            val shortDelay = (recallIntervals.getOrNull(nextStep) ?: 1L).coerceAtMost(3L)
            return timed.copy(incorrect = incorrect + 1, streak = 0, intervalStep = nextStep, dueDay = effectiveDay + shortDelay)
        }
        val counted = timed.copy(correct = correct + 1, streak = streak + 1)
        if (lastQualifiedDay != null &&
            (day < effectiveDay || day <= lastQualifiedDay || (dueDay != null && day < dueDay))
        ) return counted

        val nextStep = (intervalStep + 1).coerceAtMost(recallIntervals.lastIndex)
        return counted.copy(intervalStep = nextStep, lastQualifiedDay = effectiveDay, dueDay = effectiveDay + recallIntervals[nextStep])
    }
}

fun localReviewDay(instantMs: Long, zone: TimeZone = TimeZone.getDefault()): Long =
    Math.floorDiv(instantMs + zone.getOffset(instantMs), 86_400_000L)

fun prioritizeReview(
    skills: Set<String>,
    progress: Map<String, RecallState>,
    today: Long,
): List<String> = skills.sortedWith(
    compareBy<String> { id -> progress[id]?.dueDay?.let { it > today } ?: true }
        .thenBy { id -> progress[id]?.dueDay?.takeIf { it <= today } ?: Long.MAX_VALUE }
        .thenByDescending { id -> progress[id]?.difficulty ?: RecallState().difficulty }
        .thenBy { id -> progress[id]?.lastReviewDay ?: Long.MIN_VALUE }
        .thenBy { it },
)

fun skillReviewQuestions(
    countries: List<Country>, skills: List<String>, limit: Int, random: Random, reference: PracticeReference = PracticeReference(),
): List<PracticeQuestion> {
    val byCode = countries.associateBy { it.code }
    return skills.asSequence().mapNotNull { id ->
        if (id.startsWith("feature.")) return@mapNotNull physicalQuestions(reference.features,
            PracticeConfig(PracticeMode.IDENTIFY_FEATURE, questionCount = 1), random,
            setOf(id.removePrefix("feature.").substringBeforeLast('.'))).firstOrNull()
        val target = byCode[id.substringAfter("country.").substringBefore('.')] ?: return@mapNotNull null
        val topic = id.substringAfterLast('.')
        val mode = when (topic) {
            "capital" -> PracticeMode.CAPITAL_MATCH
            "location" -> PracticeMode.FIND_COUNTRY
            "flag" -> PracticeMode.FLAG_TO_COUNTRY
            "name" -> PracticeMode.TYPE_HIGHLIGHT
            "continent", "subregion" -> PracticeMode.IDENTIFY_REGION
            "neighbors" -> PracticeMode.NEIGHBOR
            "area" -> PracticeMode.AREA
            "population" -> PracticeMode.ESTIMATE_POPULATION
            else -> return@mapNotNull null
        }
        if (mode in referenceModes) {
            advancedQuestion(mode, target, countries, countries, reference, random)
        } else if (topic == "subregion") {
            val labels = countries.asSequence().map { it.subregion }.distinct().filter { it != target.subregion }.toList()
            val choices = (labels.shuffled(random).take(3) + target.subregion).shuffled(random)
                .map { PracticeChoice(it, it) }
            PracticeQuestion(mode, target, "What subregion is ${target.name} in?", choices,
                target.subregion, target.subregion, highlightedCode = target.code, skillId = id)
        } else {
            practiceQuestion(countries, PracticeConfig(mode), target, random).copy(skillId = id)
        }
    }.take(limit).toList()
}

fun exposedSkills(introductions: List<String>, practiced: Set<String>): Set<String> = buildSet {
    addAll(practiced)
    introductions.forEach { id ->
        if (id.endsWith(".region")) {
            val prefix = id.removeSuffix("region")
            add(prefix + "continent")
            add(prefix + "subregion")
        } else add(id)
    }
}
