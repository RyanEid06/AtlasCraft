package com.ryaneid.atlascraft.nativev2.domain

// The source roster has no subdivision for South America. These two labelled
// study chunks keep its official continent/subregion records untouched.
private val southernSouthAmericaStudyGroup = setOf("BR", "AR", "CL", "PY", "UY")
internal fun Country.studySubregion(): String = when {
    continent != "South America" || subregion != "South America" -> subregion
    code in southernSouthAmericaStudyGroup -> "Brazil & Southern Cone"
    else -> "Northern & western South America"
}

/**
 * One locale-independent scope for study and practice. Region names are the
 * keys already used by the offline map and saved practice sets.
 */
internal data class StudyRegion(val continent: String, val subregion: String) {
    val key: String get() = when {
        continent.isEmpty() -> ""
        subregion.isEmpty() -> "c:$continent"
        else -> "r:$continent|$subregion"
    }
    val name: String get() = subregion.ifEmpty { continent.ifEmpty { "World" } }
    fun contains(country: Country): Boolean = continent.isEmpty() ||
        (country.continent == continent && (subregion.isEmpty() || (country.subregion == subregion || country.studySubregion() == subregion)))

    companion object {
        val World = StudyRegion("", "")
        fun continent(name: String) = StudyRegion(name, "")
        fun subregion(continent: String, name: String) = StudyRegion(continent, name)

        fun fromKey(value: String): StudyRegion? = when {
            value.isEmpty() -> World
            value.startsWith("c:") && '|' !in value && value.length > 2 -> continent(value.drop(2))
            value.startsWith("r:") -> value.drop(2).split('|').takeIf { it.size == 2 && it.none(String::isBlank) }
                ?.let { subregion(it[0], it[1]) }
            else -> null
        }
    }
}

/** A focused feature follows the selected study region, then its catalog region. */
internal fun featureDetailsUsePacific(scope: String, continent: String?, region: String?): Boolean =
    (StudyRegion.fromKey(scope)?.continent?.takeIf(String::isNotBlank) ?: continent ?: region) == "Oceania"

private val regionWords = Regex("[\\p{L}\\p{M}\\p{N}]+")
private fun regionalWords(text: String) = regionWords.findAll(text).joinToString(" ") { normalize(it.value) }

/** Use sourced names and mapped representative points. A chart is not a political boundary. */
internal class FeatureRegionCoverage(
    countries: List<Country>,
    scopes: Set<String>,
    private val geometry: AtlasGeometry?,
) {
    private val regions = scopes.mapNotNull(StudyRegion::fromKey).filter { region ->
        region != StudyRegion.World && (region.continent == "Antarctica" || countries.any(region::contains))
    }
    private val valid = scopes.isEmpty() || regions.isNotEmpty()
    private val members = countries.filter { country -> regions.any { it.contains(country) } }
    private val memberCodes = members.mapTo(hashSetOf(), Country::code)
    private val countryCodes = countries.mapTo(hashSetOf(), Country::code)
    private val countryNames = countries.map { it.code to (' ' + regionalWords(it.name) + ' ') }
    private val selectedNames = regions.mapTo(hashSetOf()) { normalize(it.name) }
    private val continentNames = regions.mapTo(hashSetOf()) { normalize(it.continent) }
    private val chartScopes = regions.filter { it.continent != "Antarctica" }.mapTo(linkedSetOf(), StudyRegion::key)
    private val charts = geometry?.let { maps ->
        regions.filter { it.continent != "Antarctica" }.map { region ->
            val keys = setOf(region.key)
            val codes = countries.filter(region::contains).mapTo(hashSetOf(), Country::code)
            val bounds = maps.frameWithRegionalTargets(keys, codes)
            (if (maps.usesPacific(keys)) 1 else 0) to bounds
        }
    }.orEmpty()
    private val shapeIndex = if (geometry?.usesPacific(chartScopes) == true) 1 else 0

    fun contains(feature: GeographyFeature): Boolean {
        if (!valid) return false
        if (regions.isEmpty()) return true
        val labels = listOfNotNull(feature.region, feature.continent).map(::normalize)
        if (regions.any { it.continent == "Antarctica" } &&
            (feature.id == "oceans-1159115037" || feature.category == "Polar regions" || labels.any { "antarct" in it })) {
            return true
        }
        if (chartScopes.isEmpty()) return false
        if (labels.any { it in selectedNames }) return true
        val metadata = listOfNotNull(feature.region, feature.continent)
            .joinToString(separator = " ", prefix = " ", postfix = " ", transform = ::regionalWords)
        val named = countryNames.filter { (_, name) -> name.length >= 6 && name in metadata }
        val shape = feature.maps.getOrNull(shapeIndex)
        val projected = shape?.let { point -> geometry?.scene(chartScopes)?.hit(point.anchor, .6f, countryCodes) }
        if (projected in memberCodes) return true
        val explicitlyShared = " and " in metadata || feature.region?.contains('/') == true
        // A country containing the representative point disambiguates labels such
        // as "Georgia, United States" unless the source explicitly names both sides.
        if (projected != null && !explicitlyShared) return false
        if (named.any { (code) -> code in memberCodes }) return true
        if (named.isNotEmpty() || projected != null) return false
        if (feature.continent?.let(::normalize)?.let { it !in continentNames } == true) return false
        return charts.any { (projection, frame) -> feature.maps.getOrNull(projection)?.anchor?.let(frame::encloses) == true }
    }
}
