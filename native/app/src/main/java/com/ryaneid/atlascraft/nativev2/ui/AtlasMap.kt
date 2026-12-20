package com.ryaneid.atlascraft.nativev2.ui

import android.graphics.Paint
import android.graphics.Path
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.normalize
import com.ryaneid.atlascraft.nativev2.domain.AtlasFeatureMarker
import com.ryaneid.atlascraft.nativev2.domain.AtlasMarkerIndex
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPolygon
import com.ryaneid.atlascraft.nativev2.domain.MapScene
import java.util.WeakHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.RiverTrace
import com.ryaneid.atlascraft.nativev2.domain.hitRiver
import com.ryaneid.atlascraft.nativev2.domain.PracticeLocation
import com.ryaneid.atlascraft.nativev2.domain.markerFrame
import com.ryaneid.atlascraft.nativev2.domain.geographyCameraFrame
import com.ryaneid.atlascraft.nativev2.domain.mapRenderTolerance
import com.ryaneid.atlascraft.nativev2.domain.mapRenderTolerances
import com.ryaneid.atlascraft.nativev2.domain.simplifiedRenderRing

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
        regionPicker = {
            if (focus != null || effectiveScopes.isNotEmpty()) {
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
        animateFocus = animateFocus, regionPicker = {
            if (showOverviewControl) TextButton(
                colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                onClick = { frame = geometry.frame(scopes) },
            ) { Text(if (pacific) "Full Pacific" else "Full world") }
        })
}

