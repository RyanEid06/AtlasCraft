package com.ryaneid.atlascraft.nativev2.domain

internal val mapRenderTolerances = listOf(0.25f, 0.12f, 0.07f)

internal fun mapRenderTolerance(pixelsPerMapUnit: Float): Float {
    if (!pixelsPerMapUnit.isFinite() || pixelsPerMapUnit <= 0f) return 0f
    return mapRenderTolerances.firstOrNull { it * pixelsPerMapUnit <= 0.600001f } ?: 0f
}

/** Paint-only detail. The original rings always remain the source for hit tests. */
internal fun simplifiedRenderRing(ring: List<MapPoint>, tolerance: Float): List<MapPoint> {
    if (ring.size < 5 || tolerance <= 0f) return ring
    val size = if (ring.first() == ring.last()) ring.lastIndex else ring.size
    val retain = BooleanArray(size).apply { this[0] = true }
    val segments = ArrayDeque<Pair<Int, Int>>().apply { add(0 to size) }
    val limit = tolerance * tolerance
    while (segments.isNotEmpty()) {
        val (start, end) = segments.removeLast()
        val a = ring[start]
        val b = if (end == size) ring.first() else ring[end]
        val dx = b.x - a.x
        val dy = b.y - a.y
        val length = dx * dx + dy * dy
        var best = limit
        var pivot = -1
        for (index in start + 1 until end) {
            val q = ring[index]
            val x = q.x - a.x
            val y = q.y - a.y
            val t = if (length != 0f) ((x * dx + y * dy) / length).coerceIn(0f, 1f) else 0f
            val rx = x - t * dx
            val ry = y - t * dy
            val distance = rx * rx + ry * ry
            if (distance > best) {
                best = distance
                pivot = index
            }
        }
        if (pivot >= 0) {
            retain[pivot] = true
            segments.add(start to pivot)
            segments.add(pivot to end)
        }
    }
    val count = retain.count { it }
    if (count < 3 || count >= size) return ring
    return buildList(count) { retain.forEachIndexed { index, keep -> if (keep) add(ring[index]) } }
}

/** A readable selected polygon is enough; quiz feedback and tiny places can still use the ring. */
internal fun drawsCountryHintRing(correctAnswer: Boolean, visibleMinorAxisDp: Float?): Boolean =
    correctAnswer || visibleMinorAxisDp == null || !visibleMinorAxisDp.isFinite() || visibleMinorAxisDp < 12f
