package com.ryaneid.atlascraft.nativev2.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.random.Random

data class PracticeReference(
    val statistics: Map<String, CountryStatistics> = emptyMap(),
    val outlines: Set<String> = emptySet(),
    val year: Int = 2023,
    val features: List<GeographyFeature> = emptyList(),
    val hasBundledWdi: Boolean = false,
)

internal data class CapitalPairResult(
    val countryCode: String,
    val expected: String,
    val submitted: String,
    val correct: Boolean,
) {
    val skillId get() = "country.$countryCode.capitalRecognition"
}

internal fun PracticeQuestion.capitalPairResults(submitted: String?): List<CapitalPairResult> {
    if (mode != PracticeMode.MATCH_CAPITALS || submitted == null) return emptyList()
    val expected = answer.split('|')
    val picked = submitted.split('|')
    val labels = choices.associate { it.value to it.label }
    if (expected.size != 3 || expected.distinct().size != 3 || picked.size != expected.size ||
        (expected + picked).any { it !in labels }
    ) return emptyList()
    return expected.zip(picked) { target, guess ->
        CapitalPairResult(target, labels.getValue(target), labels.getValue(guess), target == guess)
    }
}

val referenceModes = setOf(
    PracticeMode.SILHOUETTE, PracticeMode.NEIGHBOR, PracticeMode.POPULATION, PracticeMode.AREA,
    PracticeMode.HIGHER_LOWER, PracticeMode.RANK_POPULATION, PracticeMode.MATCH_CAPITALS, PracticeMode.ESTIMATE_POPULATION,
    PracticeMode.RANK_AREA, PracticeMode.RANK_DENSITY,
)

