package com.ryaneid.atlascraft.nativev2.domain

import kotlin.math.floor

data class AtlasFeatureMarker(
    val id: String, val name: String, val category: String, val point: MapPoint,
    val featured: Boolean = false,
    val catalogOnly: Boolean = false,
)

private enum class MarkerBand(val minimumZoom: Float) {
    FEATURED(2.2f), WONDERS_AND_VOLCANOES(3.5f), DETAIL(6f), CATALOG(8f), HERITAGE(9f)
}

private fun AtlasFeatureMarker.band() = when {
    featured -> MarkerBand.FEATURED
    catalogOnly -> MarkerBand.CATALOG
    category == "Volcanoes" || category == "Wonders" -> MarkerBand.WONDERS_AND_VOLCANOES
    category == "World Heritage" -> MarkerBand.HERITAGE
    else -> MarkerBand.DETAIL
}

/** Reuse the eligible priority-ordered list for pans within a zoom band. */
internal class AtlasMarkerIndex(private val markers: List<AtlasFeatureMarker>) {
    private val bands = MarkerBand.entries
    private val candidates = arrayOfNulls<List<AtlasFeatureMarker>>(bands.size)

    fun visible(frame: MapFrame, worldWidth: Float, widthPx: Int, spacingPx: Float): List<AtlasFeatureMarker> {
        if (markers.isEmpty() || frame.width <= 0f || worldWidth <= 0f) return emptyList()
        val zoom = worldWidth / frame.width
        val band = bands.lastOrNull { zoom >= it.minimumZoom } ?: return emptyList()
        val ready = if (band == MarkerBand.HERITAGE) markers else
            candidates[band.ordinal] ?: markers.filter { it.band().ordinal <= band.ordinal }
                .also { candidates[band.ordinal] = it }
        return visibleAtlasMarkers(ready, frame, worldWidth, widthPx, spacingPx)
    }
}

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
            if (zoom < marker.band().minimumZoom || !frame.encloses(marker.point)) continue
            val column = floor((marker.point.x - frame.x) / cell).toInt()
            val row = floor((marker.point.y - frame.y) / cell).toInt()
            if (occupied.add(column to row)) add(marker)
            if (size >= 24) break
        }
    }
}
