package com.ryaneid.atlascraft.nativev2.ui

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.AtlasFeatureMarker
import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.AtlasMarkerIndex
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPolygon
import com.ryaneid.atlascraft.nativev2.domain.MapScene
import com.ryaneid.atlascraft.nativev2.domain.PracticeLocation
import com.ryaneid.atlascraft.nativev2.domain.RiverTrace
import com.ryaneid.atlascraft.nativev2.domain.geographyCameraFrame
import com.ryaneid.atlascraft.nativev2.domain.hitRiver
import com.ryaneid.atlascraft.nativev2.domain.showAtlasTraces
import com.ryaneid.atlascraft.nativev2.domain.showFieldSectionLocator
import com.ryaneid.atlascraft.nativev2.domain.drawsCountryHintRing
import com.ryaneid.atlascraft.nativev2.domain.mapRenderTolerance
import com.ryaneid.atlascraft.nativev2.domain.mapRenderTolerances
import com.ryaneid.atlascraft.nativev2.domain.markerFrame
import com.ryaneid.atlascraft.nativev2.domain.simplifiedRenderRing
import java.util.WeakHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun mapControlColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
internal fun ReferenceMap(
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
    keepScope: Boolean = false,
    // Null preserves a subject map's selection contract; false means Atlas All.
    atlasTraceLayer: Boolean? = null,
    localGeometry: Boolean = false,
    outlineCategory: String? = null,
    showZoomControls: Boolean = true,
    openMapCredit: (() -> Unit)? = null,
    regionPicker: @Composable () -> Unit,
) {
    val scene = remember(geometry, scopes) { geometry.scene(scopes) }
    val cachedPaths by key(scene) { produceState<PreparedMapPaths?>(null) {
        value = withContext(Dispatchers.Default) { preparedPaths(scene) }
    } }
    val linePaths by key(overlay, rivers, locations) { produceState<OverlayPaths?>(null) {
        value = if (overlay == null && rivers.isEmpty() && locations.isEmpty()) OverlayPaths(null, emptyList(), emptyList(), null)
        else withContext(Dispatchers.Default) {
            fun path(svg: String?): Path? = svg?.takeIf(String::isNotBlank)?.let {
                PathParser().parsePathString(it).toPath().asAndroidPath()
            }
            val detail = path(overlay?.path)
            if (overlay?.historicalIce == true) detail?.fillType = Path.FillType.EVEN_ODD
            OverlayPaths(detail, rivers.map { path(it.path) },
                locations.map { path(it.shape.path) }, path(overlay?.sectionPath),
                earlierIce = path(overlay?.datedIce?.earlierPath),
                laterIce = path(overlay?.datedIce?.laterPath)?.apply { fillType = Path.FillType.EVEN_ODD },
                localWater = path(overlay?.localWaterPath)?.apply { fillType = Path.FillType.EVEN_ODD },
                localBorder = path(overlay?.localBorderPath),
                localTrail = path(overlay?.localTrailPath))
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
    val useLocalSourceBorder = overlay?.usesLocalSourceBorder(localGeometry) == true && outlines.localBorder != null
    val useLocalMappedTrail = overlay?.usesLocalMappedTrail(localGeometry) == true && outlines.localTrail != null
    val initial = remember(geometry, scopes, overlay, overlayPath, outlines.section, locations, focusFrame, eligible, localGeometry) {
        focusFrame ?: overlay?.let { shape ->
            val rect = android.graphics.RectF()
            overlayPath?.computeBounds(rect, true)
            if (shape.localFieldOverlay) {
                val frame = android.graphics.RectF()
                outlines.section?.computeBounds(frame, true)
                if (!frame.isEmpty) rect.union(frame)
            }
            if (rect.isEmpty) shape.frame else {
                val minimumPadding = if (localGeometry) 0.004f else 3.5f
                val padX = (rect.width() * 0.11f).coerceAtLeast(minimumPadding)
                val padY = (rect.height() * 0.11f).coerceAtLeast(minimumPadding)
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
        val bounded = if (value == null) null else if (!keepScope) {
            val world = geometry.frame(emptySet()).fit(value.width / value.height)
            if (value.width > world.width) world else value
        } else {
            val extent = initial.fit(value.width / value.height)
            if (value.width >= extent.width) extent
            else value.copy(
                x = value.x.coerceIn(extent.x, (extent.x + extent.width - value.width).coerceAtLeast(extent.x)),
                y = value.y.coerceIn(extent.y, (extent.y + extent.height - value.height).coerceAtLeast(extent.y)),
            )
        }
        writeFrame(bounded)
    }
    val minimumZoomWidth = if (localGeometry) 0.016f else 6f
    fun zoom(factor: Float) {
        if (measuredSize.width > 0 && measuredSize.height > 0) {
            chooseFrame(frame(measuredSize.width, measuredSize.height).zoom(factor, 0.5f, 0.5f, minimumZoomWidth))
        }
    }
    if (showZoomControls && keepScope) Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.End) {
        MapButton("+", "Zoom in") { zoom(0.6f) }
        MapButton("−", "Zoom out") { zoom(1.6f) }
        MapButton("⌂", "Fit map to region") { chooseFrame(null) }
    }
    Box(modifier.clip(RoundedCornerShape(17.dp)).background(colors.sea).onSizeChanged { measuredSize = it }) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = when {
                        atlasTraceLayer != null -> "Atlas map. Use the linked list to select a feature."
                        rivers.isNotEmpty() && terrainOverlay -> "Mountain range map. Use the linked list to select a range."
                        rivers.isNotEmpty() -> "River map. Use the linked list to select a river."
                        overlay?.datedIce != null -> "Summit, elevation contours, 2018 and 2024 ice extents, and 3D section frame"
                        overlay?.localWaterIsIce == true -> "Summit, elevation contours, historical glacier outlines and 3D section frame"
                        overlay?.sourcedWaterfall == true -> "Mapped waterfall study extent"
                        overlay?.sourcedVolcanicRim == true -> "Mapped volcanic rim"
                        overlay?.sourcedArchaeologicalSite == true -> "Mapped archaeological site outline"
                        overlay?.sourcedProtectedArea == true -> "Mapped protected-area outline"
                        overlay?.sourcedEnglishHeritageCore == true -> "Mapped heritage core area"
                        overlay?.localWaterPath != null -> "Summit, elevation contours, mapped water outline and 3D section frame"
                        overlay?.historicalIce == true -> "Historical glacier outline and 3D section frame"
                        overlay?.mappedCliff == true -> "Mapped cliff, summit and 3D section frame"
                        overlay?.sourcedTopographicContours == true && overlay.studyPoint != null -> "Measured local elevation contours and summit reference"
                        overlay?.sourcedTopographicContours == true -> "Measured local elevation contours"
                        overlay?.massifContours == true -> "Massif elevation contours and 3D extent"
                        useLocalMappedTrail -> "Summit, elevation contours, mapped trail and 3D section frame"
                        useLocalSourceBorder -> "Summit, elevation contours, local national border and 3D section frame"
                        overlay?.sectionContours == true -> "Summit, elevation contours and 3D section frame"
                        overlay?.sectionIsFrame == true && overlay.path.isBlank() -> "Mountain location and 3D section frame"
                        overlay?.sectionIsFrame == true -> "Mountain range outline with a frame around its 3D section"
                        terrainOverlay && overlay?.studyPoint != null -> "Summit and elevation contours"
                        terrainOverlay && overlay != null -> "Focused terrain map"
                        waterOverlay -> "River or lake map"
                        overlay != null -> "Focused geography map"
                        locations.isNotEmpty() -> "Physical location markers"
                        geometry.usesPacific(scopes) -> "Pacific country map"
                        else -> "World country map"
                    }
                }
                .pointerInput(scene, eligible, initial, locations, rivers, featureMarkers, atlasTraceLayer) {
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
                                    if (atlasTraceLayer != null && showAtlasTraces(atlasTraceLayer, current.width, worldWidth)) {
                                        val trace = hitRiver(rivers, point, 9.dp.toPx() * current.width / width,
                                            includeArea = atlasTraceLayer)
                                        if (trace != null) {
                                            featureControl.value(trace)
                                            break
                                        }
                                    }
                                    val hit = if (atlasTraceLayer == null && rivers.isNotEmpty()) {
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
                                    chooseFrame(current.zoom(1 / scale, focus.x / width, focus.y / height, minimumZoomWidth)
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
                                change.position.x / size.width, change.position.y / size.height, minimumZoomWidth,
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
                    // This paper-scale country layer can cross a separately sourced park
                    // border over a winding river. At park study scale retain land and sea
                    // as context, but don't render the generalised political boundaries.
                    val neutralParkContext = overlay?.let {
                        it.sourcedAreaOutline && viewport.width <= it.frame.width * 3 &&
                            viewport.height <= it.frame.height * 3
                    } == true
                    fun paintPath(path: Path, color: Color) {
                        fill(color)
                        target.drawPath(path, paint)
                        outline(if (neutralParkContext) color else colors.line, border)
                        target.drawPath(path, paint)
                    }
                    val isolatedCoast = overlay?.let {
                        it.isolatedSourceCoast && viewport.width <= it.frame.width * 3 &&
                            viewport.height <= it.frame.height * 3
                    } == true
                    if (useLocalSourceBorder) {
                        // The world polygons are generalized and can put an alpine summit on
                        // the wrong side of a border at this scale. Keep this local land field
                        // neutral and draw only the specifically mapped national line.
                        fill(colors.regions[0])
                        target.drawRect(viewport.x, viewport.y, viewport.x + viewport.width,
                            viewport.y + viewport.height, paint)
                        outlines.localBorder?.let { localBorder ->
                            paint.strokeCap = Paint.Cap.ROUND
                            paint.strokeJoin = Paint.Join.ROUND
                            outline(colors.waterCasing, 3.dp.toPx() / scale)
                            target.drawPath(localBorder, paint)
                            outline(if (dark) Color(0xFFD4DDE9) else Color(0xFF465364), 1.8.dp.toPx() / scale)
                            target.drawPath(localBorder, paint)
                        }
                    } else if (!isolatedCoast) {
                        // Keep source paths and hit rules exact. Avoid submitting off-screen shapes for
                        // tessellation on every drag/pinch frame. Padding retains boundary strokes.
                        for (shape in prepared.backdrop) {
                            if (viewport.overlaps(shape.bounds, border)) paintPath(shape.atDetail(detail), if (neutralParkContext) colors.regions[0] else colors.context)
                        }
                        for ((index, country) in scene.countries.withIndex()) {
                            val shape = prepared.countries[index] ?: continue
                            if (!viewport.overlaps(shape.bounds, border)) continue
                            paintPath(shape.atDetail(detail), when {
                                neutralParkContext -> colors.regions[0]
                                country.code == highlights.correct || country.code in highlights.found -> colors.correct
                                country.code == highlights.incorrect || country.code in highlights.missed -> colors.incorrect
                                country.code == highlights.selection -> colors.selected
                                country.code in eligible -> countryTint[country.code] ?: colors.regions[tint[country.code] ?: 0]
                                else -> colors.outside
                            })
                        }
                        for (country in scene.countries) if (!neutralParkContext && country.hasDot && country.code in eligible &&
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
                        if (!neutralParkContext && hintedCode != null) {
                            val index = scene.countries.indexOfFirst { it.code == hintedCode && it.needsRing }
                            val country = scene.countries.getOrNull(index)
                            val visibleMinorAxis = prepared.countries.getOrNull(index)?.bounds
                                ?.takeIf { viewport.overlaps(it, border) }
                                ?.let { minOf(it.width, it.height) * scale / 1.dp.toPx() }
                            if (country != null && drawsCountryHintRing(highlights.correct == hintedCode, visibleMinorAxis)) {
                                outline(colors.ring, 3.dp.toPx() / scale)
                                target.drawCircle(country.anchor.x, country.anchor.y, ring, paint)
                            }
                        }
                    }
                    fun paintRiver(
                        path: Path?, anchorX: Float, anchorY: Float, isSelected: Boolean,
                        closed: Boolean = false, category: String? = null,
                    ) {
                        val width = (if (isSelected) 3.4f else 1.35f).dp.toPx() / scale
                        val line = category?.let(::atlasCategoryColor)
                            ?: if (terrainOverlay) colors.terrainLine else colors.waterLine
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
                    if (atlasTraceLayer == null || showAtlasTraces(atlasTraceLayer, viewport.width, worldWidth)) {
                        rivers.forEachIndexed { index, river ->
                            if (river.bounds?.let { !viewport.overlaps(it, 8.dp.toPx() / scale) } == true) return@forEachIndexed
                            if (river.id == selectedRiver) highlightedRiver = index
                            else paintRiver(riverPaths[index], river.anchor.x, river.anchor.y, false,
                                river.path.endsWith('Z'), river.category)
                        }
                    }
                    if (highlightedRiver >= 0) {
                        val river = rivers[highlightedRiver]
                        paintRiver(riverPaths[highlightedRiver], river.anchor.x, river.anchor.y, true, river.path.endsWith('Z'))
                    }
                    fun drawLocalWater() = outlines.localWater?.let { water ->
                        val blue = if (dark) Color(0xFF86D6F1) else Color(0xFF126A91)
                        fill(blue.copy(alpha = if (overlay?.sourcedWaterfall == true) .30f else .45f))
                        target.drawPath(water, paint)
                        // A shared seam between adjacent river areas is not a shoreline.
                        // Waterfall studies use the real water fill as quiet background.
                        if (overlay?.sourcedWaterfall != true) {
                            outline(colors.waterCasing, 3.dp.toPx() / scale)
                            target.drawPath(water, paint)
                            outline(blue, 1.7.dp.toPx() / scale)
                            target.drawPath(water, paint)
                        }
                    }
                    if (overlay?.sourcedWaterfall == true) drawLocalWater()
                    if (overlay != null) {
                        if (overlay.historicalIce && overlayPath != null) {
                            fill(Color(0xFF3DABB5).copy(alpha = .54f))
                            target.drawPath(overlayPath, paint)
                            outline(Color(0xFF075961), 1.35.dp.toPx() / scale)
                            target.drawPath(overlayPath, paint)
                        } else if ((overlay.sectionContours || overlay.mappedCliff || overlay.sourcedVolcanicRim) && overlayPath != null) {
                            outline(colors.waterCasing, 2.2.dp.toPx() / scale)
                            target.drawPath(overlayPath, paint)
                            val contourColor = if (overlay.sourcedTopographicContours || overlay.sourcedVolcanicRim) when (outlineCategory) {
                                "Mountain peaks" -> if (dark) Color(0xFFE2C4F5) else atlasCategoryColor(outlineCategory)
                                "Volcanoes" -> if (dark) Color(0xFFFFB8A7) else atlasCategoryColor(outlineCategory)
                                else -> colors.terrainFocus
                            } else colors.terrainFocus
                            val stroke = if (overlay.mappedCliff) 2.1.dp else if (overlay.sourcedTopographicContours || overlay.sourcedVolcanicRim) 1.55.dp else 1.3.dp
                            outline(contourColor, stroke.toPx() / scale)
                            target.drawPath(overlayPath, paint)
                        } else if (waterOverlay || terrainOverlay) {
                            paintRiver(overlayPath, overlay.anchor.x, overlay.anchor.y, true, overlay.path.endsWith('Z'))
                        } else if (overlayPath != null) {
                            if (overlay.path.endsWith('Z')) {
                                fill(if (isolatedCoast) colors.regions[0] else colors.selected.copy(alpha = 0.33f))
                                target.drawPath(overlayPath, paint)
                            }
                            val section = outlines.section.takeUnless { overlay.sectionIsFrame }
                            if (section == null) {
                                outline(outlineCategory?.let(::atlasCategoryColor) ?: colors.ring,
                                    2.6.dp.toPx() / scale)
                                target.drawPath(overlayPath, paint)
                            } else {
                                val ochre = atlasCategoryColor(outlineCategory ?: "Wonders")
                                paint.strokeCap = Paint.Cap.ROUND
                                paint.strokeJoin = Paint.Join.ROUND
                                outline(colors.waterCasing, 4.2.dp.toPx() / scale)
                                target.drawPath(overlayPath, paint)
                                outline(ochre, 2.dp.toPx() / scale)
                                target.drawPath(overlayPath, paint)
                                outline(colors.waterCasing, 6.dp.toPx() / scale)
                                target.drawPath(section, paint)
                                outline(ochre, 4.dp.toPx() / scale)
                                target.drawPath(section, paint)
                            }
                        } else {
                            fill(colors.selected)
                            target.drawCircle(overlay.anchor.x, overlay.anchor.y, 5.dp.toPx() / scale, paint)
                            outline(colors.ring, 2.dp.toPx() / scale)
                            target.drawCircle(overlay.anchor.x, overlay.anchor.y, 7.dp.toPx() / scale, paint)
                        }
                    }
                    if (useLocalMappedTrail) outlines.localTrail?.let { trail ->
                        paint.strokeCap = Paint.Cap.ROUND
                        paint.strokeJoin = Paint.Join.ROUND
                        outline(colors.waterCasing, 3.6.dp.toPx() / scale)
                        target.drawPath(trail, paint)
                        outline(if (dark) Color(0xFF85E5FF) else Color(0xFF0B667D), 2.2.dp.toPx() / scale)
                        target.drawPath(trail, paint)
                    }
                    if (overlay?.sourcedWaterfall != true) drawLocalWater()
                    if (outlines.earlierIce != null && outlines.laterIce != null) {
                        val earlier = if (dark) Color(0xFFF1BDFF) else Color(0xFF743697)
                        val later = if (dark) Color(0xFF6EEAF2) else Color(0xFF036979)
                        fill(later.copy(alpha = if (dark) .20f else .15f))
                        target.drawPath(outlines.laterIce, paint)
                        outline(colors.waterCasing, 3.1.dp.toPx() / scale)
                        target.drawPath(outlines.earlierIce, paint)
                        outline(earlier, 1.8.dp.toPx() / scale)
                        val dash = 3.5.dp.toPx() / scale
                        paint.pathEffect = DashPathEffect(floatArrayOf(dash, dash * .65f), 0f)
                        target.drawPath(outlines.earlierIce, paint)
                        paint.pathEffect = null
                        outline(colors.waterCasing, 3.1.dp.toPx() / scale)
                        target.drawPath(outlines.laterIce, paint)
                        outline(later, 1.8.dp.toPx() / scale)
                        target.drawPath(outlines.laterIce, paint)
                    }
                    if (overlay?.sectionIsFrame == true) outlines.section?.let { frame ->
                        outline(colors.waterCasing, 3.25.dp.toPx() / scale)
                        target.drawPath(frame, paint)
                        outline(if (dark) Color(0xFFAFE7EB) else Color(0xFF0C4955), 2.dp.toPx() / scale)
                        val dash = 5.dp.toPx() / scale
                        paint.pathEffect = DashPathEffect(floatArrayOf(dash, dash * .65f), 0f)
                        target.drawPath(frame, paint)
                        paint.pathEffect = null
                        if (!overlay.localFieldOverlay) {
                            val extent = android.graphics.RectF()
                            frame.computeBounds(extent, true)
                            if (showFieldSectionLocator(extent.width() * scale, extent.height() * scale, 12.dp.toPx())) {
                                val radius = 4.dp.toPx() / scale
                                fill(colors.waterCasing)
                                target.drawCircle(extent.centerX(), extent.centerY(), radius + 1.3.dp.toPx() / scale, paint)
                                fill(if (dark) Color(0xFF8ED8E1) else Color(0xFF096978))
                                target.drawCircle(extent.centerX(), extent.centerY(), radius, paint)
                            }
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
                    overlay?.studyPoint?.takeIf(viewport::encloses)?.let { point ->
                        fill(colors.waterCasing)
                        target.drawCircle(point.x, point.y, 6.dp.toPx() / scale, paint)
                        fill(colors.terrainFocus)
                        target.drawCircle(point.x, point.y, 4.dp.toPx() / scale, paint)
                    }
                    if (featureMarkers.isNotEmpty()) {
                        val shown = markerIndex.visible(viewport, worldWidth, size.width.toInt(), 54.dp.toPx())
                        for (marker in shown) {
                            val badge = atlasCategoryColor(marker.category)
                            val glyph = when (marker.category) {
                                "Volcanoes" -> "V"
                                "Mountain ranges", "Mountain peaks" -> "▲"
                                "Rivers", "Lakes and reservoirs", "Oceans", "Seas", "Waterfalls" -> "≈"
                                "Deserts" -> "D"
                                "Polar regions" -> "❄"
                                else -> "◆"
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
        val osmTraces = remember(rivers) { rivers.filter { it.requiresOsmAttribution } }
        val frameWithTraces = measuredSize.takeIf { osmTraces.isNotEmpty() && it.width > 0 && it.height > 0 }
            ?.let { frame(it.width, it.height) }
        val showsOsmData = overlay?.requiresOsmAttribution == true || locations.any { it.shape.requiresOsmAttribution } ||
            (frameWithTraces != null && (atlasTraceLayer == null || showAtlasTraces(atlasTraceLayer, frameWithTraces.width, worldWidth)) &&
                osmTraces.any { trace -> trace.bounds?.let { frameWithTraces.overlaps(it, 0f) } == true })
        val showsEnglishHeritage = overlay?.sourcedEnglishHeritageCore == true ||
            locations.any { it.shape.sourcedEnglishHeritageCore }
        if (showsOsmData || showsEnglishHeritage) {
            Column(Modifier.align(Alignment.BottomEnd).padding(4.dp),
                horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val osmCredit = "© OpenStreetMap contributors · ODbL".takeIf { showsOsmData }
                val credits = listOfNotNull(
                    osmCredit,
                    ("© Historic England 2026. Contains Ordnance Survey data " +
                        "© Crown copyright and database right 2026.").takeIf { showsEnglishHeritage },
                )
                credits.forEach { credit ->
                    Text(credit, modifier = Modifier
                        .then(if (credit == osmCredit) Modifier else
                            Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp)))
                        .then(if (openMapCredit == null) Modifier else Modifier.clickable(
                            onClickLabel = "Open map data licence in browser", onClick = openMapCredit,
                        ))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { regionPicker() }
        if (showZoomControls && !keepScope) Column(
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
private data class OverlayPaths(
    val detail: Path?, val rivers: List<Path?>, val practice: List<Path?>, val section: Path?,
    val earlierIce: Path? = null, val laterIce: Path? = null, val localWater: Path? = null,
    val localBorder: Path? = null, val localTrail: Path? = null,
)
private val pathCache = WeakHashMap<MapScene, PreparedMapPaths>()

private fun preparedPaths(scene: MapScene): PreparedMapPaths = synchronized(pathCache) {
    pathCache.getOrPut(scene) {
        fun shape(polygon: MapPolygon) = BoundedPath(
            polygon.androidPath(), polygon.bounds, mapRenderTolerances.map(polygon::androidPath),
        )
        PreparedMapPaths(scene.context.map(::shape), scene.countries.map { it.polygon?.let(::shape) })
    }
}

internal fun MapPolygon.androidPath(tolerance: Float = 0f): Path = Path().apply {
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

private fun atlasCategoryColor(category: String): Color = when (category) {
    "Volcanoes" -> Color(0xFF9B4032)
    "Mountain ranges", "Mountain peaks" -> Color(0xFF695279)
    "Rivers", "Lakes and reservoirs", "Oceans", "Seas", "Waterfalls",
    "Straits and channels", "Bays and gulfs", "Polar regions", "Major rivers with reference lengths" -> Color(0xFF176E8E)
    "Deserts" -> Color(0xFF79561E)
    "Wonders", "World Heritage", "Landmarks" -> Color(0xFF775122)
    else -> Color(0xFF2A6D55)
}
