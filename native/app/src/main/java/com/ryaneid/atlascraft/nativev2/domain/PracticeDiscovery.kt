package com.ryaneid.atlascraft.nativev2.domain

private val practiceAliases = mapOf(
    PracticeMode.FIND_COUNTRY to listOf("countries", "find countries", "country map"),
    PracticeMode.FLAG_TO_COUNTRY to listOf("flags", "identify flags", "flag quiz"),
    PracticeMode.COUNTRY_TO_FLAG to listOf("flags", "match flags"),
    PracticeMode.FLAG_ON_MAP to listOf("flags", "flags on map"),
    PracticeMode.TYPE_FLAG to listOf("flags", "type flags"),
    PracticeMode.FIND_CAPITAL to listOf("find capitals", "capital map"),
    PracticeMode.CAPITAL_MATCH to listOf("capitals", "match capitals to countries"),
    PracticeMode.ESTIMATE_RIVER_LENGTH to listOf("river length", "river lengths", "how long are rivers"),
    PracticeMode.RANK_RIVER_LENGTH to listOf("river lengths", "river length ranking", "longest rivers"),
    PracticeMode.FIND_RANGE to listOf("mountain ranges", "ranges", "range map"),
    PracticeMode.FIND_RIVER to listOf("rivers", "river map"),
    PracticeMode.FIND_PEAK to listOf("peaks", "mountains", "summits"),
    PracticeMode.ESTIMATE_ELEVATION to listOf("mountain height", "peak height"),
    PracticeMode.WONDER_LOCATION to listOf("wonders", "wonder map", "landmarks"),
)
private val searchSeparators = Regex("[^\\p{L}\\p{N}]+")

internal fun searchPracticeModes(query: String, subject: (PracticeMode) -> String): List<PracticeMode> {
    val key = normalize(query)
    if (key.isEmpty()) return ordinaryModes
    val words = query.split(searchSeparators).map(::normalize).filter(String::isNotEmpty)
    return ordinaryModes.mapNotNull { mode ->
        val title = normalize(mode.title)
        val aliases = practiceAliases[mode].orEmpty().map(::normalize)
        val candidates = listOf(title) + aliases
        val rank = when {
            title == key -> 0
            key in aliases -> 1
            candidates.any { it.startsWith(key) } -> 2
            candidates.any { key in it } || words.all { word -> candidates.any { word in it } } -> 3
            candidates.any { candidate -> words.all { word -> word.length > 2 &&
                (word.removeSuffix("s") in candidate || word.removeSuffix("es") in candidate) } } -> 4
            key in normalize(subject(mode)) -> 5
            else -> return@mapNotNull null
        }
        mode to rank
    }.sortedBy { it.second }.map { it.first }
}

internal data class PracticeEligibility(
    val ready: Int,
    val total: Int,
    val nextFacts: List<String>,
)
