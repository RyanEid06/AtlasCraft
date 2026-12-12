package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random

data class GeographyShape(val anchor: MapPoint, val frame: MapFrame, val path: String)

data class GeographyFeature(
    val id: String, val name: String, val category: String, val region: String?,
    val elevationM: Int?, val mappedAreaKm2: Double?, val maps: List<GeographyShape>,
)

data class PracticeLocation(val value: String, val label: String, val shape: GeographyShape)

val physicalModes = setOf(PracticeMode.FIND_RIVER, PracticeMode.FIND_LAKE, PracticeMode.FIND_PEAK, PracticeMode.IDENTIFY_FEATURE)

fun physicalQuestions(
    matches: List<GeographyFeature>, config: PracticeConfig, random: Random, targetIds: Set<String> = emptySet(),
): List<PracticeQuestion> {
    val categories = when (config.mode) {
        PracticeMode.FIND_RIVER -> setOf("Rivers")
        PracticeMode.FIND_LAKE -> setOf("Lakes and reservoirs")
        PracticeMode.FIND_PEAK -> setOf("Mountain peaks")
        else -> setOf("Rivers", "Lakes and reservoirs", "Mountain peaks", "Islands", "Deserts", "Seas")
    }
    val bank = matches.filter { it.category in categories }
    val count = config.questionCount ?: bank.size
    return bank.filter { targetIds.isEmpty() || it.id in targetIds }.shuffled(random).asSequence().mapNotNull { target ->
        val identify = config.mode == PracticeMode.IDENTIFY_FEATURE
        val otherNames = bank.asSequence().filter { it.category == target.category && normalize(it.name) != normalize(target.name) }
            .distinctBy { normalize(it.name) }.toList()
        val options = if (identify) otherNames.shuffled(random).take(3) else {
            val anchor = target.maps.first().anchor
            val candidates = otherNames.sortedBy { it.maps.first().anchor.distanceSquared(anchor) }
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
            else ordered.mapIndexed { index, item -> PracticeLocation(item.id, ('A' + index).toString(), item.maps.first().copy(path = "")) }
        val choices = if (identify) ordered.map { PracticeChoice(it.id, it.name) }
            else locations.map { PracticeChoice(it.value, "Marker ${it.label}") }
        val answerLabel = if (identify) target.name else "Marker ${locations.first { it.value == target.id }.label} · ${target.name}"
        PracticeQuestion(config.mode, null, if (identify) "Identify the highlighted feature." else "Find ${target.name}.",
            choices, target.id, answerLabel, skillId = "feature.${target.id}.location", locations = locations)
    }.take(count).toList()
}

fun markerFrame(markers: List<PracticeLocation>): MapFrame? {
    if (markers.isEmpty()) return null
    val x = markers.minOf { it.shape.anchor.x } - 14f
    val y = markers.minOf { it.shape.anchor.y } - 14f
    val right = markers.maxOf { it.shape.anchor.x } + 14f
    val bottom = markers.maxOf { it.shape.anchor.y } + 14f
    return MapFrame(x, y, right - x, bottom - y)
}
