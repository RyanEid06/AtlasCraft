package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import kotlin.math.roundToLong
import java.text.NumberFormat

enum class SourcedMapGeometry(val key: String, val osm: Boolean = false, val allowsOpenPaths: Boolean = false) {
    COAST("isolated-coast"),
    CONTOURS("topographic-contours"),
    WATERFALL("mapped-waterfall", osm = true, allowsOpenPaths = true),
    VOLCANIC_RIM("mapped-volcanic-rim", osm = true, allowsOpenPaths = true),
    PROTECTED_AREA("mapped-protected-area", osm = true),
    ARCHAEOLOGICAL_SITE("mapped-archaeological-site", osm = true),
    ENGLISH_HERITAGE_CORE("mapped-english-heritage-core");

    companion object {
        fun fromKey(key: String): SourcedMapGeometry? = entries.firstOrNull { it.key == key }
    }
}

data class GeographyShape(
    val anchor: MapPoint,
    val frame: MapFrame,
    val path: String,
    val sectionPath: String? = null,
    val overview: GeographyShape? = null,
    val studyPoint: MapPoint? = null,
    val sectionIsFrame: Boolean = false,
    val historicalIce: Boolean = false,
    val mappedCliff: Boolean = false,
    val massifContours: Boolean = false,
    val datedIce: DatedIceOutlines? = null,
    val localWaterPath: String? = null,
    val localWaterIsIce: Boolean = false,
    val localBorderPath: String? = null,
    val localTrailPath: String? = null,
    val sourcedGeometry: SourcedMapGeometry? = null,
) {
    fun usesLocalSourceBorder(localGeometry: Boolean): Boolean =
        localGeometry && localFieldOverlay && !localBorderPath.isNullOrBlank()
    fun usesLocalMappedTrail(localGeometry: Boolean): Boolean =
        localGeometry && sectionContours && !localTrailPath.isNullOrBlank()
    val sectionContours: Boolean get() = sourcedTopographicContours || (sectionIsFrame && (studyPoint != null || massifContours) && !historicalIce && !mappedCliff)
    val isolatedSourceCoast: Boolean get() = sourcedGeometry == SourcedMapGeometry.COAST
    val sourcedTopographicContours: Boolean get() = sourcedGeometry == SourcedMapGeometry.CONTOURS
    val sourcedWaterfall: Boolean get() = sourcedGeometry == SourcedMapGeometry.WATERFALL
    val sourcedVolcanicRim: Boolean get() = sourcedGeometry == SourcedMapGeometry.VOLCANIC_RIM
    val sourcedProtectedArea: Boolean get() = sourcedGeometry == SourcedMapGeometry.PROTECTED_AREA
    val sourcedEnglishHeritageCore: Boolean get() = sourcedGeometry == SourcedMapGeometry.ENGLISH_HERITAGE_CORE
    val sourcedArchaeologicalSite: Boolean get() = sourcedGeometry == SourcedMapGeometry.ARCHAEOLOGICAL_SITE
    val sourcedAreaOutline: Boolean get() = sourcedProtectedArea || sourcedEnglishHeritageCore || sourcedArchaeologicalSite
    val requiresOsmAttribution: Boolean get() = sourcedGeometry?.osm == true
    val localFieldOverlay: Boolean get() = historicalIce || sectionContours || mappedCliff
}

data class GeographyFeature(
    val id: String, val name: String, val category: String, val region: String?,
    val elevationM: Int?, val mappedAreaKm2: Double?, val maps: List<GeographyShape>,
    val continent: String? = null,
    val collection: String? = null,
    val fact: String? = null,
    val source: String? = null,
    val lengthKm: Int? = null,
    val coordinateSource: String? = null,
    val hasRegionalRelief: Boolean = false,
    val catalogOnly: Boolean = false,
    val localMapCredit: String? = null,
    val summitContoursMetres: List<Int> = emptyList(),
    val summitContourCredit: String? = null,
    val fieldSection: GeographyFieldSection? = null,
    val sourcedOutline: SourcedGeographyOutline? = null,
)

data class SourcedGeographyOutline(
    val label: String, val note: String, val credit: String, val source: String, val mapCredit: String = credit,
    val referenceSource: String? = null,
)

data class DatedIceOutlines(val earlierPath: String, val laterPath: String)

data class FieldReference(val summary: String, val credit: String, val url: String, val label: String)

data class GeographyFieldSection(
    val title: String,
    val localLegend: String,
    val factsCaption: String,
    val sourceLabel: String,
    val source: String,
    val credit: String,
    val maps: List<GeographyShape>,
    val supportingReference: FieldReference? = null,
    val measuredGrid: Boolean = false,
)

