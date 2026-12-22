package com.ryaneid.atlascraft.nativev2.domain

internal const val COUNTRY_STUDY_FINISHED = -2

/** Use the scope's stable order so a saved position still identifies the same country after restart. */
internal fun nextCountryStudyPosition(
    locationIds: List<String>,
    studied: Set<String>,
    from: Int,
    remainingOnly: Boolean,
): Int {
    val start = (from + 1).coerceAtLeast(0)
    return (start until locationIds.size).firstOrNull { i ->
        !remainingOnly || locationIds[i] !in studied
    } ?: COUNTRY_STUDY_FINISHED
}