@Composable
internal fun RiverAtlasMap(
    geometry: AtlasGeometry, features: List<GeographyFeature>, selected: String?, terrain: Boolean = false,
    select: (String) -> Unit,
) {
    val rivers by key(features) { produceState<List<RiverTrace>?>(null) {
        value = withContext(Dispatchers.Default) {
            features.map { feature ->
                val shape = feature.maps.first()
                RiverTrace(feature.id, shape.path, shape.anchor, shape.frame)
            }
        }
    } }
    val traces = rivers
    if (traces == null) {
        Text(if (terrain) "Preparing range outlines." else "Preparing river courses.")
        return
    }
    var frame by remember { mutableStateOf<MapFrame?>(null) }
    val featureFrames = remember(features) { features.associate { it.id to it.maps.first().frame } }
    val selectedFrame = featureFrames[selected]
    ReferenceMap(geometry, emptySet(), emptyMap(), emptySet(), MapHighlights(),
        { frame }, { frame = it }, { code ->
            if (code != null) {
                select(code)
                frame = featureFrames[code]
            }
        },
        Modifier.fillMaxWidth().aspectRatio(1.35f), rivers = traces, selectedRiver = selected, terrainOverlay = terrain,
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
    select: (String) -> Unit,
) {
    val tint = remember(countries) {
        val regions = countries.map { it.continent }.distinct()
        countries.associate { it.code to regions.indexOf(it.continent) }
    }
    var frame by remember(locations) { mutableStateOf<MapFrame?>(null) }
    ReferenceMap(geometry, emptySet(), tint, tint.keys, MapHighlights(correct = correct, incorrect = incorrect),
        { frame }, { frame = it }, { if (it != null) select(it) },
        modifier, locations = locations, terrainOverlay = terrain, regionPicker = {})
}

internal fun Country.inScope(scope: String): Boolean {
    return scope.isEmpty() || scope == "c:$continent" || scope == "r:$continent|$subregion"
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
        val showTraces = selectedLayer == "Mountain ranges" || selectedLayer == "Rivers" ||
            selectedLayer == "Major rivers with reference lengths"
        val traces = remember(layerFeatures, pacific, showTraces) {
            if (!showTraces) emptyList() else layerFeatures.mapNotNull { feature ->
                val shape = feature.maps.getOrNull(if (pacific) 1 else 0) ?: return@mapNotNull null
                if (shape.path.isBlank()) null else RiverTrace(feature.id, shape.path, shape.anchor, shape.frame)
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
        val selected = labels[state.selected]
        val useMapOverlay = fullScreen && !showHeader
        Box(mapSize) {
            ReferenceMap(
                geometry, scopes, tint, eligible, MapHighlights(selection = state.selected),
                readFrame = { state.frame }, writeFrame = { state.frame = it },
                onSelect = { id ->
                    if (traces.isEmpty()) state.selected = id else id?.let(openFeature)
                },
                modifier = Modifier.matchParentSize(),
                rivers = traces, terrainOverlay = selectedLayer == "Mountain ranges",
                featureMarkers = markers, onFeature = openFeature,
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

@Composable
private fun mapControlColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun ReferenceMap(
    geometry: AtlasGeometry,
    scopes: Set<String>,
    tint: Map<String, Int>,
    eligible: Set<String>,
    highlights: MapHighlights,
    readFrame: () -> MapFrame?,
    writeFrame: (MapFrame?) -> Unit,
    onSelect: (String?) -> Unit,
    modifier: Modifier,
    overlay: GeographyShape? = null,
    waterOverlay: Boolean = false,
    terrainOverlay: Boolean = false,
    rivers: List<RiverTrace> = emptyList(),
    selectedRiver: String? = null,
    focusFrame: MapFrame? = null,
    countryTint: Map<String, Color> = emptyMap(),
    locations: List<PracticeLocation> = emptyList(),
    animateFocus: Boolean = false,
    featureMarkers: List<AtlasFeatureMarker> = emptyList(),
    onFeature: (String) -> Unit = {},
    regionPicker: @Composable () -> Unit,
) {
    val scene = remember(geometry, scopes) { geometry.scene(scopes) }
    val cachedPaths by key(scene) { produceState<PreparedMapPaths?>(null) {
        value = withContext(Dispatchers.Default) { preparedPaths(scene) }
    } }
    val linePaths by key(overlay, rivers, locations) { produceState<OverlayPaths?>(null) {
        value = if (overlay == null && rivers.isEmpty() && locations.isEmpty()) OverlayPaths(null, emptyList(), emptyList())
        else withContext(Dispatchers.Default) {
            fun path(svg: String?): Path? = svg?.takeIf(String::isNotBlank)?.let {
                PathParser().parsePathString(it).toPath().asAndroidPath()
            }
            OverlayPaths(path(overlay?.path), rivers.map { path(it.path) }, locations.map { path(it.shape.path) })
        }
    } }
    val prepared = cachedPaths
    val outlines = linePaths
    if (prepared == null || outlines == null) {
        Box(modifier.clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center) { Text("Preparing map…") }
        return
    }
    val overlayPath = outlines.detail
    val initial = remember(geometry, scopes, overlay, overlayPath, locations, focusFrame, eligible) {
        focusFrame ?: overlay?.let { shape ->
            val rect = android.graphics.RectF()
            overlayPath?.computeBounds(rect, true)
            if (rect.isEmpty) shape.frame else {
                val padX = (rect.width() * 0.11f).coerceAtLeast(3.5f)
                val padY = (rect.height() * 0.11f).coerceAtLeast(3.5f)
                MapFrame(rect.left - padX, rect.top - padY, rect.width() + padX * 2f, rect.height() + padY * 2f)
            }
        } ?: markerFrame(locations) ?: geometry.frameWithRegionalTargets(scopes, eligible)
    }
    val riverPaths = outlines.rivers
    val practicePaths = outlines.practice
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.24f
    val colors = remember(dark) { MapColors(dark) }
    val control = rememberUpdatedState(onSelect)
    val featureControl = rememberUpdatedState(onFeature)
    val worldWidth = remember(geometry) { geometry.frame(emptySet()).width }
    val markerIndex = remember(featureMarkers) { AtlasMarkerIndex(featureMarkers) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val startFrame = remember(geometry, scopes, animateFocus) { if (animateFocus) geometry.frame(scopes) else null }
    val arrival = remember(startFrame, initial) { Animatable(if (startFrame == null) 1f else 0f) }
    var interrupted by remember(arrival) { mutableStateOf(false) }
    LaunchedEffect(arrival, interrupted, measuredSize.width > 0) {
        if (!interrupted && measuredSize.width > 0 && arrival.value < 1f)
            arrival.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
    }
    fun visibleFrame(aspect: Float): MapFrame {
        readFrame()?.let { return it.fit(aspect) }
        val target = initial.fit(aspect)
        return if (startFrame != null && !interrupted && arrival.value < 1f) {
            geographyCameraFrame(startFrame.fit(aspect), target, arrival.value)
        } else target
    }
    fun frame(width: Int, height: Int) = visibleFrame(width.toFloat() / height)
    fun chooseFrame(value: MapFrame?) {
        if (startFrame != null && !interrupted) interrupted = true
        writeFrame(value)
    }
    fun zoom(factor: Float) {
        if (measuredSize.width > 0 && measuredSize.height > 0) {
            chooseFrame(frame(measuredSize.width, measuredSize.height).zoom(factor, 0.5f, 0.5f))
        }
    }
    Box(modifier.clip(RoundedCornerShape(17.dp)).background(colors.sea).onSizeChanged { measuredSize = it }) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = when {
                        rivers.isNotEmpty() && terrainOverlay -> "Mountain range map. Use the linked list to select a range."
                        rivers.isNotEmpty() -> "River map. Use the linked list to select a river."
                        terrainOverlay && overlay != null -> "Focused terrain map"
                        waterOverlay -> "River or lake map"
                        overlay != null -> "Focused geography map"
                        locations.isNotEmpty() -> "Physical location markers"
                        geometry.usesPacific(scopes) -> "Pacific country map"
                        else -> "World country map"
                    }
                }
                .pointerInput(scene, eligible, initial, locations, rivers, featureMarkers) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var moving = false
                        var pinch = false
                        var moved = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.any { it.isConsumed }) break
                            val count = event.changes.count { it.pressed }
                            val width = size.width
                            val height = size.height
                            if (width <= 0 || height <= 0) break
                            val current = frame(width, height)
                            if (count == 0) {
                                if (!moving && !pinch) {
                                    val point = current.at(down.position.x / width, down.position.y / height)
                                    if (featureMarkers.isNotEmpty()) {
                                        val radius = 15.dp.toPx() * current.width / width
                                        val marker = markerIndex.visible(current, worldWidth, width, 54.dp.toPx())
                                            .minByOrNull { it.point.distanceSquared(point) }
                                        if (marker != null && marker.point.distanceSquared(point) <= radius * radius) {
                                            featureControl.value(marker.id)
                                            break
                                        }
                                    }
                                    val hit = if (rivers.isNotEmpty()) {
                                        hitRiver(rivers, point, 12.dp.toPx() * current.width / width)
                                    } else if (locations.isEmpty()) {
                                        scene.hit(point, 10.5.dp.toPx() * current.width / width, eligible)
                                    } else {
                                        val radius = 20.dp.toPx() * current.width / width
                                        locations.minByOrNull { it.shape.anchor.distanceSquared(point) }
                                            ?.takeIf { it.shape.anchor.distanceSquared(point) <= radius * radius }?.value
                                    }
                                    control.value(hit)
                                }
                                break
                            }
                            val pan = event.calculatePan()
                            moved += pan
                            if (count >= 2) {
                                pinch = true
                                val focus = event.calculateCentroid(useCurrent = false)
                                val scale = event.calculateZoom()
                                if (focus != Offset.Unspecified && scale.isFinite() && scale > 0) {
                                    chooseFrame(current.zoom(1 / scale, focus.x / width, focus.y / height)
                                        .pan(pan.x / width, pan.y / height))
                                }
                            } else if (moving || pinch || moved.getDistance() > viewConfiguration.touchSlop) {
                                val delta = if (!moving && !pinch) moved else pan
                                moving = true
                                chooseFrame(current.pan(delta.x / width, delta.y / height))
                            }
                            if (moving || pinch) event.changes.forEach { it.consume() }
                        }
                    }
                }
                .pointerInput(initial) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type != PointerEventType.Scroll || size.width <= 0 || size.height <= 0) continue
                            val change = event.changes.firstOrNull() ?: continue
                            val scroll = change.scrollDelta.y
                            if (scroll == 0f || change.isConsumed) continue
                            val current = frame(size.width, size.height)
                            val next = current.zoom(
                                if (scroll > 0f) 1.25f else 0.8f,
                                change.position.x / size.width, change.position.y / size.height,
                            )
                            chooseFrame(next)
                            change.consume()
                        }
                    }
                },
        ) {
            if (size.width <= 0 || size.height <= 0) return@Canvas
            val viewport = visibleFrame(size.width / size.height)
            val scale = size.width / viewport.width
            val detail = mapRenderTolerances.indexOf(mapRenderTolerance(scale))
            val border = 0.6.dp.toPx() / scale
            val dot = 3.5.dp.toPx() / scale
            val ring = 16.dp.toPx() / scale
            drawIntoCanvas { canvas ->
                val target = canvas.nativeCanvas
                target.save()
                try {
                    target.scale(scale, scale)
                    target.translate(-viewport.x, -viewport.y)
                    fun fill(color: Color) {
                        paint.style = Paint.Style.FILL
                        paint.color = color.toArgb()
                    }
                    fun outline(color: Color, stroke: Float) {
                        paint.style = Paint.Style.STROKE
                        paint.color = color.toArgb()
                        paint.strokeWidth = stroke
                    }
                    fun paintPath(path: Path, color: Color) {
                        fill(color)
                        target.drawPath(path, paint)
                        outline(colors.line, border)
                        target.drawPath(path, paint)
                    }
                    // Keep source paths and hit rules exact. Avoid submitting off-screen shapes for
                    // tessellation on every drag/pinch frame. Padding retains boundary strokes.
                    for (shape in prepared.backdrop) {
                        if (viewport.overlaps(shape.bounds, border)) paintPath(shape.atDetail(detail), colors.context)
                    }
                    for ((index, country) in scene.countries.withIndex()) {
                        val shape = prepared.countries[index] ?: continue
                        if (!viewport.overlaps(shape.bounds, border)) continue
                        paintPath(shape.atDetail(detail), when {
                            country.code == highlights.correct || country.code in highlights.found -> colors.correct
                            country.code == highlights.incorrect || country.code in highlights.missed -> colors.incorrect
                            country.code == highlights.selection -> colors.selected
                            country.code in eligible -> countryTint[country.code] ?: colors.regions[tint[country.code] ?: 0]
                            else -> colors.outside
                        })
                    }
                    for (country in scene.countries) if (country.hasDot && country.code in eligible &&
                        viewport.overlaps(MapFrame(country.anchor.x, country.anchor.y, 0f, 0f), dot)) {
                        fill(when {
                            country.code == highlights.correct || country.code in highlights.found -> colors.correct
                            country.code == highlights.incorrect || country.code in highlights.missed -> colors.incorrect
                            country.code == highlights.selection -> colors.selected
                            else -> countryTint[country.code] ?: colors.dot
                        })
                        target.drawCircle(country.anchor.x, country.anchor.y, dot, paint)
                    }
                    val hintedCode = highlights.correct ?: highlights.selection
                    scene.countries.firstOrNull { it.code == hintedCode && it.needsRing }?.let { country ->
                        outline(colors.ring, 3.dp.toPx() / scale)
                        target.drawCircle(country.anchor.x, country.anchor.y, ring, paint)
                    }
                    fun paintRiver(path: Path?, anchorX: Float, anchorY: Float, isSelected: Boolean, closed: Boolean = false) {
                        val width = (if (isSelected) 3.4f else 1.35f).dp.toPx() / scale
                        val line = if (terrainOverlay) colors.terrainLine else colors.waterLine
                        val focus = if (terrainOverlay) colors.terrainFocus else colors.waterFocus
                        if (path == null) {
                            fill(line)
                            target.drawCircle(anchorX, anchorY, 4.dp.toPx() / scale, paint)
                        } else {
                            if (closed) {
                                fill(line.copy(alpha = if (isSelected) 0.28f else 0.16f))
                                target.drawPath(path, paint)
                            }
                            paint.strokeCap = Paint.Cap.ROUND
                            paint.strokeJoin = Paint.Join.ROUND
                            outline(colors.waterCasing, width + 1.4.dp.toPx() / scale)
                            target.drawPath(path, paint)
                            outline(if (isSelected) focus else line, width)
                            target.drawPath(path, paint)
                        }
                    }
                    var highlightedRiver = -1
                    rivers.forEachIndexed { index, river ->
                        if (river.bounds?.let { !viewport.overlaps(it, 8.dp.toPx() / scale) } == true) return@forEachIndexed
                        if (river.id == selectedRiver) highlightedRiver = index
                        else paintRiver(riverPaths[index], river.anchor.x, river.anchor.y, false, river.path.endsWith('Z'))
                    }
                    if (highlightedRiver >= 0) {
                        val river = rivers[highlightedRiver]
                        paintRiver(riverPaths[highlightedRiver], river.anchor.x, river.anchor.y, true, river.path.endsWith('Z'))
                    }
                    if (overlay != null) {
                        if (waterOverlay || terrainOverlay) {
                            paintRiver(overlayPath, overlay.anchor.x, overlay.anchor.y, true, overlay.path.endsWith('Z'))
                        } else if (overlayPath != null) {
                            if (overlay.path.endsWith('Z')) {
                                fill(colors.selected.copy(alpha = 0.33f))
                                target.drawPath(overlayPath, paint)
                            }
                            outline(colors.ring, 2.6.dp.toPx() / scale)
                            target.drawPath(overlayPath, paint)
                        } else {
                            fill(colors.selected)
                            target.drawCircle(overlay.anchor.x, overlay.anchor.y, 5.dp.toPx() / scale, paint)
                            outline(colors.ring, 2.dp.toPx() / scale)
                            target.drawCircle(overlay.anchor.x, overlay.anchor.y, 7.dp.toPx() / scale, paint)
                        }
                    }
                    locations.forEachIndexed { index, location ->
                        val path = practicePaths[index]
                        if (path != null) {
                            paintRiver(path, location.shape.anchor.x, location.shape.anchor.y, false, location.shape.path.endsWith('Z'))
                        }
                    }
                    for ((value, label, shape) in locations) {
                        val point = shape.anchor
                        fill(when (value) {
                            highlights.correct -> colors.correct
                            highlights.incorrect -> colors.incorrect
                            else -> Color(0xFF173954)
                        })
                        target.drawCircle(point.x, point.y, 11.dp.toPx() / scale, paint)
                        fill(Color.White)
                        paint.textAlign = Paint.Align.CENTER
                        paint.textSize = 12.dp.toPx() / scale
                        target.drawText(label, point.x, point.y - (paint.ascent() + paint.descent()) / 2, paint)
                    }
                    if (featureMarkers.isNotEmpty()) {
                        val shown = markerIndex.visible(viewport, worldWidth, size.width.toInt(), 54.dp.toPx())
                        for (marker in shown) {
                            val (glyph, badge) = when (marker.category) {
                                "Volcanoes" -> "V" to Color(0xFF9B4032)
                                "Mountain ranges", "Mountain peaks" -> "▲" to Color(0xFF695279)
                                "Rivers", "Lakes and reservoirs", "Oceans", "Seas", "Waterfalls" -> "≈" to Color(0xFF176E8E)
                                "Deserts" -> "D" to Color(0xFF79561E)
                                "Polar regions" -> "❄" to Color(0xFF176E8E)
                                else -> "◆" to Color(0xFF2A6D55)
                            }
                            val x = marker.point.x
                            val y = marker.point.y
                            val radius = 9.dp.toPx() / scale
                            fill(Color.White)
                            target.drawCircle(x, y, radius + 1.3.dp.toPx() / scale, paint)
                            fill(badge)
                            target.drawCircle(x, y, radius, paint)
                            fill(Color.White)
                            paint.textSize = 11.dp.toPx() / scale
                            paint.textAlign = Paint.Align.CENTER
                            target.drawText(glyph, x, y - (paint.ascent() + paint.descent()) / 2, paint)
                        }
                    }
                } finally {
                    target.restore()
                }
            }
        }
        Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { regionPicker() }
        Column(
            Modifier.align(Alignment.TopEnd).padding(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            MapButton("+", "Zoom in") { zoom(0.6f) }
            MapButton("−", "Zoom out") { zoom(1.6f) }
            MapButton("⌂", "Fit map to region") { chooseFrame(null) }
        }
    }
}

