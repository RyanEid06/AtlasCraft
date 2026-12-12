package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random

enum class PracticeAnswerKind { MAP, CHOICE, TEXT, NUMBER, ORDERED }
enum class PracticeFocus(val label: String) {
    ALL("All skills"), DUE("Due reviews"), INCORRECT("Previously incorrect"),
    RECENT("Studied this week"), HARD("Hard skills"), MASTERED("Mastered"),
}

enum class PracticeMode(val title: String, val answerKind: PracticeAnswerKind) {
    FIND_COUNTRY("Find country on map", PracticeAnswerKind.MAP),
    NAME_HIGHLIGHT("Name highlighted country", PracticeAnswerKind.CHOICE),
    CAPITAL_MATCH("Capital match", PracticeAnswerKind.CHOICE),
    FIND_CAPITAL("Find capital’s country on map", PracticeAnswerKind.MAP),
    FLAG_TO_COUNTRY("Flag to country", PracticeAnswerKind.CHOICE),
    COUNTRY_TO_FLAG("Country to flag", PracticeAnswerKind.CHOICE),
    FLAG_ON_MAP("Find flag’s country on map", PracticeAnswerKind.MAP),
    IDENTIFY_REGION("Identify region", PracticeAnswerKind.CHOICE),
    TYPE_HIGHLIGHT("Type highlighted country", PracticeAnswerKind.TEXT),
    TYPE_FLAG("Type flag’s country", PracticeAnswerKind.TEXT),
    TYPE_ALL("Type all countries", PracticeAnswerKind.TEXT),
    CAPITAL_TO_COUNTRY("Capital to country", PracticeAnswerKind.CHOICE),
    TYPE_ALL_CAPITALS("Type all capitals", PracticeAnswerKind.TEXT),
    SILHOUETTE("Country silhouette", PracticeAnswerKind.CHOICE),
    NEIGHBOR("Land neighbors", PracticeAnswerKind.CHOICE),
    POPULATION("Compare populations", PracticeAnswerKind.CHOICE),
    AREA("Compare land areas", PracticeAnswerKind.CHOICE),
    HIGHER_LOWER("Population higher or lower", PracticeAnswerKind.CHOICE),
    RANK_POPULATION("Rank populations", PracticeAnswerKind.ORDERED),
    MATCH_CAPITALS("Match capitals", PracticeAnswerKind.ORDERED),
    ESTIMATE_POPULATION("Estimate population", PracticeAnswerKind.NUMBER),
    MYSTERY("Mystery country", PracticeAnswerKind.CHOICE),
    MIXED_EXAM("Mixed geography exam", PracticeAnswerKind.CHOICE),
    TIMED("60-second challenge", PracticeAnswerKind.CHOICE),
    SURVIVAL("Survival challenge", PracticeAnswerKind.CHOICE),
    FIND_RIVER("Find a river", PracticeAnswerKind.CHOICE),
    FIND_LAKE("Find a lake", PracticeAnswerKind.CHOICE),
    FIND_PEAK("Find a mountain peak", PracticeAnswerKind.CHOICE),
    IDENTIFY_FEATURE("Identify a highlighted feature", PracticeAnswerKind.CHOICE),
    REVIEW("Skill review", PracticeAnswerKind.CHOICE),
    DAILY_LESSON("Daily challenge", PracticeAnswerKind.CHOICE),
    DAILY_PUZZLE("Daily puzzle", PracticeAnswerKind.CHOICE),
}

data class PracticeConfig(
    val mode: PracticeMode,
    val scopes: Set<String> = emptySet(),
    val questionCount: Int? = null,
    val countryCodes: Set<String> = emptySet(),
    val focus: PracticeFocus = PracticeFocus.ALL,
)

data class PracticeChoice(val value: String, val label: String, val flagCode: String? = null)

data class PracticeQuestion(
    val mode: PracticeMode,
    val target: Country?,
    val prompt: String,
    val choices: List<PracticeChoice>,
    val answer: String,
    val answerLabel: String,
    val highlightedCode: String? = null,
    val flagCode: String? = null,
    val skillId: String,
    val clues: List<String> = emptyList(),
    val tolerance: Double? = null,
    val locations: List<PracticeLocation> = emptyList(),
) {
    val subjectId: String get() = target?.code ?: skillId.removePrefix("feature.").substringBeforeLast('.')

    fun accepts(value: String): Boolean = when (mode.answerKind) {
        PracticeAnswerKind.MAP, PracticeAnswerKind.CHOICE -> value == answer
        PracticeAnswerKind.TEXT -> if (mode == PracticeMode.TYPE_ALL_CAPITALS) normalize(value) == normalize(answer)
            else resolveCountryName(value, listOfNotNull(target)) != null
        PracticeAnswerKind.ORDERED -> value == answer
        PracticeAnswerKind.NUMBER -> {
            val number = value.trim().replace(",", "").replace(" ", "").toLongOrNull()
            number != null && number >= 0 && kotlin.math.abs(number.toDouble() - answer.toDouble()) <= (tolerance ?: 0.0)
        }
    }
}

