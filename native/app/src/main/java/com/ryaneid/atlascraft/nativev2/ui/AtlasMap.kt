package com.ryaneid.atlascraft.nativev2.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.AtlasFeatureMarker
import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.PracticeLocation
import com.ryaneid.atlascraft.nativev2.domain.RiverTrace
import com.ryaneid.atlascraft.nativev2.domain.normalize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AtlasMapState {
    var scope by mutableStateOf("")
        private set
    var frame by mutableStateOf<MapFrame?>(null)
    var selected by mutableStateOf<String?>(null)

    fun chooseScope(value: String) {
        if (scope == value) return
        scope = value
        frame = null
        selected = null
    }
}

data class MapHighlights(
    val selection: String? = null,
    val correct: String? = null,
    val incorrect: String? = null,
    val found: Set<String> = emptySet(),
    val missed: Set<String> = emptySet(),
)

@Composable
fun QuizMap(
    geometry: AtlasGeometry,
    scopes: Set<String>,
    countries: List<Country>,
    highlights: MapHighlights,
    focusCodes: Set<String> = emptySet(),
    viewport: Modifier? = null,
    keepScope: Boolean = false,
    showZoomControls: Boolean = true,
    onSelect: (String) -> Unit,
) {
    val visible = remember(countries, scopes) {
        countries.filter { country -> scopes.isEmpty() || scopes.any(country::inScope) }
    }
    val allowed = remember(visible) { visible.mapTo(mutableSetOf()) { it.code } }
    val tint = remember(countries) {
        val regions = countries.map { it.continent }.distinct()
        countries.associate { it.code to regions.indexOf(it.continent) }
    }
    val effectiveScopes = remember(scopes, focusCodes, countries) {
        if (scopes.isNotEmpty() || focusCodes.isEmpty()) scopes
        else if (countries.filter { it.code in focusCodes }.all { it.continent == "Oceania" }) setOf("c:Oceania")
        else scopes
    }
    val focus = remember(geometry, effectiveScopes, focusCodes) {
        focusCodes.takeIf { it.isNotEmpty() }?.let(geometry.scene(effectiveScopes)::focusedFrame)
    }
    var frame by remember(effectiveScopes, focus) { mutableStateOf<MapFrame?>(null) }
    val windowSize = LocalWindowInfo.current.containerSize
    val landscape = windowSize.width > windowSize.height
    ReferenceMap(
        geometry, effectiveScopes, tint, allowed, highlights, { frame }, { frame = it },
        onSelect = { code -> if (code != null) onSelect(code) },
        modifier = viewport ?: Modifier.fillMaxWidth().aspectRatio(if (landscape || effectiveScopes.isEmpty() && focus == null) 1.8f else 1.25f),
        focusFrame = focus,
        keepScope = keepScope,
        showZoomControls = showZoomControls,
        regionPicker = {
            if (showZoomControls && !keepScope && (focus != null || effectiveScopes.isNotEmpty())) {
                TextButton(onClick = { frame = geometry.frame(if (geometry.usesPacific(effectiveScopes)) setOf("c:Oceania") else emptySet()) },
                    colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(if (geometry.usesPacific(effectiveScopes)) "Full Pacific" else "Full world")
                }
            }
        },
    )
}

private data class RegionOption(val key: String, val label: String)

@Composable
internal fun MasteryCanvas(
    geometry: AtlasGeometry, scope: String, eligible: Set<String>, colors: Map<String, Color>, selected: String?,
    onSelect: (String?) -> Unit,
) {
    val scopes = remember(scope) { setOf(scope).filter(String::isNotBlank).toSet() }
    val focus = remember(geometry, scopes, eligible) {
        if (scopes.isEmpty() && eligible.isNotEmpty() && eligible.size < geometry.world.countries.size) {
            geometry.world.focusedFrame(eligible)
        } else null
    }
    var frame by remember(scope, focus) { mutableStateOf<MapFrame?>(null) }
    ReferenceMap(geometry, scopes, emptyMap(), eligible, MapHighlights(), { frame }, { frame = it }, onSelect,
        Modifier.fillMaxWidth().aspectRatio(if (scope.isEmpty() && focus == null) 1.65f else 1.25f),
        focusFrame = focus, countryTint = colors, regionPicker = {})
}