data class PracticeLocation(val value: String, val label: String, val shape: GeographyShape)

private data class FeatureMetric(
    val category: String, val attribute: String, val label: String, val unit: String,
    val read: (GeographyFeature) -> Double?,
)

private val elevation = FeatureMetric("Mountain peaks", "elevation", "elevation", "m") { it.elevationM?.toDouble() }
private val length = FeatureMetric("Rivers", "length", "reference length", "km") { it.lengthKm?.toDouble() }
private val area = FeatureMetric("Lakes and reservoirs", "mappedArea", "approximate mapped area", "km²") { feature -> feature.mappedAreaKm2.takeUnless { feature.hasPartialMappedLakeArea } }
private val metricModes = mapOf(
    PracticeMode.ESTIMATE_ELEVATION to elevation, PracticeMode.ESTIMATE_RIVER_LENGTH to length,
    PracticeMode.ESTIMATE_LAKE_AREA to area, PracticeMode.RANK_ELEVATION to elevation,
    PracticeMode.RANK_RIVER_LENGTH to length, PracticeMode.COMPARE_ELEVATION to elevation,
)

val physicalModes = setOf(PracticeMode.FIND_RIVER, PracticeMode.FIND_LAKE, PracticeMode.FIND_PEAK, PracticeMode.FIND_RANGE, PracticeMode.IDENTIFY_FEATURE,
    PracticeMode.WONDER_LOCATION, PracticeMode.IDENTIFY_WONDER,
    PracticeMode.FIND_VOLCANO, PracticeMode.FIND_WATERFALL) + metricModes.keys

// Four existing offline places, not a new or synthetic polar boundary source.
internal val polarStudyIds = setOf(
    "polar-regions-1159320335", "oceans-1159115017", "oceans-1159115037", "islands-1159104263",
)

fun featureReviewMode(feature: GeographyFeature, attribute: String): PracticeMode? = when (attribute) {
    "identity" -> if (feature.category == "Wonders") PracticeMode.IDENTIFY_WONDER else PracticeMode.IDENTIFY_FEATURE
    "place" -> PracticeMode.WONDER_LOCATION
    "elevation" -> PracticeMode.ESTIMATE_ELEVATION
    "length" -> PracticeMode.ESTIMATE_RIVER_LENGTH
    "mappedArea" -> PracticeMode.ESTIMATE_LAKE_AREA
    "elevationComparison" -> PracticeMode.COMPARE_ELEVATION
    "elevationRanking" -> PracticeMode.RANK_ELEVATION
    "lengthRanking" -> PracticeMode.RANK_RIVER_LENGTH
    "location" -> when (feature.category) {
        "Rivers" -> PracticeMode.FIND_RIVER
        "Lakes and reservoirs" -> PracticeMode.FIND_LAKE
        "Mountain peaks" -> PracticeMode.FIND_PEAK
        "Mountain ranges" -> PracticeMode.FIND_RANGE
        "Volcanoes" -> PracticeMode.FIND_VOLCANO
        "Waterfalls" -> PracticeMode.FIND_WATERFALL
        else -> null
    }
    else -> null
}

private fun physicalCategories(mode: PracticeMode, explicitBank: Boolean): Set<String> =
    metricModes[mode]?.let { setOf(it.category) } ?: when (mode) {
        PracticeMode.FIND_RIVER -> setOf("Rivers")
        PracticeMode.FIND_LAKE -> setOf("Lakes and reservoirs")
        PracticeMode.FIND_PEAK -> setOf("Mountain peaks")
        PracticeMode.FIND_RANGE -> setOf("Mountain ranges")
        PracticeMode.FIND_VOLCANO -> setOf("Volcanoes")
        PracticeMode.FIND_WATERFALL -> setOf("Waterfalls")
        PracticeMode.WONDER_LOCATION, PracticeMode.IDENTIFY_WONDER -> setOf("Wonders")
        PracticeMode.IDENTIFY_FEATURE -> setOf("Rivers", "Lakes and reservoirs", "Mountain peaks", "Mountain ranges",
            "Islands", "Deserts", "Seas", "Volcanoes", "Waterfalls") +
            if (explicitBank) setOf("Oceans", "Bays and gulfs", "Straits and channels", "Peninsulas and capes", "Polar regions")
            else emptySet()
        else -> emptySet()
    }

private fun GeographyFeature.belongsToPractice(mode: PracticeMode, categories: Set<String>): Boolean =
    !catalogOnly && category in categories &&
        (mode != PracticeMode.RANK_ELEVATION || collection == "The 14 eight-thousanders")

