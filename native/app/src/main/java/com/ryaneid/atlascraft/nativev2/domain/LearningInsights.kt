package com.ryaneid.atlascraft.nativev2.domain

data class StudyEvidence(
    val skillId: String, val localDay: Long, val answeredAt: Long, val outcome: RecallOutcome,
    val expected: String, val submitted: String?, val questionMode: String?, val prompt: String?,
) {
    val independentRecall: Boolean get() = questionMode in setOf(
        "FIND_COUNTRY", "TYPE_FLAG", "TYPE_HIGHLIGHT", "TYPE_ALL", "TYPE_ALL_CAPITALS",
    )
    val code: String? get() = skillId.takeIf { it.startsWith("country.") }
        ?.substringAfter("country.")?.substringBefore('.')
}

internal enum class MasteryLevel(val label: String) {
    UNSEEN("Unseen"), WEAK("Weak"), LEARNING("Learning"), FAMILIAR("Familiar"), MASTERED("Mastered"),
}

internal val coreSkills = listOf("location", "flag", "capital")

internal fun masteryLevel(state: RecallState?, introduced: Boolean, hasRecall: Boolean, today: Long): MasteryLevel {
    if (state == null) return if (introduced) MasteryLevel.LEARNING else MasteryLevel.UNSEEN
    if (state.incorrect > 0 && (state.streak == 0 || state.difficulty >= 0.5)) return MasteryLevel.WEAK
    return when (state.status(today, introduced)) {
        LearningStatus.UNSEEN -> MasteryLevel.UNSEEN
        LearningStatus.NEEDS_REVIEW -> if (state.correct == 0) MasteryLevel.WEAK else MasteryLevel.LEARNING
        LearningStatus.MASTERED -> if (hasRecall) MasteryLevel.MASTERED else MasteryLevel.LEARNING
        LearningStatus.FAMILIAR -> if (hasRecall) MasteryLevel.FAMILIAR else MasteryLevel.LEARNING
        else -> MasteryLevel.LEARNING
    }
}

internal data class MistakeGroup(val last: StudyEvidence, val count: Int, val recovered: Boolean)

internal fun mistakes(evidence: List<StudyEvidence>): List<MistakeGroup> = evidence
    .groupBy { canonicalSkillId(it.skillId) }
    .values.mapNotNull { history ->
        val wrong = history.filter { it.outcome == RecallOutcome.INCORRECT }
        val last = wrong.maxByOrNull { it.answeredAt } ?: return@mapNotNull null
        val recovered = history.asSequence().filter {
            it.independentRecall && it.outcome == RecallOutcome.CORRECT && it.localDay > last.localDay &&
                it.answeredAt > last.answeredAt
        }.map { it.localDay }.distinct().take(2).count() == 2
        MistakeGroup(last, wrong.size, recovered)
    }.sortedWith(compareBy<MistakeGroup> { it.recovered }.thenByDescending { it.last.answeredAt })

internal data class Confusion(val first: String, val second: String, val category: String, val count: Int)

internal fun confusions(countries: List<Country>, evidence: List<StudyEvidence>): List<Confusion> {
    val capitalIndex = buildMap<String, MutableSet<String>> {
        countries.forEach { c ->
            (listOf(c.capital) + c.alternateCapitals).forEach { getOrPut(normalize(it), ::mutableSetOf).add(c.code) }
        }
    }
    val wrong = evidence.mapNotNull { item ->
        val id = item.code ?: return@mapNotNull null
        val submitted = item.submitted ?: return@mapNotNull null
        if (item.outcome != RecallOutcome.INCORRECT) return@mapNotNull null
        val other = when (item.questionMode) {
            "CAPITAL_MATCH", "TYPE_ALL_CAPITALS", "MATCH_CAPITALS" -> capitalIndex[normalize(submitted)]?.singleOrNull()
            "FIND_COUNTRY", "TYPE_HIGHLIGHT", "FLAG_TO_COUNTRY", "TYPE_FLAG", "COUNTRY_TO_FLAG",
            "CAPITAL_TO_COUNTRY", "NAME_HIGHLIGHT", "FIND_CAPITAL", "FLAG_ON_MAP" -> resolveCountryName(submitted, countries)?.code
            else -> null
        }
        if (other == null || other == id) return@mapNotNull null
        val pair = listOf(id, other).sorted()
        Triple(pair[0], pair[1], item.skillId.substringAfterLast('.'))
    }
    return wrong.groupingBy { it }.eachCount().map { (key, count) -> Confusion(key.first,key.second,key.third,count) }
        .sortedWith(compareByDescending<Confusion> { it.count }.thenBy { it.first }.thenBy { it.second })
}

internal data class DelayedRecall(val horizon: Int, val correct: Int, val total: Int, val firstDay: Long?, val lastDay: Long?)

internal fun delayedRecall(evidence: List<StudyEvidence>, horizon: Int, sinceDay: Long): DelayedRecall {
    val allowance = (horizon / 5).coerceIn(2, 14)
    val observations = evidence.asSequence().filter { it.independentRecall && it.outcome != RecallOutcome.OMITTED }
        .groupBy { canonicalSkillId(it.skillId) }.values.mapNotNull { history ->
            val chronological = history.sortedWith(compareBy<StudyEvidence> { it.localDay }.thenBy { it.answeredAt })
                .distinctBy { it.localDay }
            var reference: Long? = null
            for (entry in chronological) {
                val anchor = reference
                val gap = if (anchor != null) entry.localDay - anchor else null
                if (gap != null && gap in horizon.toLong()..(horizon + allowance).toLong() &&
                    entry.localDay >= sinceDay) return@mapNotNull entry
                // A newer successful recall is the actual preceding learning event.
                if (entry.outcome == RecallOutcome.CORRECT) reference = entry.localDay
            }
            null
        }
    return DelayedRecall(horizon, observations.count { it.outcome == RecallOutcome.CORRECT },
        observations.size, observations.minOfOrNull { it.localDay }, observations.maxOfOrNull { it.localDay })
}

internal fun weaknessOrder(
    groups: List<MistakeGroup>, pairs: List<Confusion>, states: Map<String, RecallState>, today: Long,
): List<String> {
    val confusionWeight = pairs.flatMap { listOf(it.first to it.count, it.second to it.count) }
        .groupBy({ it.first }, { it.second }).mapValues { (_, values) -> values.sum() }
    return groups.filterNot { it.recovered }
        .sortedWith(compareByDescending<MistakeGroup> { (states[canonicalSkillId(it.last.skillId)]?.dueDay ?: Long.MAX_VALUE) <= today }
            .thenByDescending { (confusionWeight[it.last.code] ?: 0) + it.count }
            .thenByDescending { it.last.answeredAt }.thenBy { it.last.skillId })
        .map { canonicalSkillId(it.last.skillId) }.distinct()
}
