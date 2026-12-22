package com.ryaneid.atlascraft.nativev2.domain

internal const val ROADMAP_SESSION_PREFIX = "study-roadmap:"

internal data class RoadmapLevel(
    val room: String,
    val title: String,
    val targetIds: Set<String>,
    val facts: List<String>,
    val mode: PracticeMode,
    val scope: String = "",
    val additionalModes: Set<PracticeMode> = emptySet(),
) {
    // Content identity, not presentation order; edits elsewhere never reassign old progress.
    val id: String get() = "$ROADMAP_SESSION_PREFIX$room:${mode.name}:${targetIds.sorted().joinToString(",")}"
    fun practiceConfig() = PracticeConfig(
        mode, scopes = setOf(scope).filter(String::isNotBlank).toSet(),
        countryCodes = targetIds, additionalModes = additionalModes,
    )
}

internal data class RoadmapChapter(val title: String, val levels: List<RoadmapLevel>)

internal enum class RoadmapState { READY, PRACTICE, LOCKED, COMPLETE }

internal fun roadmapStates(
    levels: List<RoadmapLevel>, studied: StudiedFacts, completed: Set<String>,
): List<RoadmapState> {
    val next = levels.indexOfFirst { it.id !in completed }
    return levels.mapIndexed { index, level ->
        when {
            level.id in completed -> RoadmapState.COMPLETE
            index != next -> RoadmapState.LOCKED
            level.facts.all { it in studied } -> RoadmapState.PRACTICE
            else -> RoadmapState.READY
        }
    }
}

private val countryChapters = listOf("Europe", "Asia", "Africa", "North America", "South America", "Oceania")
private val northernGroups = mapOf(
    "Nordic countries" to setOf("DK", "FI", "IS", "NO", "SE"),
    "Baltic countries" to setOf("EE", "LV", "LT"),
    "British Isles" to setOf("GB", "IE"),
)

private fun Country.roadmapCluster() = if (continent == "Europe" && subregion == "Northern Europe") {
    northernGroups.entries.firstOrNull { code in it.value }?.key ?: studySubregion()
} else studySubregion().ifBlank { continent }

internal fun countryRoadmap(
    room: String, countries: List<Country>, numericCodes: Set<String> = emptySet(),
): List<RoadmapChapter> {
    val mode = when (room) {
        "countries" -> PracticeMode.FIND_COUNTRY
        "flags" -> PracticeMode.FLAG_TO_COUNTRY
        "capitals" -> PracticeMode.CAPITAL_TO_COUNTRY
        "world-facts" -> PracticeMode.ESTIMATE_POPULATION
        "challenges" -> PracticeMode.NAME_HIGHLIGHT
        else -> return emptyList()
    }
    val skills = when (room) {
        "flags" -> listOf("flag")
        "capitals" -> listOf("capital")
        "world-facts" -> listOf("population")
        "challenges" -> listOf("location", "flag", "capital")
        else -> listOf("location")
    }
    val extra = if (room == "challenges") setOf(PracticeMode.FLAG_TO_COUNTRY, PracticeMode.CAPITAL_TO_COUNTRY) else emptySet()
    return countryChapters.mapNotNull { continent ->
        val levels = countries.asSequence()
            .filter { it.continent == continent && (room != "world-facts" || it.code in numericCodes) &&
                (room !in setOf("capitals", "challenges") || it.capital.isNotBlank()) }
            .distinctBy(Country::code).groupBy(Country::roadmapCluster).toSortedMap()
            .flatMap { (cluster, members) ->
                val groups = members.sortedWith(compareBy(Country::name, Country::code)).chunked(5)
                groups.mapIndexed { index, group ->
                    RoadmapLevel(room, if (groups.size == 1) cluster else "$cluster ${index + 1}",
                        group.mapTo(linkedSetOf(), Country::code),
                        group.flatMap { country -> skills.map { "country.${country.code}.$it" } },
                        mode, StudyRegion.continent(continent).key, extra)
                }
            }
        levels.takeIf { it.isNotEmpty() }?.let { RoadmapChapter(continent, it) }
    }
}

