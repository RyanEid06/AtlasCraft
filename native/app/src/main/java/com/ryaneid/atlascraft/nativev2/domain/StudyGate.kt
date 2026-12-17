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

internal class StudiedFacts(introductions: Collection<String>) {
    private val facts = exposedSkills(introductions.toList(), emptySet()).mapTo(hashSetOf(), ::studyFact)

    operator fun contains(skill: String): Boolean = studyFact(skill) in facts

    fun allows(q: PracticeQuestion): Boolean {
        if (q.mode == PracticeMode.MYSTERY) {
            val prefix = "country." + (q.target?.code ?: return false) + "."
            return listOf("continent", "subregion", "capital").all { prefix + it in this }
        }
        if (q.skillId !in this) return false
        return when (q.mode) {
            PracticeMode.FIND_CAPITAL, PracticeMode.FLAG_ON_MAP -> "country." + q.subjectId + ".location" in this
            PracticeMode.HIGHER_LOWER -> q.studyPeerCode?.let { "country.$it.population" in this } == true
            PracticeMode.POPULATION, PracticeMode.AREA, PracticeMode.RANK_POPULATION,
            PracticeMode.RANK_AREA, PracticeMode.RANK_DENSITY, PracticeMode.MATCH_CAPITALS -> {
                val fact = studyFact(q.skillId).substringAfterLast('.')
                q.choices.all { "country.${it.value}.$fact" in this }
            }
            PracticeMode.COMPARE_ELEVATION, PracticeMode.RANK_ELEVATION, PracticeMode.RANK_RIVER_LENGTH -> {
                val fact = studyFact(q.skillId).substringAfterLast('.')
                q.choices.all { "feature.${it.value}.$fact" in this }
            }
            else -> true
        }
    }
}
