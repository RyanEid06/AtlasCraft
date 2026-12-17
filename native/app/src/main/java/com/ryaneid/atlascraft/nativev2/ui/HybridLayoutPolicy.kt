package com.ryaneid.atlascraft.nativev2.ui

/** Keep prototype columns at ordinary sizes; trade columns for readable labels at large text. */
internal fun hybridColumnCount(widthDp: Float, fontScale: Float, limit: Int, minTileDp: Float = 126f): Int {
    val labelSpace = minTileDp * (1f + .45f * (fontScale - 1f).coerceIn(0f, 1f))
    return ((widthDp + 8f) / (labelSpace + 8f)).toInt().coerceIn(1, limit)
}