private val article = Regex("^the\\s+", RegexOption.IGNORE_CASE)
private val saint = Regex("\\bst\\.?\\s+", RegexOption.IGNORE_CASE)

private fun normalizeName(value: String): String =
    normalize(value.trim().replace(article, "").replace(saint, "saint "))

fun resolveCountryName(value: String, countries: List<Country>): Country? {
    val key = normalizeName(value)
    if (key.isBlank()) return null
    val named = countries.filter { normalizeName(it.name) == key }.distinctBy { it.code }
    if (named.isNotEmpty()) return named.singleOrNull()
    return countries.filter { country -> country.aliases.any { normalizeName(it) == key } }
        .distinctBy { it.code }.singleOrNull()
}

fun practicePool(countries: List<Country>, config: PracticeConfig): List<Country> = countries.filter { country ->
    val matchesScope = config.scopes.isEmpty() || "c:${country.continent}" in config.scopes ||
        "r:${country.continent}|${country.subregion}" in config.scopes
    val matchesCode = config.countryCodes.isEmpty() || country.code in config.countryCodes
    matchesScope && matchesCode
}.distinctBy { it.code }

fun practiceQuestions(
    countries: List<Country>,
    config: PracticeConfig,
    random: Random = Random.Default,
    reference: PracticeReference = PracticeReference(),
): List<PracticeQuestion> {
    val base = practicePool(countries, config)
    val typeAll = config.mode in setOf(PracticeMode.TYPE_ALL, PracticeMode.TYPE_ALL_CAPITALS)
    val pool = if (config.mode == PracticeMode.TYPE_ALL_CAPITALS) base.distinctBy { normalize(it.capital) } else base
    val count = if (typeAll) pool.size else config.questionCount ?: pool.size
    val mixed = config.mode in setOf(PracticeMode.MIXED_EXAM, PracticeMode.TIMED, PracticeMode.SURVIVAL)
    val modes = listOf(PracticeMode.FIND_COUNTRY, PracticeMode.CAPITAL_MATCH, PracticeMode.FLAG_TO_COUNTRY,
        PracticeMode.CAPITAL_TO_COUNTRY, PracticeMode.IDENTIFY_REGION)
    return pool.shuffled(random).asSequence().mapIndexedNotNull { index, country ->
        val resolved = if (mixed) config.copy(mode = modes[index % modes.size]) else config
        if (resolved.mode in referenceModes) advancedQuestion(resolved.mode, country, pool, countries, reference, random)
        else makeQuestion(countries, pool, resolved, country, random)
    }.take(count.coerceIn(0, pool.size)).toList()
}

fun practiceQuestion(
    countries: List<Country>,
    config: PracticeConfig,
    target: Country,
    random: Random = Random.Default,
): PracticeQuestion = makeQuestion(countries, practicePool(countries, config), config, target, random)

