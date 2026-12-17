package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature

/** A layer operates on the existing feature keys, never a substitute dataset. */
internal fun atlasLayerMatches(feature: GeographyFeature, layer: String?): Boolean =
    layer == null || (layer != "Countries" && (feature.category == layer || feature.collection == layer))

/** Compare bundled geometry in the exact projection chosen by the existing map. */
internal fun atlasFeatureInScope(feature: GeographyFeature, geometry: AtlasGeometry?, scope: String): Boolean {
    if (scope.isBlank() || geometry == null) return true
    val scopes = setOf(scope)
    val shape = feature.maps.getOrNull(if (geometry.usesPacific(scopes)) 1 else 0) ?: return false
    return geometry.frame(scopes).overlaps(shape.frame)
}