@Composable
fun CountryOutline(geometry: AtlasGeometry, code: String) {
    val path = remember(geometry, code) {
        geometry.scene(emptySet()).countries.firstOrNull { it.code == code }?.polygon?.androidPath()
    } ?: return
    val color = MaterialTheme.colorScheme.primary.toArgb()
    val paint = remember(color) { Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color } }
    val bounds = remember(path) { android.graphics.RectF().also { path.computeBounds(it, true) } }
    Canvas(Modifier.fillMaxWidth().aspectRatio(2f).semantics { contentDescription = "Country silhouette" }) {
        val scale = minOf(size.width * 0.8f / bounds.width(), size.height * 0.8f / bounds.height())
        if (scale.isFinite() && scale > 0f) drawIntoCanvas { canvas ->
            canvas.nativeCanvas.save()
            canvas.nativeCanvas.translate(size.width / 2, size.height / 2)
            canvas.nativeCanvas.scale(scale, scale)
            canvas.nativeCanvas.translate(-bounds.centerX(), -bounds.centerY())
            canvas.nativeCanvas.drawPath(path, paint)
            canvas.nativeCanvas.restore()
        }
    }
}

@Composable
fun GeographyMap(
    geometry: AtlasGeometry, countries: List<Country>, overlay: GeographyShape, pacific: Boolean,
    river: Boolean = false, terrain: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f), showOverviewControl: Boolean = false,
    animateFocus: Boolean = false,
    boundedRegion: Boolean = false,
    localGeometry: Boolean = false,
    outlineCategory: String? = null,
    showZoomControls: Boolean = true,
    openMapCredit: (() -> Unit)? = null,
) {
    val scopes = if (pacific) setOf("c:Oceania") else emptySet()
    val tint = remember(countries) {
        val regions = countries.map { it.continent }.distinct()
        countries.associate { it.code to regions.indexOf(it.continent) }
    }
    val allowed = remember(countries, pacific) {
        countries.filter { !pacific || it.continent == "Oceania" }.mapTo(mutableSetOf()) { it.code }
    }
    var frame by remember(overlay, pacific) { mutableStateOf<MapFrame?>(null) }
    ReferenceMap(geometry, scopes, tint, allowed, MapHighlights(), { frame }, { frame = it }, {},
        modifier, overlay = overlay, waterOverlay = river, terrainOverlay = terrain,
        animateFocus = animateFocus, keepScope = boundedRegion,
        localGeometry = localGeometry, outlineCategory = outlineCategory,
        showZoomControls = showZoomControls, openMapCredit = openMapCredit, regionPicker = {
            if (showOverviewControl) TextButton(
                colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                onClick = { frame = geometry.frame(scopes) },
            ) { Text(if (pacific) "Full Pacific" else "Full world") }
        })
}

@Composable
internal fun RiverAtlasMap(
    geometry: AtlasGeometry, features: List<GeographyFeature>, selected: String?, terrain: Boolean = false,
    regionScope: String = "", regionCountries: Set<String> = emptySet(), select: (String) -> Unit,
) {
    val scopes = setOf(regionScope).filter(String::isNotBlank).toSet()
    val projection = if (geometry.usesPacific(scopes)) 1 else 0
    val rivers by key(features, projection) { produceState<List<RiverTrace>?>(null) {
        value = withContext(Dispatchers.Default) {
            features.map { feature ->
                val shape = feature.maps.getOrElse(projection) { feature.maps.first() }
                RiverTrace(feature.id, shape.path, shape.anchor, shape.frame, requiresOsmAttribution = shape.requiresOsmAttribution)
            }
        }
    } }
    val traces = rivers
    if (traces == null) {
        Text(if (terrain) "Preparing range outlines." else "Preparing river courses.")
        return
    }
    var frame by remember(regionScope) { mutableStateOf<MapFrame?>(null) }
    val featureFrames = remember(features, projection) { features.associate { feature ->
        feature.id to feature.maps.getOrElse(projection) { feature.maps.first() }.frame
    } }
    val selectedFrame = featureFrames[selected]
    ReferenceMap(geometry, scopes, emptyMap(), emptySet(), MapHighlights(),
        { frame }, { frame = it }, { code ->
            if (code != null) {
                select(code)
                frame = featureFrames[code]
            }
        },
        Modifier.fillMaxWidth().aspectRatio(1.35f), rivers = traces, selectedRiver = selected, terrainOverlay = terrain,
        focusFrame = selectedFrame ?: geometry.frameWithRegionalTargets(scopes, regionCountries).takeIf { scopes.isNotEmpty() },
        keepScope = selectedFrame != null || scopes.isNotEmpty(),
        regionPicker = {
            if (selectedFrame != null) TextButton(onClick = { frame = selectedFrame },
                colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text(if (terrain) "Fit selected range" else "Fit selected river")
            }
        })
}

