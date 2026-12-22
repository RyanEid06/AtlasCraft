package com.ryaneid.atlascraft.nativev2.domain

import kotlin.math.abs
import kotlin.math.max

data class MapPoint(val x: Float, val y: Float) {
    fun distanceSquared(other: MapPoint): Float {
        val dx = x - other.x
        val dy = y - other.y
        return dx * dx + dy * dy
    }
}

data class MapFrame(val x: Float, val y: Float, val width: Float, val height: Float) {
    fun fit(aspect: Float): MapFrame {
        val wide = max(width, height * aspect)
        val tall = max(height, width / aspect)
        return MapFrame(x - (wide - width) / 2, y - (tall - height) / 2, wide, tall)
    }

    fun zoom(factor: Float, anchorX: Float, anchorY: Float, minimumWidth: Float = 6f): MapFrame {
        val wide = (width * factor).coerceIn(minimumWidth, 2400f)
        val tall = height * (wide / width)
        return MapFrame(x + (width - wide) * anchorX, y + (height - tall) * anchorY, wide, tall)
    }

    fun pan(dx: Float, dy: Float) = copy(x = x - width * dx, y = y - height * dy)

    fun at(fractionX: Float, fractionY: Float) = MapPoint(x + width * fractionX, y + height * fractionY)

    fun overlaps(other: MapFrame, padding: Float = 0f): Boolean =
        x <= other.x + other.width + padding && x + width + padding >= other.x &&
            y <= other.y + other.height + padding && y + height + padding >= other.y

    fun encloses(point: MapPoint) = point.x in x..x + width && point.y in y..y + height
}

class MapPolygon private constructor(val rings: List<List<MapPoint>>, internal val bounds: MapFrame) {
    fun contains(point: MapPoint): Boolean {
        if (!bounds.encloses(point)) return false
        var winding = 0
        for (ring in rings) {
            var a = ring.last()
            for (b in ring) {
                val side = (b.x - a.x) * (point.y - a.y) - (point.x - a.x) * (b.y - a.y)
                if (a != b && abs(side) < 0.00001f &&
                    point.x in minOf(a.x, b.x)..maxOf(a.x, b.x) &&
                    point.y in minOf(a.y, b.y)..maxOf(a.y, b.y)
                ) return true
                if (a.y <= point.y && b.y > point.y && side > 0) winding++
                if (a.y > point.y && b.y <= point.y && side < 0) winding--
                a = b
            }
        }
        return winding != 0
    }

    companion object {
        fun fromReferencePath(path: String): MapPolygon {
            var cursor = 0
            val rings = mutableListOf<List<MapPoint>>()
            var ring = mutableListOf<MapPoint>()
            var left = Float.POSITIVE_INFINITY
            var right = Float.NEGATIVE_INFINITY
            var top = Float.POSITIVE_INFINITY
            var bottom = Float.NEGATIVE_INFINITY
            fun skipSeparators() {
                while (cursor < path.length && (path[cursor] == ',' || path[cursor] == ' ')) cursor++
            }
            fun number(): Float {
                skipSeparators()
                val start = cursor
                if (path[cursor] == '-' || path[cursor] == '+') cursor++
                while (cursor < path.length && (path[cursor] in '0'..'9' || path[cursor] == '.')) cursor++
                return path.substring(start, cursor).toFloat()
            }
            fun coordinate(): MapPoint {
                val x = number()
                val y = number()
                left = minOf(left, x)
                right = maxOf(right, x)
                top = minOf(top, y)
                bottom = maxOf(bottom, y)
                return MapPoint(x, y)
            }
            while (cursor < path.length) {
                skipSeparators()
                if (cursor == path.length) break
                when (path[cursor++]) {
                    'M' -> {
                        check(ring.isEmpty())
                        ring.add(coordinate())
                    }
                    'L' -> ring.add(coordinate())
                    'Z' -> {
                        check(ring.isNotEmpty())
                        rings.add(ring)
                        ring = mutableListOf()
                    }
                    else -> error("Unexpected reference map path instruction")
                }
            }
            check(ring.isEmpty() && rings.isNotEmpty())
            return MapPolygon(rings, MapFrame(left, top, right - left, bottom - top))
        }
    }
}

data class MapCountry(
    val code: String,
    val polygon: MapPolygon?,
    val anchor: MapPoint,
    val area: Float,
    val forceMarker: Boolean = false,
) {
    val hasDot get() = forceMarker || polygon == null || area < 15
    val needsRing get() = forceMarker || polygon == null || area < 60
}

