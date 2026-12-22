package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature

/** Subject styling and mode boundaries, not a second quiz engine. */
internal data class PracticeRoomSpec(
    val key: String,
    val title: String,
    val modeLabel: String,
    val description: String,
    val modes: List<PracticeMode>,
    val art: Int,
    val surface: @Composable (@Composable () -> Unit) -> Unit,
    val compactScope: Boolean = false,
    val previewMap: Boolean = true,
    val studyLabel: String? = null,
    val featureCategories: Set<String> = emptySet(),
    val featureIds: Set<String> = emptySet(),
    val modeLabels: Map<PracticeMode, String> = emptyMap(),
) {
    fun modeLabel(mode: PracticeMode): String = modeLabels[mode] ?: mode.title

    /** Null means the mode already defines its own bank. Empty is a blocked bank. */
    val hasFixedCatalog = featureCategories.isNotEmpty() || featureIds.isNotEmpty()

    fun scopedFeatures(features: List<GeographyFeature>, selected: Set<String>): Set<String>? {
        if (!hasFixedCatalog) return null
        return features.asSequence().filter {
            !it.catalogOnly && (it.category in featureCategories || it.id in featureIds) && (selected.isEmpty() || it.id in selected)
        }.mapTo(linkedSetOf(), GeographyFeature::id)
    }
}