private fun makeQuestion(
    countries: List<Country>,
    pool: List<Country>,
    config: PracticeConfig,
    target: Country,
    random: Random,
): PracticeQuestion {
    val mode = config.mode
    if (mode == PracticeMode.IDENTIFY_REGION) return regionQuestion(countries, config, target, random)

    val prompt = when (mode) {
        PracticeMode.FIND_COUNTRY -> "Find ${target.name} on the map."
        PracticeMode.NAME_HIGHLIGHT, PracticeMode.TYPE_HIGHLIGHT -> "Which country is highlighted?"
        PracticeMode.CAPITAL_MATCH -> "What is the capital of ${target.name}?"
        PracticeMode.FIND_CAPITAL -> "Find the country whose capital is ${target.capital}."
        PracticeMode.FLAG_TO_COUNTRY, PracticeMode.TYPE_FLAG -> "Which country uses this flag?"
        PracticeMode.COUNTRY_TO_FLAG -> "Which flag belongs to ${target.name}?"
        PracticeMode.FLAG_ON_MAP -> "Find the country that uses this flag."
        PracticeMode.TYPE_ALL -> "Name every country in this round."
        PracticeMode.TYPE_ALL_CAPITALS -> "Name every capital in this round."
        PracticeMode.CAPITAL_TO_COUNTRY -> "Which country has ${target.capital} as its capital?"
        PracticeMode.SILHOUETTE -> "Which country has this outline?"
        PracticeMode.MYSTERY -> "Which country fits these clues?"
        else ->
            error("Build individual questions for the selected mode")
    }

    val flagPrompt = when (mode) {
        PracticeMode.FLAG_TO_COUNTRY, PracticeMode.FLAG_ON_MAP, PracticeMode.TYPE_FLAG -> target.code
        else -> null
    }
    val highlighted = if (mode == PracticeMode.NAME_HIGHLIGHT || mode == PracticeMode.TYPE_HIGHLIGHT) target.code else null
    val skill = when (mode) {
        PracticeMode.CAPITAL_MATCH, PracticeMode.FIND_CAPITAL, PracticeMode.CAPITAL_TO_COUNTRY, PracticeMode.TYPE_ALL_CAPITALS -> "capital"
        PracticeMode.FLAG_TO_COUNTRY, PracticeMode.COUNTRY_TO_FLAG, PracticeMode.FLAG_ON_MAP, PracticeMode.TYPE_FLAG -> "flag"
        PracticeMode.TYPE_ALL -> "name"
        else -> "location"
    }
    val actual = countryChoice(mode, target)
    val choices = if (mode.answerKind == PracticeAnswerKind.CHOICE) {
        val local = pool.filter { it.code != target.code }
        val sameContinent = local.filter { it.continent == target.continent }.shuffled(random)
        val otherSelected = local.filter { it.continent != target.continent }.shuffled(random)
        val global = countries.filter { it.code != target.code }.shuffled(random)
        val distractors = (sameContinent + otherSelected + global)
            .asSequence()
            .filter { mode != PracticeMode.CAPITAL_TO_COUNTRY || normalize(it.capital) != normalize(target.capital) }
            .map { countryChoice(mode, it) }
            .filter { it.label.isNotBlank() && normalizeName(it.label) != normalizeName(actual.label) }
            .distinctBy { normalizeName(it.label) }
            .take(3)
            .toList()
        (distractors + actual).shuffled(random)
    } else emptyList()
    return PracticeQuestion(
        mode = mode,
        target = target,
        prompt = prompt,
        choices = choices,
        answer = actual.value,
        answerLabel = actual.label,
        highlightedCode = highlighted,
        flagCode = flagPrompt,
        skillId = "country.${target.code}.$skill",
        clues = if (mode == PracticeMode.MYSTERY) listOf(target.continent, target.subregion, "Capital: ${target.capital}") else emptyList(),
    )
}

private fun countryChoice(mode: PracticeMode, country: Country): PracticeChoice = PracticeChoice(
    value = if (mode == PracticeMode.TYPE_ALL_CAPITALS) country.capital else country.code,
    label = if (mode == PracticeMode.CAPITAL_MATCH || mode == PracticeMode.TYPE_ALL_CAPITALS) country.capital else country.name,
    flagCode = country.code.takeIf { mode == PracticeMode.COUNTRY_TO_FLAG },
)

private fun regionQuestion(
    countries: List<Country>,
    config: PracticeConfig,
    target: Country,
    random: Random,
): PracticeQuestion {
    val continentCountries = countries.filter { it.continent == target.continent }
    val continentSubregions = continentCountries.map { it.subregion }.distinct()
    val scopeContinents = config.scopes.map { it.substringAfter(':').substringBefore('|') }.distinct()
    val useSubregions = scopeContinents == listOf(target.continent) &&
        (config.scopes.size > 1 || "c:${target.continent}" in config.scopes) && continentSubregions.size > 1
    val labels = if (useSubregions) continentSubregions else countries.map { it.continent }.distinct()
    fun choice(label: String): PracticeChoice {
        val key = if (useSubregions) "r:${target.continent}|$label" else "c:$label"
        return PracticeChoice(key, label)
    }
    val answer = choice(if (useSubregions) target.subregion else target.continent)
    val regionKind = if (useSubregions) "subregion" else "continent"
    return PracticeQuestion(
        mode = PracticeMode.IDENTIFY_REGION,
        target = target,
        prompt = "What $regionKind is ${target.name} in?",
        choices = labels.map(::choice).shuffled(random),
        answer = answer.value,
        answerLabel = answer.label,
        highlightedCode = target.code,
        skillId = "country.${target.code}.$regionKind",
    )
}

fun practicePoints(isCorrect: Boolean, previousStreak: Int, responseMs: Long): Int {
    if (!isCorrect) return 0
    val speedBonus = when {
        responseMs < 2500 -> 35
        responseMs < 5000 -> 15
        else -> 0
    }
    return 100 + previousStreak.coerceAtMost(10) * 15 + speedBonus
}
