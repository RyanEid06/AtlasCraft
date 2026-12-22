package com.ryaneid.atlascraft.nativev2.domain

// The fixed, bundled Natural Earth export uses absolute M/L commands in projected coordinates.
private val vertex = Regex("""([ML])([-+]?\d+(?:\.\d+)?),([-+]?\d+(?:\.\d+)?)|(Z)""")

internal fun showAtlasTraces(explicitLayer: Boolean, viewportWidth: Float, worldWidth: Float): Boolean =
    explicitLayer || viewportWidth <= worldWidth * 0.36f

internal class RiverTrace(
    val id: String,
    val path: String,
    val anchor: MapPoint,
    val bounds: MapFrame? = null,
    val category: String? = null,
    val requiresOsmAttribution: Boolean = false,
) {
    private val area by lazy { if (path.trimEnd().endsWith('Z')) MapPolygon.fromReferencePath(path.trimEnd()) else null }
    private val segments by lazy {
        buildList {
            var first: MapPoint? = null
            var previous: MapPoint? = null
            for (match in vertex.findAll(path)) {
                if (match.value == "Z") {
                    previous?.let { end -> first?.let { start -> add(end to start) } }
                    previous = null
                    first = null
                    continue
                }
                val point = MapPoint(match.groupValues[2].toFloat(), match.groupValues[3].toFloat())
                if (match.groupValues[1] == "M") first = point else previous?.let { add(it to point) }
                previous = point
            }
        }
    }

    fun distanceSquared(point: MapPoint, includeArea: Boolean = true): Float {
        if (includeArea && area?.contains(point) == true) return 0f
        if (segments.isEmpty()) return anchor.distanceSquared(point)
        var nearest = Float.POSITIVE_INFINITY
        for ((a, b) in segments) {
            val dx = b.x - a.x
            val dy = b.y - a.y
            val length = dx * dx + dy * dy
            val t = if (length > 0f) (((point.x - a.x) * dx + (point.y - a.y) * dy) / length)
                .coerceIn(0f, 1f) else 0f
            val x = point.x - (a.x + dx * t)
            val y = point.y - (a.y + dy * t)
            nearest = minOf(nearest, x * x + y * y)
        }
        return nearest
    }
}

internal fun hitRiver(rivers: List<RiverTrace>, point: MapPoint, radius: Float, includeArea: Boolean = true): String? {
    var nearest = radius * radius
    var hit: String? = null
    for (river in rivers) {
        if (river.bounds?.overlaps(MapFrame(point.x, point.y, 0f, 0f), radius) == false) continue
        val d = river.distanceSquared(point, includeArea)
        if (d <= nearest && (hit == null || d < nearest)) {
            nearest = d
            hit = river.id
        }
    }
    return hit
}