internal fun advancedQuestion(
    mode: PracticeMode, country: Country, pool: List<Country>, world: List<Country>,
    reference: PracticeReference, random: Random, studied: StudiedFacts? = null, boundedPeers: Boolean = false,
): PracticeQuestion? {
    val populations = reference.statistics
    fun choices(countries: List<Country>) = countries.map { PracticeChoice(it.code, it.name) }
    fun question(
        prompt: String, options: List<PracticeChoice>, answer: String, label: String, skill: String,
        highlighted: String? = null, tolerance: Double? = null,
    ) = PracticeQuestion(mode, country, prompt, options, answer, label, highlightedCode = highlighted,
        skillId = "country.${country.code}.$skill", tolerance = tolerance)

    val peerFact = when (mode) {
        PracticeMode.POPULATION, PracticeMode.HIGHER_LOWER, PracticeMode.RANK_POPULATION -> "population"
        PracticeMode.AREA, PracticeMode.RANK_AREA -> "area"
        PracticeMode.RANK_DENSITY -> "density"
        PracticeMode.MATCH_CAPITALS -> "capital"
        else -> null
    }
    val candidates = if (boundedPeers && peerFact != null) pool.shuffled(random) else pool.shuffled(random) + world.shuffled(random)
    val others = candidates.distinctBy { it.code }.filter {
        it.code != country.code && (studied == null || peerFact == null || "country.${it.code}.$peerFact" in studied)
    }
    val comparable = if (mode == PracticeMode.AREA) "land area" else "population"
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 1 }
    fun value(item: Country) = populations[item.code]?.let { facts ->
        when (mode) {
            PracticeMode.AREA, PracticeMode.RANK_AREA -> facts.landKm2
            PracticeMode.RANK_DENSITY -> facts.landKm2?.takeIf { it > 0 }?.let { area -> facts.population?.div(area) }
            else -> facts.population?.toDouble()
        }
    }
    // Density is displayed to one decimal place. Do not score a hidden order.
    fun comparableValue(item: Country): Any? = value(item)?.let {
        if (mode == PracticeMode.RANK_DENSITY) formatter.format(it) else it
    }
    fun countriesWithDifferentValues(): List<Country> {
        val target = comparableValue(country)
        return others.filter { comparableValue(it)?.let { displayed -> displayed != target } == true }
            .distinctBy(::comparableValue)
    }
    fun evidence(items: List<Country>): List<NumericFactOperand> {
        // The audited bundle uses 2023 WDI inputs. Don't assign that edition to later or alternate data.
        if (!reference.hasBundledWdi || reference.year != 2023) return emptyList()
        val source = when (mode) {
            PracticeMode.AREA, PracticeMode.RANK_AREA -> wdiLand2023
            PracticeMode.RANK_DENSITY -> wdiDerivedDensity2023
            else -> wdiPopulation2023
        }
        return items.mapNotNull { item ->
            value(item)?.let { NumericFactOperand(item.code, item.name, it, formatter.format(it), source) }
        }
    }

    return when (mode) {
        PracticeMode.SILHOUETTE -> {
            if (country.code !in reference.outlines) return null
            val options = choices((others.take(3) + country).shuffled(random))
            question("Which country has this outline?", options, country.code, country.name, "silhouette")
        }
        PracticeMode.NEIGHBOR -> {
            val known = populations[country.code]?.neighbors.orEmpty()
            val target = others.firstOrNull { it.code in known } ?: return null
            val options = choices((others.filter { it.code !in known }.take(3) + target).shuffled(random))
            question("Which country shares a mapped land border with ${country.name}?", options,
                target.code, target.name, "neighbors", highlighted = country.code)
        }
        PracticeMode.POPULATION, PracticeMode.AREA, PracticeMode.HIGHER_LOWER -> {
            val current = value(country) ?: return null
            val other = countriesWithDifferentValues().firstOrNull() ?: return null
            val opponent = value(other) ?: return null
            val skill = if (mode == PracticeMode.AREA) "areaComparison" else "populationComparison"
            val detail = "${country.name}: ${formatter.format(current)} · ${other.name}: ${formatter.format(opponent)}"
            if (mode == PracticeMode.HIGHER_LOWER) {
                val correct = if (current > opponent) "Higher" else "Lower"
                question("Is ${country.name}’s ${reference.year} population higher or lower than ${other.name}’s?",
                    listOf(PracticeChoice("Higher", "Higher"), PracticeChoice("Lower", "Lower")), correct, "$correct · $detail", skill)
                    .copy(studyPeerCode = other.code, numericFacts = evidence(listOf(country, other)))
            } else {
                val greater = if (current > opponent) country else other
                question("Which country had the greater $comparable in ${reference.year}?",
                    choices(listOf(country, other).shuffled(random)), greater.code, "${greater.name} · $detail", skill)
                    .copy(numericFacts = evidence(listOf(country, other)))
            }
        }
        PracticeMode.RANK_POPULATION, PracticeMode.RANK_AREA, PracticeMode.RANK_DENSITY -> {
            value(country) ?: return null
            val ranked = (listOf(country) + countriesWithDifferentValues().take(2)).sortedByDescending(::value)
            if (ranked.size < 3) return null
            val (metric, skill) = when (mode) {
                PracticeMode.RANK_AREA -> "land area" to "areaRanking"
                PracticeMode.RANK_DENSITY -> "population density per km² of land" to "densityRanking"
                else -> "population" to "populationRanking"
            }
            question("Order these countries from highest to lowest $metric in ${reference.year}.",
                choices(ranked.shuffled(random)), ranked.joinToString("|") { it.code },
                ranked.joinToString(" → ") { "${it.name} (${formatter.format(requireNotNull(value(it)))})" }, skill)
                .copy(numericFacts = evidence(ranked))
        }
        PracticeMode.MATCH_CAPITALS -> {
            val matched = (listOf(country) + others).distinctBy { normalize(it.capital) }.take(3)
            if (matched.size < 3) return null
            question("Choose the country for each capital in order: ${matched.joinToString(" → ") { it.capital }}.",
                choices(matched.shuffled(random)), matched.joinToString("|") { it.code },
                matched.joinToString(" → ") { it.name }, "capitalMatching")
        }
        PracticeMode.ESTIMATE_POPULATION -> {
            val estimate = populations[country.code]?.population ?: return null
            question("Estimate ${country.name}’s ${reference.year} population. Answers within 10% count.",
                emptyList(), estimate.toString(), formatter.format(estimate), "population", tolerance = estimate * 0.1).copy(numericFacts = evidence(listOf(country)))
        }
        else -> null
    }
}