@Composable
private fun MapButton(symbol: String, action: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = mapControlColors(),
        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = action },
        contentPadding = ButtonDefaults.TextButtonContentPadding,
    ) { Text(symbol) }
}

private data class BoundedPath(val path: Path, val bounds: MapFrame, val simplified: List<Path>) {
    fun atDetail(index: Int): Path = if (index < 0) path else simplified[index]
}
private data class PreparedMapPaths(val backdrop: List<BoundedPath>, val countries: List<BoundedPath?>)
private data class OverlayPaths(val detail: Path?, val rivers: List<Path?>, val practice: List<Path?>)
private val pathCache = WeakHashMap<MapScene, PreparedMapPaths>()

private fun preparedPaths(scene: MapScene): PreparedMapPaths = synchronized(pathCache) {
    pathCache.getOrPut(scene) {
        fun shape(polygon: MapPolygon) = BoundedPath(
            polygon.androidPath(), polygon.bounds, mapRenderTolerances.map(polygon::androidPath),
        )
        PreparedMapPaths(scene.context.map(::shape), scene.countries.map { it.polygon?.let(::shape) })
    }
}

private fun MapPolygon.androidPath(tolerance: Float = 0f): Path = Path().apply {
    for (source in rings) {
        val ring = simplifiedRenderRing(source, tolerance)
        val first = ring.first()
        moveTo(first.x, first.y)
        for (index in 1 until ring.size) lineTo(ring[index].x, ring[index].y)
        close()
    }
}

