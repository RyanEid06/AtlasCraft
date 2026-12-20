package com.ryaneid.atlascraft.nativev2.domain

import java.util.Locale

internal data class AccessibleMapAnswer(val code: String, val region: String, val label: String)

internal fun describeMapPosition(anchor: MapPoint, frame: MapFrame, projection: String): String {
    val east = (anchor.x - frame.x) / frame.width * 100
    val south = (anchor.y - frame.y) / frame.height * 100
    val position = String.format(Locale.ROOT, "%.1f percent from the west, %.1f percent from the north", east, south)
    return "$projection: $position."
}

/** Use the same scope/projection as QuizMap. The correct answer is deliberately not an input. */
internal fun accessibleMapAnswers(
    geometry: AtlasGeometry, countries: List<Country>, scopes: Set<String>,
): List<AccessibleMapAnswer> {
    val scene = geometry.scene(scopes)
    val frame = geometry.frame(if (geometry.usesPacific(scopes)) setOf("c:Oceania") else emptySet())
    val points = scene.countries.associateBy(MapCountry::code)
    val projection = if (geometry.usesPacific(scopes)) "Pacific map" else "World map"
    return practicePool(countries, PracticeConfig(PracticeMode.FIND_COUNTRY, scopes)).asSequence()
        .mapNotNull { country ->
            val anchor = points[country.code]?.anchor ?: return@mapNotNull null
            val rawRegion = country.subregion.takeIf(String::isNotBlank) ?: country.continent
            val region = if ("Australia" in rawRegion && "New Zealand" in rawRegion) "Australasia" else rawRegion
            AccessibleMapAnswer(country.code, region, "$region. ${describeMapPosition(anchor, frame, projection)}")
        }
        .sortedWith(compareBy(AccessibleMapAnswer::region, AccessibleMapAnswer::label, AccessibleMapAnswer::code))
        .toList()
}