data class MapScene(val countries: List<MapCountry>, val context: List<MapPolygon>) {
    fun focusedFrame(allowed: Set<String>): MapFrame? {
        val members = countries.filter { it.code in allowed }
        if (members.isEmpty()) return null
        val left = members.minOf { minOf(it.anchor.x, it.polygon?.bounds?.x ?: it.anchor.x) }
        val top = members.minOf { minOf(it.anchor.y, it.polygon?.bounds?.y ?: it.anchor.y) }
        val right = members.maxOf { maxOf(it.anchor.x, it.polygon?.bounds?.let { b -> b.x + b.width } ?: it.anchor.x) }
        val bottom = members.maxOf { maxOf(it.anchor.y, it.polygon?.bounds?.let { b -> b.y + b.height } ?: it.anchor.y) }
        val padX = maxOf(11f, (right - left) * 0.05f)
        val padY = maxOf(11f, (bottom - top) * 0.05f)
        return MapFrame(left - padX, top - padY, right - left + 2 * padX, bottom - top + 2 * padY)
    }

    fun hit(point: MapPoint, markerRadius: Float, allowed: Set<String>): String? {
        val radiusSquared = markerRadius * markerRadius
        val marker = countries.asSequence().filter { it.hasDot && it.code in allowed }
            .map { it to it.anchor.distanceSquared(point) }
            .filter { (_, distance) -> distance <= radiusSquared }
            .minByOrNull { (_, distance) -> distance }
        return marker?.first?.code ?: countries.asReversed()
            .firstOrNull { it.code in allowed && it.polygon?.contains(point) == true }?.code
    }
}

internal fun practiceMapScope(scopes: Set<String>, countries: List<Country>, codes: Set<String>): Set<String> {
    if (scopes.isNotEmpty() || codes.isEmpty()) return scopes
    val members = countries.filter { it.code in codes }
    if (members.size != codes.size) return scopes // Feature IDs are not country scope keys.
    return members.map { it.continent }.distinct().singleOrNull()?.let { setOf("c:$it") } ?: scopes
}

data class AtlasGeometry(val world: MapScene, val pacific: MapScene, val frames: Map<String, MapFrame>) {
    fun usesPacific(scopes: Set<String>) = scopes.isNotEmpty() &&
        scopes.all { it == "c:Oceania" || it.startsWith("r:Oceania|") }

    fun scene(scopes: Set<String>) = if (usesPacific(scopes)) pacific else world

    fun frameWithRegionalTargets(scopes: Set<String>, allowed: Set<String>): MapFrame {
        val source = frame(scopes)
        val worldFrame = frame(emptySet())
        val approved = if (scopes.size == 1 && source == worldFrame) {
            scene(scopes).focusedFrame(allowed) ?: source
        } else source
        if (scopes.isEmpty() || approved == worldFrame) return approved
        // The approved Europe crop contains European Russia. Its world anchor lies in Asia,
        // so the full-world control, not a zoomed-out Europe, exposes the whole transcontinental shape.
        val europeOnly = scopes.all { it == "c:Europe" || it.startsWith("r:Europe|") }
        val missed = scene(scopes).countries.asSequence().filter {
            it.code in allowed && !(europeOnly && it.code == "RU") && !approved.encloses(it.anchor)
        }.map { it.anchor }.toList()
        if (missed.isEmpty()) return approved
        val left = minOf(approved.x, missed.minOf { it.x } - 8f)
        val top = minOf(approved.y, missed.minOf { it.y } - 8f)
        val right = maxOf(approved.x + approved.width, missed.maxOf { it.x } + 8f)
        val bottom = maxOf(approved.y + approved.height, missed.maxOf { it.y } + 8f)
        return MapFrame(left, top, right - left, bottom - top)
    }

    fun frame(scopes: Set<String>): MapFrame {
        val worldFrame = frames.getValue("")
        if (scopes.isEmpty()) return worldFrame
        if (scopes.size == 1) return frames[scopes.single()] ?: worldFrame
        if (scopes.any { it == "c:Oceania" || it.startsWith("r:Oceania|") } && !usesPacific(scopes)) return worldFrame
        val memberFrames = scopes.map { frames[it] ?: return worldFrame }
        val left = memberFrames.minOf { it.x }
        val top = memberFrames.minOf { it.y }
        return MapFrame(
            left, top,
            memberFrames.maxOf { it.x + it.width } - left,
            memberFrames.maxOf { it.y + it.height } - top,
        )
    }
}

/** A locator represents a tiny field extent without inflating its mapped rectangle. */
internal fun showFieldSectionLocator(widthPx: Float, heightPx: Float, cutoffPx: Float): Boolean =
    widthPx.isFinite() && heightPx.isFinite() && cutoffPx.isFinite() &&
        widthPx > 0f && heightPx > 0f && maxOf(widthPx, heightPx) < cutoffPx
