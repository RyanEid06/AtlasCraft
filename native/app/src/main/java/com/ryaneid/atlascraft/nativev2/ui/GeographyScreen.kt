package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import com.ryaneid.atlascraft.nativev2.domain.FeatureRegionCoverage
import com.ryaneid.atlascraft.nativev2.domain.StudyRegion
import com.ryaneid.atlascraft.nativev2.domain.featureDetailsUsePacific
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.highestWorldPeaks
import com.ryaneid.atlascraft.nativev2.domain.highestWorldPeaksCategory
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.elevationSource
import com.ryaneid.atlascraft.nativev2.domain.knownElevationSource
import com.ryaneid.atlascraft.nativev2.domain.hasPartialMappedLakeArea
import com.ryaneid.atlascraft.nativev2.domain.mappedLakeAreaSource
import com.ryaneid.atlascraft.nativev2.domain.normalize
import com.ryaneid.atlascraft.nativev2.domain.riverLengthSource
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeographyDirectory(
    content: GeographyContent, retry: () -> Unit, back: () -> Unit,
    initialCategory: String = "", map: MapContent, loadMap: () -> Unit,
    studiedPeakIds: Set<String> = emptySet(), categoryLimit: Set<String> = emptySet(),
    roomLabel: String? = null,
    studyScope: String = "", countries: List<Country> = emptyList(),
    practiceRegion: (() -> Unit)? = null,
    select: (String, Boolean, Boolean) -> Unit,
) {
    var selected by rememberSaveable(initialCategory) { mutableStateOf(initialCategory) }
    var query by rememberSaveable { mutableStateOf("") }
    var opened by rememberSaveable { mutableStateOf(false) }
    var categoryQuery by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val searching = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val completeCatalog = content.data?.features.orEmpty()
    val visiblePlaces by produceState<List<GeographyFeature>?>(null, studyScope, completeCatalog, map.geometry, countries) {
        value = if (studyScope.isBlank()) completeCatalog else map.geometry?.let { geometry ->
            withContext(Dispatchers.Default) {
                val coverage = FeatureRegionCoverage(countries, setOf(studyScope), geometry)
                completeCatalog.filter(coverage::contains)
            }
        }
    }
    val features = if (studyScope.isBlank()) completeCatalog else visiblePlaces.orEmpty()
    val riverCollection = selected == "Rivers" || selected == "Major rivers with reference lengths"
    val rangeCollection = selected == "Mountain ranges"
    val mappedCollection = riverCollection || rangeCollection
    val mapFeatures = remember(features, selected, mappedCollection) {
        if (!mappedCollection) emptyList() else features.filter { it.category == selected || it.collection == selected }
    }
    var selectedId by rememberSaveable(selected) { mutableStateOf<String?>(null) }
    val chosenFeature = mapFeatures.firstOrNull { it.id == selectedId }
    if (mappedCollection || studyScope.isNotBlank()) LaunchedEffect(Unit) { loadMap() }
    val expeditions = remember(features) {
        features.mapNotNull { feature -> geographicExpedition(feature.id)?.let { it to feature } }
            .distinctBy { it.first }.map { it.second } + features.filter { it.id in detailedSummitIds || it.hasMeasuredGridField() }
    }
    val fullHighest = remember(completeCatalog) { highestWorldPeaks(completeCatalog) }
    val highest = remember(fullHighest, visiblePlaces, studyScope) {
        if (studyScope.isBlank()) fullHighest else {
            val covered = visiblePlaces.orEmpty().mapTo(hashSetOf(), GeographyFeature::id)
            fullHighest.filter { it.id in covered }
        }
    }
    val categories = remember(completeCatalog, expeditions, fullHighest, categoryLimit) {
        (completeCatalog.flatMap { listOfNotNull(it.category, it.collection) }.distinct() +
            listOfNotNull("3D expeditions".takeIf { expeditions.isNotEmpty() },
                highestWorldPeaksCategory.takeIf { fullHighest.size == 7 }))
            .filter { categoryLimit.isEmpty() || it in categoryLimit }
    }
    val matches = remember(features, expeditions, highest, selected, query) {
        val term = normalize(query)
        val scoped = when (selected) {
            "" -> features
            "3D expeditions" -> expeditions
            highestWorldPeaksCategory -> highest
            else -> features.filter { atlasLayerMatches(it, selected) }
        }
        if (term.isEmpty()) scoped else {
            val (names, others) = scoped.partition { normalize(it.name).contains(term) }
            names.sortedBy { normalize(it.name) != term } +
                others.filter { normalize(it.region.orEmpty()).contains(term) || normalize(it.collection.orEmpty()).contains(term) }
        }
    }
    if (opened) {
        val names = remember(categories, categoryQuery) {
            val term = normalize(categoryQuery)
            val allowed = if (categoryLimit.isEmpty()) listOf("") + categories else categories
            allowed.filter { normalize(it.ifEmpty { "All categories" }).contains(term) }
        }
        ModalBottomSheet(onDismissRequest = { opened = false }) {
            Column(Modifier.fillMaxWidth().fillMaxHeight(0.77f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (categoryLimit.isEmpty()) "Map categories" else roomLabel ?: "Mountain topics",
                    style = MaterialTheme.typography.titleLarge)
                if (categoryLimit.isEmpty()) OutlinedTextField(categoryQuery, { categoryQuery = it }, Modifier.fillMaxWidth(),
                    label = { Text("Search categories") }, singleLine = true)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                    if (names.isEmpty()) item {
                        Text("No categories match. Try a shorter search.", Modifier.padding(vertical = 12.dp))
                    }
                    items(names, key = { it }) { category ->
                        if (categoryLimit.isNotEmpty()) {
                            OutlinedButton(onClick = { selected = category; opened = false },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(category) }
                        } else
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(role = Role.Button) { selected = category; opened = false }
                                .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(category.ifEmpty { "All categories" }, Modifier.weight(1f))
                            if (selected == category) Text("Selected", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!searching) {
                    if (categoryLimit.isNotEmpty()) OutlinedButton(onClick = back) {
                        Text("Back to " + (roomLabel?.lowercase() ?: "mountains"))
                    } else TextButton(onClick = back) { Text("Back to Atlas") }
                    Text(selected.ifEmpty { "Geography" }, style = MaterialTheme.typography.headlineMedium)
                }
                if (studyScope.isNotBlank()) {
                    StudyRegion.fromKey(studyScope)?.let { Text("Region: " + it.name, style = MaterialTheme.typography.labelLarge) }
                    if (!searching && selected in setOf("Oceans", "Seas", "Bays and gulfs", "Straits and channels")) {
                        Text("Shown in this map area", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!searching && practiceRegion != null && features.isNotEmpty()) {
                        OutlinedButton(onClick = practiceRegion, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Practice this region")
                        }
                    }
                }
                if (content.data != null && (studyScope.isBlank() || visiblePlaces != null)) {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(roomLabel?.let { "Search " + it.lowercase() } ?: "Search geographic features") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }))
                    if (!searching) OutlinedButton(onClick = { categoryQuery = ""; opened = true },
                        modifier = Modifier.fillMaxWidth()) { Text(selected.ifEmpty { "All categories" }) }
                    if (!searching && selected == "Mountain peaks" && query.isBlank() && fullHighest.size == 7) {
                        if (categoryLimit.isNotEmpty()) OutlinedButton(onClick = { selected = highestWorldPeaksCategory }) {
                            Text(highestWorldPeaksCategory)
                        } else TextButton(onClick = { selected = highestWorldPeaksCategory }) { Text(highestWorldPeaksCategory) }
                    }
                    if (!searching && selected == highestWorldPeaksCategory) {
                        Text("Worldwide by elevation. K2 is in the Karakoram.", style = MaterialTheme.typography.bodySmall)
                        if (query.isBlank() && highest.isNotEmpty()) {
                            val learned = highest.count { it.id in studiedPeakIds }
                            val target = highest.firstOrNull { it.id !in studiedPeakIds } ?: highest.first()
                            Text("$learned of " + highest.size + " studied", style = MaterialTheme.typography.labelLarge)
                            Button(onClick = { select(target.id, true, false) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(when {
                                    learned == 0 -> "Start peak study"
                                    learned == highest.size && highest.size == 7 -> "Study all seven again"
                                    learned == highest.size -> "Review these peaks"
                                    else -> "Continue peak study"
                                })
                            }
                        }
                    }
                    if (!searching && mappedCollection && query.isBlank()) {
                        map.geometry?.let { geometry ->
                            val countryScope = remember(studyScope, countries) {
                                StudyRegion.fromKey(studyScope)?.takeIf { it != StudyRegion.World }
                                    ?.let { scope -> countries.filter(scope::contains).mapTo(hashSetOf(), Country::code) }.orEmpty()
                            }
                            key(selected) { RiverAtlasMap(geometry, mapFeatures, selectedId, terrain = rangeCollection,
                                regionScope = studyScope, regionCountries = countryScope) { selectedId = it } }
                            Text(if (rangeCollection) "Warm outlines show generalized mountain ranges. Select one to focus the map."
                                else "Blue lines show generalized river courses. The selected course is thicker. Source: Natural Earth.",
                                style = MaterialTheme.typography.bodySmall)
                            if (mapFeatures.any { it.maps.first().path.isBlank() }) {
                                Text("A dot marks a representative point where a full outline is unavailable.")
                            }
                        } ?: if (map.failed) {
                            TextButton(onClick = loadMap) { Text("Retry collection map") }
                        } else Text("Opening the collection map.")
                        chosenFeature?.let { feature ->
                            Text(feature.name, style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { select(feature.id, false, query.isNotBlank()) }) {
                                Text(if (rangeCollection) "Explore this range" else "Open river details")
                            }
                        }
                    }
                    if (selected == "3D expeditions") {
                        Text("${expeditions.size} offline 3D expeditions. Open a place to find its 3D entry.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (selected == "Volcanoes" || selected == "Holocene volcano reference") {
                        Text("Featured volcanoes and geological reference points. Not live eruption status.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Text(when (matches.size) {
                        0 -> if (studyScope.isNotBlank()) "No matching places in this region."
                            else "No matching features. Try a different category or search."
                        1 -> "1 feature"
                        else -> "${matches.size} features"
                    })
                } else if (studyScope.isNotBlank() && map.failed) {
                    OutlinedButton(onClick = loadMap) { Text("Retry regional map") }
                } else if (content.failed) {
                    Text("AtlasCraft couldn’t open the geography catalog.")
                    TextButton(onClick = retry) { Text("Retry") }
                } else Text("Opening geography…")
            }
        }
        items(matches, key = { it.id }) { feature ->
            OutlinedCard(onClick = { if (riverCollection && query.isBlank() && roomLabel == null) selectedId = feature.id else select(feature.id, selected == highestWorldPeaksCategory, query.isNotBlank()) },
                modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val rank = if (selected == highestWorldPeaksCategory) highest.indexOf(feature) + 1 else 0
                    Text(if (rank > 0) "$rank. ${feature.name}" else feature.name, style = MaterialTheme.typography.titleMedium)
                    if (mappedCollection && feature.id == selectedId) {
                        Text("Selected on map")
                        TextButton(onClick = { select(feature.id, false, query.isNotBlank()) }) { Text("Open details for ${feature.name}") }
                    }
                    val summaries = listOfNotNull(feature.category, feature.region,
                        "Studied".takeIf { rank > 0 && feature.id in studiedPeakIds })
                    Text(summaries.joinToString(" · "))
                }
            }
        }
    }
}