private class MapColors(dark: Boolean) {
    val sea = if (dark) Color(0xFF18343C) else Color(0xFFD7ECF4)
    val context = if (dark) Color(0xFF2B3932) else Color(0xFFD3DECD)
    val outside = if (dark) Color(0xFF253932) else Color(0xFFCEDBCC)
    val line = if (dark) Color(0xFFADC2B5) else Color(0xFFF7F5EE)
    val dot = if (dark) Color(0xFF2B3A52) else Color(0xFFFBFAF4)
    val selected = if (dark) Color(0xFFE09A14) else Color(0xFFE9B657)
    val correct = if (dark) Color(0xFF25A56A) else Color(0xFF3CCF7E)
    val incorrect = if (dark) Color(0xFFC94B4B) else Color(0xFFFF7B7B)
    val terrainLine = if (dark) Color(0xFFEBC69B) else Color(0xFF895525)
    val terrainFocus = if (dark) Color(0xFFFFE0AD) else Color(0xFF633910)
    val waterLine = if (dark) Color(0xFF6DCFFF) else Color(0xFF17618B)
    val waterFocus = if (dark) Color(0xFF7EE7FF) else Color(0xFF004985)
    val waterCasing = if (dark) Color(0xFF19363D) else Color(0xFFEDF9FF)
    val ring = Color(0xFF0F9D78)
    val regions = if (dark) {
        listOf(0xFF4F7963, 0xFF325D4C, 0xFF64826B, 0xFF446A54, 0xFF54746A, 0xFF5D896D)
    } else {
        listOf(0xFFA9C9A6, 0xFF94B997, 0xFFB8CCAD, 0xFFA4BE9B, 0xFFB7CFB4, 0xFF97B5A4)
    }.map(::Color)
}