/** The custom item picker must not offer a place the selected modes cannot ask about. */
internal fun practiceFeatureChoices(
    features: List<GeographyFeature>, modes: Set<PracticeMode>, explicitBank: Boolean,
): List<GeographyFeature> {
    val categoriesByMode = modes.associateWith { physicalCategories(it, explicitBank) }
    return features.filter { feature ->
        categoriesByMode.any { (mode, categories) ->
            feature.belongsToPractice(mode, categories) &&
                (metricModes[mode]?.let { it.read(feature) != null } ?: true)
        }
    }
}

internal fun physicalQuestions(
    matches: List<GeographyFeature>, config: PracticeConfig, random: Random, targetIds: Set<String> = emptySet(),
    countries: List<Country> = emptyList(), eligibleSkills: Set<String>? = null, studied: StudiedFacts? = null,
    coveredTargets: Set<String>? = null,
): List<PracticeQuestion> {
    val metric = metricModes[config.mode]
    val categories = physicalCategories(config.mode, config.countryCodes.isNotEmpty() || targetIds.isNotEmpty())
    val bank = matches.filter {
        it.belongsToPractice(config.mode, categories)
    }
    val count = config.questionCount ?: bank.size
    val identify = config.mode in setOf(PracticeMode.IDENTIFY_FEATURE, PracticeMode.IDENTIFY_WONDER)
    val polarBank = config.countryCodes.isNotEmpty() && config.countryCodes.all { it in polarStudyIds }
    val attribute = when (config.mode) {
        PracticeMode.WONDER_LOCATION -> "place"
        PracticeMode.RANK_ELEVATION, PracticeMode.RANK_RIVER_LENGTH -> "${metric?.attribute}Ranking"
        PracticeMode.COMPARE_ELEVATION -> "elevationComparison"
        else -> metric?.attribute ?: if (identify) "identity" else "location"
    }
    val regions = if (config.scopes.isEmpty() || coveredTargets != null) null else buildSet<String> {
        config.scopes.mapTo(this) { normalize(it.substringAfter(':').substringAfterLast('|')) }
        practicePool(countries, config.copy(countryCodes = emptySet())).mapTo(this) { normalize(it.name) }
    }
    val metricBank = if (coveredTargets == null) bank else bank.filter { it.id in coveredTargets }
    val metricPeers = if (studied == null || metric == null) metricBank
        else metricBank.filter { "feature.${it.id}.${metric.attribute}" in studied }
    return bank.filter {
        (studied == null || "feature.${it.id}.$attribute" in studied) &&
            (targetIds.isEmpty() || it.id in targetIds) &&
            (coveredTargets == null || it.id in coveredTargets) &&
            (config.countryCodes.isEmpty() || it.id in config.countryCodes) &&
            (regions == null || listOfNotNull(it.region, it.continent).any { region -> normalize(region) in regions }) &&
            (eligibleSkills == null || "feature.${it.id}.$attribute" in eligibleSkills)
    }.shuffled(random).asSequence().mapNotNull { target ->
        val id = "feature.${target.id}.$attribute"
        if (metric != null) return@mapNotNull metricQuestion(config.mode, metric, target, metricPeers, id, random)?.adjustDifficulty(config.difficulty, random)
        if (config.mode == PracticeMode.WONDER_LOCATION) {
            val place = target.region ?: return@mapNotNull null
            val alternatives = bank.mapNotNull { it.region }.distinct().filter { it != place }.shuffled(random).take(config.difficulty.choices - 1)
            val choices = (alternatives + place).shuffled(random).map { PracticeChoice(it, it) }
            return@mapNotNull PracticeQuestion(config.mode, null, "Where is ${target.name}?", choices, place, place, skillId = id)
        }
        val peers = if (identify && (polarBank || target.category == "Polar regions")) {
            bank.asSequence().filter { it.id in polarStudyIds }
        } else bank.asSequence().filter { it.category == target.category }
        val otherNames = peers.filter { normalize(it.name) != normalize(target.name) }
            .sortedByDescending { coveredTargets == null || it.id in coveredTargets }
            .distinctBy { normalize(it.name) }.toList()
        val options = if (identify) otherNames.shuffled(random).take(config.difficulty.choices - 1) else {
            val anchor = target.maps.first().anchor
            val candidates = otherNames.sortedWith(compareBy<GeographyFeature> {
                target.region != null && it.region != target.region && config.mode in setOf(PracticeMode.FIND_PEAK, PracticeMode.FIND_RANGE)
            }.thenBy { it.maps.first().anchor.distanceSquared(anchor) })
            val locations = mutableListOf(target)
            for (candidate in candidates) {
                val candidatePoint = candidate.maps.first().anchor
                if (locations.all { it.maps.first().anchor.distanceSquared(candidatePoint) >= 18f * 18f }) {
                    locations += candidate
                }
                if (locations.size == 4) break
            }
            locations.drop(1)
        }
        if (options.size < 2) return@mapNotNull null
        val ordered = (options + target).shuffled(random)
        val locations = if (identify) listOf(PracticeLocation(target.id, "", target.maps.first()))
            else ordered.mapIndexed { index, item ->
                val shape = item.maps.first()
                PracticeLocation(item.id, ('A' + index).toString(),
                    if (config.mode in setOf(PracticeMode.FIND_RIVER, PracticeMode.FIND_RANGE, PracticeMode.FIND_LAKE))
                        shape else shape.copy(path = ""))
            }
        val choices = if (identify) ordered.map { PracticeChoice(it.id, it.name) }
            else locations.map { PracticeChoice(it.value, "Marker ${it.label}") }
        val answerLabel = if (identify) target.name else "Marker ${locations.first { it.value == target.id }.label} · ${target.name}"
        PracticeQuestion(config.mode, null, if (identify) "Identify the highlighted feature." else "Tap the marker for ${target.name}.",
            choices, target.id, answerLabel, skillId = id, locations = locations)
    }.take(count).toList()
}