@Composable
fun PracticeLocationMap(
    geometry: AtlasGeometry, countries: List<Country>, locations: List<PracticeLocation>,
    correct: String?, incorrect: String?,
    terrain: Boolean = false, modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
    boundedRegion: Boolean = terrain,
    select: (String) -> Unit,
) {
    val tint = remember(countries) {
        val regions = countries.map { it.continent }.distinct()
        countries.associate { it.code to regions.indexOf(it.continent) }
    }
    var frame by remember(locations) { mutableStateOf<MapFrame?>(null) }
    ReferenceMap(geometry, emptySet(), tint, tint.keys, MapHighlights(correct = correct, incorrect = incorrect),
        { frame }, { frame = it }, { if (it != null) select(it) },
        modifier, locations = locations, terrainOverlay = terrain, keepScope = boundedRegion, regionPicker = {})
}

internal fun Country.inScope(scope: String): Boolean {
    return com.ryaneid.atlascraft.nativev2.domain.StudyRegion.fromKey(scope)?.contains(this) == true
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun AtlasMapPanel(
    map: MapContent,
    countries: List<Country>,
    state: AtlasMapState,
    retry: () -> Unit,
    openDetails: (Country) -> Unit,
    toggleFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = false,
    startPractice: ((Country) -> Unit)? = null,
    addToSet: ((Country) -> Unit)? = null,
    geographicFeatures: List<GeographyFeature> = emptyList(),
    openFeature: (String) -> Unit = {},
    selectedLayer: String? = null,
    showHeader: Boolean = true,
) {
    val geometry = map.geometry
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (geometry == null) {
            Text(if (map.failed) "AtlasCraft couldn’t open the bundled map." else "Opening the map…")
            if (map.failed) TextButton(onClick = retry) { Text("Retry map") }
            return@Column
        }
        val options = remember(countries) {
            buildList {
                add(RegionOption("", "World (${countries.size})"))
                for ((continent, members) in countries.groupBy { it.continent }) {
                    add(RegionOption("c:$continent", "$continent (${members.size})"))
                    if (members.map { it.subregion }.distinct().size > 1) {
                        members.groupBy { it.subregion }.forEach { (subregion, regionCountries) ->
                            add(RegionOption("r:$continent|$subregion", "$subregion (${regionCountries.size})"))
                        }
                    }
                }
            }
        }
        val scope = state.scope
        val scopes = remember(scope) { if (scope.isEmpty()) emptySet() else setOf(scope) }
        val visible = remember(countries, scope) { countries.filter { it.inScope(scope) } }
        val labels = remember(countries) { countries.associateBy { it.code } }
        val paletteIndex = remember(countries, scope) {
            val regions = if (scope.isEmpty()) countries.map { it.continent }
                else countries.filter { it.continent == visible.firstOrNull()?.continent }.map { it.subregion }
            regions.distinct().withIndex().associate { (index, label) -> label to index }
        }
        val tint = remember(labels, paletteIndex, scope) {
            labels.mapValues { (_, country) ->
                paletteIndex[if (scope.isEmpty()) country.continent else country.subregion] ?: 0
            }
        }
        val eligible = remember(visible) { visible.mapTo(mutableSetOf()) { it.code } }
        val pacific = geometry.usesPacific(scopes)
        val layerFeatures = remember(geographicFeatures, selectedLayer, geometry, scope) {
            if (selectedLayer == null) geographicFeatures else geographicFeatures.filter {
                atlasLayerMatches(it, selectedLayer) && atlasFeatureInScope(it, geometry, scope)
            }
        }
        val traces = remember(layerFeatures, pacific, selectedLayer) {
            if (selectedLayer == "Countries") emptyList() else layerFeatures.mapNotNull { feature ->
                val shape = feature.maps.getOrNull(if (pacific) 1 else 0) ?: return@mapNotNull null
                val trace = shape.overview ?: shape
                if (trace.path.isBlank()) null
                else RiverTrace(feature.id, trace.path, shape.anchor, trace.frame, feature.category, trace.requiresOsmAttribution)
            }
        }
        val markers = remember(layerFeatures, pacific, selectedLayer) {
            layerFeatures.mapNotNull { feature ->
                if (selectedLayer == null && feature.category !in atlasMarkerCategories) return@mapNotNull null
                val point = feature.maps.getOrNull(if (pacific) 1 else 0)?.anchor ?: return@mapNotNull null
                AtlasFeatureMarker(feature.id, feature.name, feature.category, point,
                    featured = geographicExpedition(feature.id) != null, catalogOnly = feature.catalogOnly)
            }.sortedWith(compareByDescending<AtlasFeatureMarker> { it.featured }.thenBy { it.catalogOnly }.thenBy { it.id })
        }
        val mapSize = if (fullScreen) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth().aspectRatio(4f / 3f)
        if (showHeader) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (fullScreen || LocalDensity.current.fontScale >= 1.5f) "Map" else "Explore the map",
                style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = toggleFullScreen) { Text(if (fullScreen) "Exit full screen" else "Full screen") }
        }
        val countryLayer = selectedLayer == null || selectedLayer == "Countries"
        val selected = if (countryLayer) labels[state.selected] else null
        val useMapOverlay = fullScreen && !showHeader
        Box(mapSize) {
            ReferenceMap(
                geometry, scopes, tint, if (countryLayer) eligible else emptySet(),
                MapHighlights(selection = selected?.code),
                readFrame = { state.frame }, writeFrame = { state.frame = it },
                onSelect = { if (countryLayer) state.selected = it },
                modifier = Modifier.matchParentSize(),
                rivers = traces, terrainOverlay = selectedLayer == "Mountain ranges",
                featureMarkers = markers, onFeature = openFeature,
                atlasTraceLayer = selectedLayer != null,
            ) {
                AtlasRegionPicker(options, scope, state::chooseScope)
            }
            if (useMapOverlay && selected != null) {
                Button(
                    onClick = { openDetails(selected) },
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).widthIn(max = 240.dp)
                        .sizeIn(minHeight = 48.dp),
                    colors = mapControlColors(),
                ) {
                    Text("${selected.name} details", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (useMapOverlay) return@Column
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            if (selected == null) Text(
                when {
                    selectedLayer == null -> "Tap a country, or zoom in to find places."
                    selectedLayer == "Countries" -> "Tap a country to see its details."
                    traces.isNotEmpty() -> "Tap a colored outline or use the list to explore this layer."
                    markers.isNotEmpty() -> "Zoom in to reveal places, or open one from the list."
                    else -> "No mapped features for this layer in the selected region. Try a wider region."
                },
                Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.bodySmall,
            )
            else {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CountryFlag(selected.code, Modifier.size(54.dp, 36.dp), "Flag of ${selected.name}")
                    Column(Modifier.weight(1f)) {
                        Text(selected.name, style = MaterialTheme.typography.titleMedium)
                        Text("${selected.capital} · ${selected.subregion}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { openDetails(selected) }) { Text("Details") }
                }
                if (startPractice != null || addToSet != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (startPractice != null) TextButton(onClick = { startPractice(selected) }) { Text("Practice") }
                    if (addToSet != null) TextButton(onClick = { addToSet(selected) }) { Text("Add to set") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AtlasRegionPicker(options: List<RegionOption>, scope: String, choose: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    Button(onClick = { query = ""; open = true }, modifier = Modifier.sizeIn(minHeight = 48.dp),
        colors = mapControlColors()) { Text(options.firstOrNull { it.key == scope }?.label ?: "Region") }
    if (open) ModalBottomSheet(onDismissRequest = { open = false }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.78f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Choose map region", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                label = { Text("Find a region") }, singleLine = true)
            val term = normalize(query)
            val visible = remember(options, term) {
                options.filter { normalize(it.label).contains(term) ||
                    it.key.startsWith("r:") && normalize(it.key.substringAfter(':').substringBefore('|')).contains(term) }
            }
            if (visible.isEmpty()) Text("No matching regions. Try a continent or shorter name.")
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(visible, key = { it.key }) { option ->
                    FilterChip(selected = scope == option.key, onClick = { choose(option.key); open = false },
                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp),
                        label = { Text(option.label, Modifier.padding(vertical = 7.dp)) })
                }
            }
        }
    }
}

private val atlasMarkerCategories = setOf("Rivers", "Lakes and reservoirs", "Oceans", "Seas",
    "Mountain ranges", "Mountain peaks", "Volcanoes", "Waterfalls", "Deserts", "Wonders", "Cities",
    "Landmarks", "World Heritage", "Polar regions")
