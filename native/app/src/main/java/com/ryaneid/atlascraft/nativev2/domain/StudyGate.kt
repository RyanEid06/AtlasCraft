package com.ryaneid.atlascraft.nativev2.domain

/** Only facts used to solve the question are prerequisites, not decoys. */
internal fun studyFact(id: String): String {
    val canonical = canonicalSkillId(id)
    val attribute = canonical.substringAfterLast('.')
    val fact = when (attribute) {
        "capitalRecognition", "capitalOnMap", "capitalMatching" -> "capital"
        "flagOnMap" -> "flag"
        "mapIdentity", "silhouette" -> "location"
        "populationComparison", "populationRanking" -> "population"
        "areaComparison", "areaRanking" -> "area"
        "densityRanking" -> "density"
        "elevationComparison", "elevationRanking" -> "elevation"
        "lengthRanking" -> "length"
        else -> attribute
    }
    return canonical.substringBeforeLast('.') + "." + fact
}

/** Canonical prerequisites used for gating and teaching. Null denotes a damaged question. */
internal fun requiredFacts(q: PracticeQuestion): Set<String>? {
    if (q.mode == PracticeMode.MYSTERY) {
        val code = q.target?.code ?: return null
        return setOf("country.$code.continent", "country.$code.subregion", "country.$code.capital")
    }
    return buildSet {
        add(studyFact(q.skillId))
        val attribute = studyFact(q.skillId).substringAfterLast('.')
        when (q.mode) {
            PracticeMode.FIND_CAPITAL, PracticeMode.FLAG_ON_MAP -> add("country.${q.subjectId}.location")
            PracticeMode.HIGHER_LOWER -> add("country.${q.studyPeerCode ?: return null}.population")
            PracticeMode.POPULATION, PracticeMode.AREA, PracticeMode.RANK_POPULATION,
            PracticeMode.RANK_AREA, PracticeMode.RANK_DENSITY, PracticeMode.MATCH_CAPITALS ->
                q.choices.forEach { add("country.${it.value}.$attribute") }
            PracticeMode.COMPARE_ELEVATION, PracticeMode.RANK_ELEVATION, PracticeMode.RANK_RIVER_LENGTH ->
                q.choices.forEach { add("feature.${it.value}.$attribute") }
            else -> Unit
        }
    }
}

internal class StudiedFacts(introductions: Collection<String>) {
    private val facts = exposedSkills(introductions.toList(), emptySet()).mapTo(hashSetOf(), ::studyFact)

    operator fun contains(skill: String): Boolean = studyFact(skill) in facts

    fun missingFacts(question: PracticeQuestion): Set<String>? =
        requiredFacts(question)?.filterNotTo(linkedSetOf()) { it in this }

    fun allows(question: PracticeQuestion): Boolean = missingFacts(question)?.isEmpty() == true
}