private fun metricQuestion(
    mode: PracticeMode, metric: FeatureMetric, target: GeographyFeature, bank: List<GeographyFeature>,
    id: String, random: Random,
): PracticeQuestion? {
    val value = metric.read(target)?.takeIf { it >= 1 } ?: return null
    val format = NumberFormat.getNumberInstance()
    fun reading(feature: GeographyFeature) = "${feature.name} · ${format.format(requireNotNull(metric.read(feature)))} ${metric.unit}"
    fun evidence(features: List<GeographyFeature>): List<NumericFactOperand> = features.mapNotNull { feature ->
        val source = when (metric.attribute) {
            "elevation" -> feature.knownElevationSource
            "length" -> feature.confirmedRiverLengthSource
            "mappedArea" -> feature.knownMappedLakeAreaSource
            else -> null
        } ?: return@mapNotNull null
        val number = metric.read(feature) ?: return@mapNotNull null
        NumericFactOperand(feature.id, feature.name, number, format.format(number), source)
    }
    if (mode.answerKind == PracticeAnswerKind.NUMBER) {
        return PracticeQuestion(mode, null, "Estimate the ${metric.label} of ${target.name} in ${metric.unit}. Within 10% counts.",
            emptyList(), value.roundToLong().toString(), reading(target), skillId = id, tolerance = value * 0.1,
            locations = listOf(PracticeLocation(target.id, "", target.maps.first())), numericFacts = evidence(listOf(target)))
    }
    val ordered = mode.answerKind == PracticeAnswerKind.ORDERED
    val alternatives = bank.asSequence().filter { it.id != target.id && normalize(it.name) != normalize(target.name) }
        .filter { metric.read(it)?.let { other -> other >= 1 && other != value } == true }.distinctBy { normalize(it.name) }
        .toList().shuffled(random).distinctBy(metric.read).take(if (ordered) 2 else 1)
    if (alternatives.size < if (ordered) 2 else 1) return null
    val ranked = (listOf(target) + alternatives).sortedByDescending(metric.read)
    return PracticeQuestion(mode, null, if (ordered) "Order these by ${metric.label}, highest first." else "Which peak is higher?",
        ranked.shuffled(random).map { PracticeChoice(it.id, it.name) },
        if (ordered) ranked.joinToString("|") { it.id } else ranked.first().id,
        ranked.joinToString(" → ", transform = ::reading), skillId = id, numericFacts = evidence(ranked))
}

fun markerFrame(markers: List<PracticeLocation>): MapFrame? {
    if (markers.isEmpty()) return null
    val x = markers.minOf { if (it.shape.path.isBlank()) it.shape.anchor.x else it.shape.frame.x } - 14f
    val y = markers.minOf { if (it.shape.path.isBlank()) it.shape.anchor.y else it.shape.frame.y } - 14f
    val right = markers.maxOf { if (it.shape.path.isBlank()) it.shape.anchor.x else it.shape.frame.x + it.shape.frame.width } + 14f
    val bottom = markers.maxOf { if (it.shape.path.isBlank()) it.shape.anchor.y else it.shape.frame.y + it.shape.frame.height } + 14f
    return MapFrame(x, y, right - x, bottom - y)
}
