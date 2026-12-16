package com.ryaneid.atlascraft.nativev2.domain

import kotlin.math.floor

data class AtlasFeatureMarker(
    val id: String, val name: String, val category: String, val point: MapPoint,
    val featured: Boolean = false,
    val catalogOnly: Boolean = false,
)

/** Shared render and hit-test selection, so hidden/overlapping markers can't steal taps. */
fun visibleAtlasMarkers(
    points: List<AtlasFeatureMarker>, frame: MapFrame, worldWidth: Float, widthPx: Int, spacingPx: Float,
): List<AtlasFeatureMarker> {
    if (frame.width <= 0 || widthPx <= 0 || worldWidth <= 0 || spacingPx <= 0) return emptyList()
    val scale = widthPx / frame.width
    val zoom = worldWidth / frame.width
    if (zoom < 2.2f) return emptyList()
    val cell = spacingPx / scale
    val occupied = HashSet<Pair<Int, Int>>()
    return buildList {
        for (marker in points) {
            val threshold = when {
                marker.featured -> 2.2f
                marker.catalogOnly -> 8.0f
                marker.category == "Volcanoes" || marker.category == "Wonders" -> 3.5f
                marker.category == "World Heritage" -> 9.0f
                else -> 6.0f
            }
            if (zoom < threshold || !frame.encloses(marker.point)) continue
            val column = floor((marker.point.x - frame.x) / cell).toInt()
            val row = floor((marker.point.y - frame.y) / cell).toInt()
            if (occupied.add(column to row)) add(marker)
            if (size >= 24) break
        }
    }
}
