package com.ryaneid.atlascraft.nativev2.domain

import kotlin.math.abs

internal data class RelationshipSource(val label: String, val url: String)

/** Practice here does not enter the core skill history: the rubric measures a separate relationship. */
internal class RelationshipField private constructor(
    val label: String,
    private val matches: (String) -> Boolean,
) {
    fun accepts(input: String) = matches(input)

    companion object {
        fun words(label: String, vararg alternatives: String): RelationshipField {
            val expected = alternatives.map(::normalize).toSet()
            return RelationshipField(label) { it.isNotBlank() && normalize(it) in expected }
        }

        fun rate(label: String, expected: Double): RelationshipField = RelationshipField(label) { input ->
            // Geography inputs are limited to unsigned, ordinary decimals. Whole-number rounding is accepted.
            val value = input.trim().takeIf { it.matches(Regex("[0-9]+([.,][0-9]+)?")) }
                ?.replace(',', '.')?.toDoubleOrNull()
            value != null && abs(value - expected) <= 0.5
        }
    }
}

internal data class RelationshipLesson(
    val id: String,
    val title: String,
    val schematic: String,
    val workedExample: String,
    val prompt: String,
    val fields: List<RelationshipField>,
    val explanation: String,
    val sources: List<RelationshipSource>,
    val version: Int = 1,
    val countryCode: String? = null,
    val featureId: String? = null,
) {
    fun correctFields(answers: List<String>): Int =
        fields.indices.count { fields[it].accepts(answers.getOrElse(it) { "" }) }

    fun passes(answers: List<String>): Boolean =
        answers.size == fields.size && correctFields(answers) == fields.size
}

private val naturalEarth = RelationshipSource("Natural Earth v5.1.2, AtlasCraft geography catalog",
    "https://github.com/nvkelso/natural-earth-vector/tree/v5.1.2")
private val population = RelationshipSource("World Bank WDI, 2023 population, total",
    "https://data.worldbank.org/indicator/SP.POP.TOTL")
private val landArea = RelationshipSource("World Bank WDI, 2023 land area (km²)",
    "https://data.worldbank.org/indicator/AG.LND.TOTL.K2")

