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
        if (day < effectiveDay || (lastQualifiedDay != null && day <= lastQualifiedDay) ||
            (dueDay != null && day < dueDay)) return counted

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

internal fun skillReviewQuestions(
    countries: List<Country>, skills: List<String>, limit: Int, random: Random, reference: PracticeReference = PracticeReference(),
    distinctSubjects: Boolean = false,
    recallChallenges: Set<String> = emptySet(),
    studied: StudiedFacts? = null,
): List<PracticeQuestion> {
    val byCode = countries.associateBy { it.code }
    val questions = skills.asSequence().distinct().mapNotNull { id ->
        if (id.startsWith("feature.")) {
            val featureId = id.removePrefix("feature.").substringBeforeLast('.')
            val feature = reference.features.firstOrNull { it.id == featureId } ?: return@mapNotNull null
            val mode = featureReviewMode(feature, id.substringAfterLast('.')) ?: return@mapNotNull null
            return@mapNotNull physicalQuestions(reference.features, PracticeConfig(mode, questionCount = 1),
                random, setOf(featureId), eligibleSkills = setOf(id), studied = studied).firstOrNull()
        }
        val target = byCode[id.substringAfter("country.").substringBefore('.')] ?: return@mapNotNull null
        val topic = id.substringAfterLast('.')
        val mode = when (topic) {
            "capital" -> if (id in recallChallenges) PracticeMode.CAPITAL_TO_COUNTRY else PracticeMode.CAPITAL_MATCH
            "capitalRecognition" -> PracticeMode.CAPITAL_TO_COUNTRY
            "capitalOnMap" -> PracticeMode.FIND_CAPITAL
            "capitalMatching" -> PracticeMode.MATCH_CAPITALS
            "location" -> PracticeMode.FIND_COUNTRY
            "name" -> PracticeMode.TYPE_ALL
            "mapIdentity" -> PracticeMode.NAME_HIGHLIGHT
            "clueIdentification" -> PracticeMode.MYSTERY
            "flag" -> if (id in recallChallenges) PracticeMode.TYPE_FLAG else PracticeMode.FLAG_TO_COUNTRY
            "flagOnMap" -> PracticeMode.FLAG_ON_MAP
            "silhouette" -> PracticeMode.SILHOUETTE
            "continent", "subregion" -> PracticeMode.IDENTIFY_REGION
            "neighbors" -> PracticeMode.NEIGHBOR
            "areaComparison" -> PracticeMode.AREA
            "populationComparison" -> PracticeMode.POPULATION
            "populationRanking" -> PracticeMode.RANK_POPULATION
            "areaRanking" -> PracticeMode.RANK_AREA
            "densityRanking" -> PracticeMode.RANK_DENSITY
            "population" -> PracticeMode.ESTIMATE_POPULATION
            else -> return@mapNotNull null
        }
        if (mode in referenceModes) {
            advancedQuestion(mode, target, countries, countries, reference, random, studied)?.copy(skillId = id)
        } else if (topic == "subregion") {
            val labels = countries.asSequence().map { it.subregion }.distinct().filter { it != target.subregion }.toList()
            val choices = (labels.shuffled(random).take(3) + target.subregion).shuffled(random)
                .map { PracticeChoice(it, it) }
            PracticeQuestion(mode, target, "What subregion is ${target.name} in?", choices,
                target.subregion, target.subregion, highlightedCode = target.code, skillId = id)
        } else {
            practiceQuestion(countries, PracticeConfig(mode), target, random).copy(skillId = id)
        }
    }.filter { studied?.allows(it) != false }
    if (!distinctSubjects) return questions.take(limit).toList()
    val deferred = mutableListOf<PracticeQuestion>()
    val subjects = mutableSetOf<String>()
    val distinct = questions.filter {
        subjects.add(it.subjectId).also { added -> if (!added && deferred.size < limit) deferred += it }
    }.take(limit).toList()
    return distinct + deferred.take(limit - distinct.size)
}

fun exposedSkills(introductions: List<String>, practiced: Set<String>): Set<String> = buildSet {
    practiced.mapTo(this, ::canonicalSkillId)
    introductions.map(::canonicalSkillId).forEach { id ->
        if (id.endsWith(".region")) {
            val prefix = id.removeSuffix("region")
            add(prefix + "continent")
            add(prefix + "subregion")
        } else add(id)
    }
}
