package com.ryaneid.atlascraft.nativev2.domain

internal const val highestWorldPeaksCategory = "Seven highest peaks"

internal fun highestWorldPeaks(features: List<GeographyFeature>): List<GeographyFeature> =
    // Independent main-summit membership follows UIAA; elevations use the existing data edition.
    features.asSequence()
        .filter { it.category == "Mountain peaks" && it.collection == "The 14 eight-thousanders" && it.elevationM != null }
        .sortedWith(compareByDescending<GeographyFeature> { it.elevationM }.thenBy { it.id })
        .distinctBy(GeographyFeature::id)
        .take(7)
        .toList()
internal fun hasStudiedPeak(id: String, facts: StudiedFacts): Boolean =
    "feature.$id.identity" in facts && "feature.$id.location" in facts && "feature.$id.elevation" in facts