/** Only immediate checks belong here. Held-out pilot items are deliberately not shipped. */
internal val relationshipLessons = listOf(
    RelationshipLesson(
        id = "nile",
        title = "Follow the Nile to the sea",
        schematic = "Toward the sea: White Nile and Blue Nile meet at Khartoum in Sudan → main Nile enters Egypt → northern Egypt's delta → Mediterranean Sea.",
        workedExample = "Imagine a drop just below Khartoum. It is in Sudan first, then reaches Egypt, and the main river eventually reaches the Mediterranean. This describes the downstream main stem, not every tributary or country in the basin. A total length or single ultimate source depends on how the headwaters and route are defined.",
        prompt = "Start just after the branches join at Khartoum and follow the main Nile downstream. Name the first country, the next country and the sea it reaches.",
        fields = listOf(
            RelationshipField.words("First country", "Sudan"),
            RelationshipField.words("Next country", "Egypt"),
            RelationshipField.words("Outlet sea", "Mediterranean Sea", "Mediterranean", "The Mediterranean Sea", "The Mediterranean"),
        ),
        explanation = "Sudan comes first: the branches meet there at Khartoum. The main Nile then flows through Egypt, whose delta reaches the Mediterranean Sea.",
        sources = listOf(
            RelationshipSource("NASA Earth Observatory, Khartoum, Sudan (2005)",
                "https://science.nasa.gov/earth/earth-observatory/khartoum-sudan-5514/"),
            RelationshipSource("NASA Earth Observatory, Cairo's Colorful Nightscape (2025)",
                "https://science.nasa.gov/earth/earth-observatory/cairos-colorful-nightscape-153803/"),
        ),
        featureId = "rivers-c703ffe1ee35",
    ),
    RelationshipLesson(
        id = "himalayas",
        title = "Separate a summit, a range and a border",
        schematic = "One point: Everest's summit. A larger group of peaks: the Himalayas. A political boundary crossing that point: the Nepal–China border.",
        workedExample = "A map can pin the summit, shade the mountain range or draw the national boundary. These layers answer different questions. The range reaches beyond the individual summit and spans several countries, including India; that does not place the summit of Everest in India.",
        prompt = "Name the highest summit above sea level, the mountain range containing it, and the two countries that meet at its summit.",
        fields = listOf(
            RelationshipField.words("Summit", "Everest", "Mount Everest", "Mt Everest"),
            RelationshipField.words("Mountain range", "Himalayas", "Himalaya", "the Himalayas", "Himalaya Range", "Himalayan Range", "Great Himalaya", "Great Himalaya Range"),
            RelationshipField.words("Both countries", "Nepal and China", "China and Nepal", "Nepal China", "China Nepal"),
        ),
        explanation = "Everest is a particular summit in the Himalayas. The point is on the border of Nepal and China; neither country's name can replace the summit or range label.",
        sources = listOf(RelationshipSource("NASA Earth Observatory, An Astronaut's View of the Himalayas (2018)",
            "https://science.nasa.gov/earth/earth-observatory/an-astronauts-view-of-the-himalayas-144355/"), naturalEarth),
        featureId = "mountain-ranges-1159104307",
    ),
    RelationshipLesson(
        id = "borders",
        title = "Tell land borders from water crossings",
        schematic = "Iberian mainland: Portugal | land line | Spain. Opposite shores: southern mainland Spain | Strait of Gibraltar | Morocco.",
        workedExample = "Walking from mainland Portugal into mainland Spain crosses a land boundary. Facing Morocco from southern mainland Spain is a short crossing over water instead. Here the comparison is only between the specified mainland locations and shores, not about every territory, enclave, or boundary involving either country.",
        prompt = "For each pair, write land or water: mainland Portugal to mainland Spain; southern mainland Spain to Morocco's opposite shore. Then name the waterway between those two shores.",
        fields = listOf(
            RelationshipField.words("Portugal to Spain", "land", "land border", "land boundary", "shared land boundary", "shared land border"),
            RelationshipField.words("Spain to Morocco's opposite shore", "water", "water separation", "water crossing", "sea"),
            RelationshipField.words("Waterway", "Strait of Gibraltar", "Gibraltar Strait", "The Strait of Gibraltar"),
        ),
        explanation = "Portugal and Spain share a mainland land border. The two opposite shores named in the question are separated by the Strait of Gibraltar.",
        sources = listOf(naturalEarth, RelationshipSource("NASA Earth Observatory, The Strait of Gibraltar (2023)",
            "https://science.nasa.gov/earth/earth-observatory/the-strait-of-gibraltar-151478/")),
        featureId = "straits-and-channels-1159117067",
    ),
    RelationshipLesson(
        id = "density",
        title = "Compare population density, not just population",
        schematic = "Average population density is total population divided by land area, in people per km².",
        workedExample = "In the same bundled 2023 dataset, Portugal has 10,578,174 people and 91,605.6 km² of land: about 115.5 people per km². Spain has 48,352,528 people and 499,697.4 km²: about 96.8 people per km². Spain has more people, but Portugal has a higher average density. An average does not say where people actually live.",
        prompt = "Japan: 124,516,650 people and 364,500 km² of land. Canada: 40,049,088 people and 8,788,700 km² of land. Calculate both average population densities; give whole-number or one-decimal answers. Which is higher?",
        fields = listOf(
            RelationshipField.rate("Japan (people per km²)", 124516650.0 / 364500.0),
            RelationshipField.rate("Canada (people per km²)", 40049088.0 / 8788700.0),
            RelationshipField.words("Country with higher density", "Japan"),
        ),
        explanation = "Japan is higher: about 341.6 people per km² versus Canada's 4.6. Divide each population by its own land area before comparing.",
        sources = listOf(population, landArea),
        countryCode = "JP",
    ),
)