internal data class PeakStudyStep(val rank: Int, val total: Int = 7, val last: Boolean, val advance: () -> Unit)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun GeographyDetails(
    feature: GeographyFeature?, map: MapContent, countries: List<Country>, loadMap: () -> Unit,
    studied: Boolean, knownSkills: Set<String>, study: (Set<String>) -> Unit,
    explore: (() -> Unit)? = null, visit: GeographyVisit = GeographyVisit.REFERENCE,
    focusedExplore: (() -> Unit)? = null,
    landmark: CountryLandmark? = null, peakStep: PeakStudyStep? = null,
    studyScope: String = "", allowReferenceStudy: Boolean = false, roomOffersPractice: Boolean = true,
    catalogueLoaded: Boolean = false, catalogueFailed: Boolean = false, retryCatalogue: () -> Unit = {},
) {
    var showFacts by rememberSaveable(feature?.id) { mutableStateOf(false) }
    var showBroaderMap by rememberSaveable(feature?.id) { mutableStateOf(false) }
    var showFieldSection by rememberSaveable(feature?.id) { mutableStateOf(false) }
    var showMapOptions by rememberSaveable(feature?.id) { mutableStateOf(false) }
    val preview = landmark?.takeIf { it.photo != null }
    var showPhoto by rememberSaveable(feature?.id, preview?.photo?.asset) {
        mutableStateOf(preview != null && feature?.fieldSection == null)
    }
    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    if (feature == null) {
        Column(Modifier.padding(16.dp)) {
            when {
                catalogueFailed -> {
                    Text("The geography catalog couldn't open.")
                    OutlinedButton(onClick = retryCatalogue) { Text("Retry geography catalog") }
                }
                catalogueLoaded -> Text("This place wasn't found in the bundled atlas.")
                else -> Text("Opening geographic feature.")
            }
        }
        return
    }
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val width = with(density) { window.width.toDp() }
    val height = with(density) { window.height.toDp() }
    val compact = width < 360.dp || height < 480.dp || (width < 440.dp && density.fontScale > 1.25f)
    val detailGeometry = map.geometry
    val pacific = featureDetailsUsePacific(studyScope, feature.continent, feature.region)
    val projection = if (pacific) 1 else 0
    val localShape = feature.maps[projection]
    val section = feature.fieldSection
    val sectionShape = section?.maps?.getOrNull(projection)
    val focusedShape = when {
        sectionShape != null && showFieldSection -> sectionShape
        sectionShape != null -> localShape.copy(sectionPath = sectionShape.sectionPath, sectionIsFrame = true)
        showBroaderMap -> localShape.overview ?: localShape
        else -> localShape
    }
    val focused = focusedExplore.takeIf { showFieldSection }
    val areaAction = focused ?: explore
    val mountain = feature.category.startsWith("Mountain")
    val terrain = mountain || focusedShape.localFieldOverlay || focusedShape.sourcedVolcanicRim
    val water = focusedShape.sourcedWaterfall ||
        feature.category in setOf("Rivers", "Lakes and reservoirs", "Oceans", "Seas", "Waterfalls")
    val referenceVisit = feature.catalogOnly || !roomOffersPractice ||
        (!allowReferenceStudy && feature.category in setOf("World Heritage", "Landmarks", "Polar regions"))
    val visibleMap = !showFacts && !showPhoto && detailGeometry != null
    val hasStudyContent = showFacts || visibleMap || (showPhoto && preview != null)
    val visibleSkills = if (!referenceVisit && hasStudyContent) {
        visibleGeographySkills(feature, visibleMap, showFacts, peakStep != null)
    } else emptySet()
    val pendingSkills = visibleSkills - knownSkills
    val manualStudy = visit == GeographyVisit.LOOKUP && pendingSkills.isNotEmpty()
    ForegroundStudyCredit(feature.id to pendingSkills, visit == GeographyVisit.STUDY && !showMapOptions && pendingSkills.isNotEmpty()) {
        study(pendingSkills)
    }

    val colors = MaterialTheme.colorScheme
    val tint = when {
        colors.background.luminance() < 0.24f -> colors.surfaceVariant
        mountain -> colors.primaryContainer
        terrain -> Color(0xFFEFE5D8)
        water -> Color(0xFFE3F0F7)
        else -> colors.secondaryContainer
    }
    val uriHandler = LocalUriHandler.current
    var failedSource by remember(feature.id) { mutableStateOf(false) }
    fun openSource(url: String) { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }
    val explicitMapCredit = focusedShape.requiresOsmAttribution || focusedShape.sourcedEnglishHeritageCore
    val outlineCredit = feature.sourcedOutline?.credit?.takeUnless { explicitMapCredit }
    val extraMapOptions = preview != null || section != null || localShape.overview != null ||
        outlineCredit != null || feature.localMapCredit != null || feature.summitContourCredit != null

    if (showMapOptions) ModalBottomSheet(onDismissRequest = { showMapOptions = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Map options", style = MaterialTheme.typography.titleLarge)
            fun switchVisual() {
                showFacts = false
                showMapOptions = false
            }
            if (preview != null) OutlinedButton(onClick = { showPhoto = !showPhoto; switchVisual() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (showPhoto) "Focused map" else "Site photo")
            }
            if (section != null) {
                OutlinedButton(onClick = {
                    showFieldSection = !showFieldSection
                    showPhoto = false
                    switchVisual()
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (!showFieldSection) section.title
                        else if (feature.category == "Mountain ranges") "Wider range" else "Wider map")
                }
                Text(section.localLegend)
                Text(section.factsCaption, style = MaterialTheme.typography.bodySmall)
                Text(section.credit, style = MaterialTheme.typography.bodySmall)
                if (section.source.startsWith("https://")) TextButton(onClick = { openSource(section.source) }) {
                    Text(section.sourceLabel + " ↗")
                }
                section.supportingReference?.let { source ->
                    Text(source.summary)
                    Text(source.credit, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { openSource(source.url) }) { Text(source.label + " ↗") }
                }
            }
            if (localShape.overview != null) OutlinedButton(onClick = {
                showBroaderMap = !showBroaderMap
                showPhoto = false
                switchVisual()
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (showBroaderMap) "Mutianyu section" else "Wider wall map")
            }
            feature.sourcedOutline?.let { data ->
                Text(data.label)
                Text(data.note, style = MaterialTheme.typography.bodySmall)
            }
            outlineCredit?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            feature.localMapCredit?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            feature.summitContourCredit?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (failedSource) Text("No browser could open the source.")
        }
    }

    Column(Modifier.fillMaxSize()
        .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
        .padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = tint, contentColor = colors.onSurface)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(listOfNotNull(feature.category, feature.region).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(feature.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    if (manualStudy) OutlinedButton(onClick = { study(pendingSkills) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("Mark studied")
                    } else if (studied) Text("Studied", style = MaterialTheme.typography.labelSmall)
                }
                if (peakStep != null || extraMapOptions) FlowRow(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                    if (peakStep != null) {
                        val heightText = if (feature.id == "mountain-peaks-1159105715") "8,848.86"
                            else feature.elevationM?.let(format::format).orEmpty()
                        Text("Peak " + peakStep.rank + " of " + peakStep.total + " · " + heightText + " m",
                            Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.labelLarge)
                        val next = when {
                            peakStep.last && peakStep.total == 7 -> "Back to seven peaks"
                            peakStep.last -> "Back to peak list"
                            studied -> "Next peak"
                            else -> "Skip peak"
                        }
                        OutlinedButton(onClick = peakStep.advance, modifier = Modifier.heightIn(min = 48.dp)) { Text(next) }
                    }
                    if (extraMapOptions) OutlinedButton(onClick = { showMapOptions = true },
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Map options") }
                }
            }
        }
        val visual = if (compact) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth()
        if (showFacts) {
            GeographyFacts(feature, format, visual.then(if (compact) Modifier else Modifier.verticalScroll(rememberScrollState())))
            OutlinedButton(onClick = { showFacts = false },
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) { Text(if (showPhoto) "Photo" else "Map") }
        } else {
            if (showPhoto && preview != null) {
                Column(visual.then(if (compact) Modifier else Modifier.verticalScroll(rememberScrollState()))) {
                    LandmarkStory(preview, Modifier.fillMaxWidth())
                }
            } else if (detailGeometry != null) {
                GeographyMap(detailGeometry, countries, focusedShape, pacific,
                    river = water, terrain = terrain,
                    modifier = if (compact) Modifier.fillMaxWidth().heightIn(min = 210.dp, max = 250.dp) else visual,
                    animateFocus = true, boundedRegion = true, showZoomControls = false,
                    openMapCredit = feature.sourcedOutline?.source?.takeIf { explicitMapCredit }?.let { url ->
                        { openSource(url) }
                    },
                    localGeometry = feature.localMapCredit != null && !showBroaderMap ||
                        feature.summitContoursMetres.isNotEmpty() || focusedShape.localFieldOverlay || feature.sourcedOutline != null,
                    outlineCategory = feature.category.takeIf {
                        feature.localMapCredit != null || feature.summitContoursMetres.isNotEmpty() || feature.sourcedOutline != null
                    },
                )
            } else if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
            else Text("Opening the focused map.")
            StudyMapActions(areaAction.takeUnless { showPhoto }, "Explore area") { showFacts = true }
        }
        if (failedSource && !showMapOptions) Text("No browser could open the source.", style = MaterialTheme.typography.bodySmall)
    }
}
