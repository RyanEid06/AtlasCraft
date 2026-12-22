package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.hasPartialMappedLakeArea
import com.ryaneid.atlascraft.nativev2.domain.knownElevationSource
import java.text.NumberFormat
import kotlinx.coroutines.delay

internal enum class GeographyVisit { REFERENCE, STUDY, LOOKUP }
internal const val STUDY_DWELL_MILLIS = 5_000L

@Composable
internal fun ForegroundStudyCredit(key: Any?, enabled: Boolean, save: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val onSave by rememberUpdatedState(save)
    LaunchedEffect(owner, key, enabled) {
        if (key == null || !enabled) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(STUDY_DWELL_MILLIS)
            onSave()
        }
    }
}

internal fun visibleGeographySkills(
    feature: GeographyFeature, showsMap: Boolean, showsFacts: Boolean, showsRankedHeight: Boolean,
): Set<String> = buildSet {
    val prefix = "feature." + feature.id + "."
    add(prefix + "identity")
    if (showsMap) add(prefix + "location")
    if (feature.category == "Wonders" && !feature.region.isNullOrBlank()) add(prefix + "place")
    if (feature.elevationM != null && (showsFacts || showsRankedHeight)) add(prefix + "elevation")
    if (showsFacts && feature.lengthKm != null) add(prefix + "length")
    if (showsFacts && feature.mappedAreaKm2 != null) add(prefix + "mappedArea")
}

@Composable
internal fun StudyMapActions(openArea: (() -> Unit)?, areaLabel: String, openFacts: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically) {
        if (openArea != null) Button(onClick = openArea, modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)) {
            Text(areaLabel)
        }
        OutlinedButton(onClick = openFacts, modifier = Modifier
            .then(if (openArea != null) Modifier.weight(1f) else Modifier)
            .heightIn(min = 48.dp)) { Text("Facts") }
    }
}

private class GeographyFactsContent(val bullets: List<String>, val browserLabel: String?, val browserUrl: String?)

private fun geographyFactsContent(feature: GeographyFeature, format: NumberFormat): GeographyFactsContent {
    if (feature.id == "waterfall-niagara") return GeographyFactsContent(
        listOf(
            "Niagara Falls sits on the Ontario–New York border.",
            "It has three waterfalls: Horseshoe, American and Bridal Veil.",
            "Horseshoe Falls is 57 m high, the tallest of the three.",
            "The Niagara River carries water from Lake Erie to Lake Ontario.",
        ),
        "Niagara Parks source (internet) ↗",
        "https://www.niagaraparks.com/media/2023/01/2022-23_NP_Study-Guide_EN_FINAL_Pages.pdf#page=5",
    )
    val facts = buildList {
        feature.fact?.takeIf(String::isNotBlank)?.let(::add)
        val place = listOfNotNull(feature.region, feature.continent).filter(String::isNotBlank).distinct()
        if (place.isNotEmpty()) add("Location: " + place.joinToString(" · "))
        feature.elevationM?.let { height ->
            val label = if (feature.id == "mountain-peaks-1159105715") "8,848.86" else format.format(height)
            add("Elevation: " + label + " m")
        }
        feature.lengthKm?.let { add("Length: " + format.format(it) + " km") }
        feature.mappedAreaKm2?.let { area ->
            val name = if (feature.hasPartialMappedLakeArea) "Mapped area (one part)" else "Approximate mapped area"
            add(name + ": " + format.format(area) + " km²")
        }
        feature.collection?.takeIf(String::isNotBlank)?.let { add("Collection: " + it) }
    }.distinct()
    val link = listOfNotNull(feature.knownElevationSource?.url, feature.source,
        feature.sourcedOutline?.referenceSource, feature.coordinateSource, feature.fieldSection?.source,
        feature.sourcedOutline?.source).firstOrNull { it.startsWith("https://") }
    return GeographyFactsContent(facts, if (link == null) null else "Open source (internet) ↗", link)
}

@Composable
internal fun GeographyFacts(
    feature: GeographyFeature, format: NumberFormat, modifier: Modifier = Modifier,
) {
    val content = remember(feature, format) { geographyFactsContent(feature, format) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Key facts", style = MaterialTheme.typography.titleLarge)
                if (content.bullets.isEmpty()) Text("No extra facts are available offline for this place.")
                for (fact in content.bullets) StudyFactBullet(fact)
            }
        }
        if (content.browserUrl != null && content.browserLabel != null) {
            StudySourceLink(content.browserLabel, content.browserUrl)
        }
    }
}

@Composable
internal fun StudySourceLink(label: String, url: String) {
    val browser = LocalUriHandler.current
    var couldNotOpen by remember(url) { mutableStateOf(false) }
    OutlinedButton(onClick = {
        couldNotOpen = runCatching { browser.openUri(url) }.isFailure
    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )) { Text(label) }
    if (couldNotOpen) Text("No browser could open the source.", style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun StudyFactBullet(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("\u2022", color = MaterialTheme.colorScheme.primary)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

internal fun Modifier.studyViewport(minimum: Float, shown: (Boolean) -> Unit): Modifier =
    onGloballyPositioned { position ->
        shown(position.size.height > 0 && position.boundsInWindow().height >= position.size.height * minimum)
    }