private val featureRoomCategories = mapOf(
    "mountains" to setOf("Mountain peaks", "Mountain ranges"),
    "rivers" to setOf("Rivers"),
    "lakes" to setOf("Lakes and reservoirs"),
    "waterfalls" to setOf("Waterfalls"),
    "oceans" to setOf("Oceans", "Seas", "Islands", "Bays and gulfs", "Straits and channels", "Peninsulas and capes"),
    "deserts" to setOf("Deserts"),
    "volcanoes" to setOf("Volcanoes"),
    "polar" to setOf("Polar regions"),
    "wonders" to setOf("Wonders"),
)

internal val roadmapFeatureRooms = featureRoomCategories.keys

internal fun featureRoadmap(
    room: String, features: List<GeographyFeature>, chapterById: Map<String, String> = emptyMap(),
): List<RoadmapChapter> {
    val allowed = featureRoomCategories[room] ?: return emptyList()
    val mode = if (room == "wonders") PracticeMode.IDENTIFY_WONDER else PracticeMode.IDENTIFY_FEATURE
    val mapped = practiceFeatureChoices(features, setOf(mode), explicitBank = true)
        .filter { (if (room == "polar") it.id in polarStudyIds else it.category in allowed) && it.maps.isNotEmpty() }
    if (room == "polar" && mapped.size >= 3) {
        val levels = mapped.sortedBy { it.name }.map { item ->
            RoadmapLevel(room, item.name, setOf(item.id), listOf("feature.${item.id}.identity"), mode)
        }
        return listOf(RoadmapChapter("Arctic and Antarctic", levels))
    }
    val pool = mapped.groupBy(GeographyFeature::category).values
        .filter { sameKind -> sameKind.map { normalize(it.name) }.distinct().size >= 3 }.flatten()
    fun level(title: String, items: List<GeographyFeature>, includeHeight: Boolean = false) = RoadmapLevel(
        room, title, items.mapTo(linkedSetOf(), GeographyFeature::id),
        items.flatMap { feature -> buildList {
            add("feature.${feature.id}.identity")
            if (includeHeight && feature.elevationM != null) add("feature.${feature.id}.elevation")
        } }, mode,
    )
    val highest = if (room == "mountains") highestWorldPeaks(pool) else emptyList()
    fun names(items: List<GeographyFeature>): String = items.first().name +
        if (items.size == 1) "" else " + ${items.size - 1} more"
    val featured = highest.chunked(4).map { items -> level(names(items), items, includeHeight = true) }
    val other = pool.filterNot { feature -> highest.any { it.id == feature.id } }
        .groupBy { chapterById[it.id] ?: it.continent?.takeIf(String::isNotBlank) ?: if (room == "oceans") it.category else "Across the world" }
    val chapters = other.keys.sortedWith(compareBy<String> { countryChapters.indexOf(it).takeIf { index -> index >= 0 } ?: 99 }.thenBy { it })
        .map { region ->
            val levels = other.getValue(region).groupBy(GeographyFeature::category).toSortedMap().values.flatMap { group ->
                group.sortedWith(compareBy<GeographyFeature> { it.region.orEmpty() }.thenBy { it.name }.thenBy { it.id })
                    .chunked(5).map { items -> level(names(items), items) }
            }
            RoadmapChapter(region, levels)
        }
    return if (featured.isEmpty()) chapters else listOf(RoadmapChapter("Seven highest peaks", featured)) + chapters
}

/** Use a sourced land-map match, not a guessed political region for offshore water. */
internal fun roadmapFeatureChapters(
    features: List<GeographyFeature>, countries: List<Country>, geometry: AtlasGeometry?,
): Map<String, String> {
    val world = geometry?.scene(emptySet()) ?: return emptyMap()
    val continentByCode = countries.associate { it.code to it.continent }
    val codes = continentByCode.keys
    return features.asSequence().filter { !it.catalogOnly && it.continent.isNullOrBlank() &&
        it.category !in setOf("Oceans", "Seas", "Bays and gulfs", "Straits and channels") }
        .mapNotNull { feature ->
            val anchor = feature.maps.firstOrNull()?.anchor ?: return@mapNotNull null
            val code = world.hit(anchor, 0f, codes) ?: return@mapNotNull null
            continentByCode[code]?.takeIf(String::isNotBlank)?.let { feature.id to it }
        }.toMap()
}
