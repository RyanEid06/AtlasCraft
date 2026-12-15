package com.ryaneid.atlascraft.nativev2.domain

import java.text.Normalizer
import java.util.Locale
import kotlin.random.Random

data class Country(
    val code: String,
    val name: String,
    val capital: String,
    val continent: String,
    val subregion: String,
    val fact: String,
    val aliases: List<String>,
    val alternateCapitals: List<String> = emptyList(),
    val capitalRoles: Map<String, String> = emptyMap(),
    val capitalAliases: List<String> = emptyList(),
    val capitalSource: String? = null,
) {
    val capitalSkill: String get() = "country.$code.capital"

    fun recognizesCapital(text: String, canonicalOnly: Boolean = false): Boolean {
        val typed = normalize(text)
        return typed.isNotEmpty() && (sequenceOf(capital) + capitalAliases.asSequence() +
            (if (canonicalOnly) emptySequence() else alternateCapitals.asSequence())).any { normalize(it) == typed }
    }

    fun capitalLabel(): String = capitalRoles[capital]?.takeIf { it != "capital" } ?: "capital"

    fun matches(query: String): Boolean {
        val key = normalize(query)
        return key.isBlank() || sequenceOf(name, capital, continent, subregion, code)
            .plus(aliases.asSequence()).plus(capitalRoles.keys.asSequence()).plus(capitalAliases.asSequence())
            .any { normalize(it).contains(key) }
    }
}

data class CountryStatistics(val population: Long?, val landKm2: Double?, val neighbors: List<String>)

private val accents = Regex("\\p{M}+")
private val punctuation = Regex("[^\\p{L}\\p{N}]+")

fun normalize(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
    .replace(accents, "")
    .replace("&", "and")
    .replace(punctuation, "")

data class CapitalQuestion(val country: Country, val options: List<String>)

fun capitalQuestion(countries: List<Country>, target: Country, random: Random): CapitalQuestion {
    val others = countries.filter { it.code != target.code && !target.recognizesCapital(it.capital) }
    val choices = (others.filter { it.continent == target.continent }.shuffled(random) +
        others.filter { it.continent != target.continent }.shuffled(random))
        .distinctBy { normalize(it.capital) }
        .take(3)
        .map { it.capital }
    return CapitalQuestion(target, (choices + target.capital).shuffled(random))
}
