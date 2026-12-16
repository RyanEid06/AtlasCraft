package com.ryaneid.atlascraft.nativev2.domain

import kotlin.math.exp
import kotlin.math.ln

/** Shared projected coordinate space: zoom by a ratio, not a fixed world-unit step. */
internal fun geographyCameraFrame(from: MapFrame, to: MapFrame, fraction: Float): MapFrame {
    val t = fraction.coerceIn(0f, 1f)
    if (t == 0f) return from
    if (t == 1f) return to
    val start = from.at(0.5f, 0.5f)
    val end = to.at(0.5f, 0.5f)
    val width = exp(ln(from.width) + (ln(to.width) - ln(from.width)) * t)
    val height = exp(ln(from.height) + (ln(to.height) - ln(from.height)) * t)
    return MapFrame(start.x + (end.x - start.x) * t - width / 2,
        start.y + (end.y - start.y) * t - height / 2, width, height)
}
