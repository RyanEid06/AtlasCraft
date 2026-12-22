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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GeographyDetails(
    feature: GeographyFeature?, map: MapContent, countries: List<Country>, loadMap: () -> Unit, back: () -> Unit,
    studied: Boolean, study: () -> Unit, explore: (() -> Unit)? = null,
    visit: GeographyVisit = GeographyVisit.REFERENCE,
    exploreLabel: String = "Explore in 3D",
    focusedExplore: (() -> Unit)? = null,
    landmark: CountryLandmark? = null,
    peakStep: PeakStudyStep? = null,
    roomLabel: String? = null,
    studyScope: String = "",
    allowReferenceStudy: Boolean = false,
    roomOffersPractice: Boolean = true,
    catalogueLoaded: Boolean = false, catalogueFailed: Boolean = false, retryCatalogue: () -> Unit = {},
) {
    var showFacts by rememberSaveable(feature?.id) { mutableStateOf(false) }
    var showBroaderMap by rememberSaveable(feature?.id) { mutableStateOf(false) }
    var showFieldSection by rememberSaveable(feature?.id) { mutableStateOf(false) }
    val preview = landmark?.takeIf { it.photo != null }
    // A field photograph supports the measured map and 3D model; it must not hide their entry point.
    var showPhoto by rememberSaveable(feature?.id, preview?.photo?.asset) {
        mutableStateOf(preview != null && feature?.fieldSection == null)
    }
    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
    if (feature == null) {
        Column(Modifier.padding(16.dp)) {
            TextButton(onClick = back) { Text("Back to Geography") }
            when {
                catalogueFailed -> {
                    Text("The geography catalog couldn’t open.")
                    OutlinedButton(onClick = retryCatalogue) { Text("Retry geography catalog") }
                }
                catalogueLoaded -> Text("This place wasn’t found in the bundled atlas.")
                else -> Text("Opening geographic feature.")
            }
        }
        return
    }
    val density = LocalDensity.current
    val bounds = LocalWindowInfo.current.containerSize
    val width = with(density) { bounds.width.toDp() }
    val height = with(density) { bounds.height.toDp() }
    val compactMap = width < 360.dp || height < 480.dp || (width < 440.dp && density.fontScale > 1.25f)
    val detailGeometry = map.geometry
    val pacific = featureDetailsUsePacific(studyScope, feature.continent, feature.region)
    val projection = if (pacific) 1 else 0
    val localShape = feature.maps[projection]
    val openFocused = focusedExplore.takeIf { showFieldSection }
    val openTerrain = openFocused ?: explore
    val terrainLabel = if (openFocused != null) "Explore in 3D" else exploreLabel
    val section = feature.fieldSection
    val sectionShape = section?.maps?.getOrNull(projection)
    val focusedShape = when {
        sectionShape != null && showFieldSection -> sectionShape
        sectionShape != null -> localShape.copy(sectionPath = sectionShape.sectionPath, sectionIsFrame = true)
        showBroaderMap -> localShape.overview ?: localShape
        else -> localShape
    }
    val summitContourKey = feature.summitContoursMetres.takeIf { it.isNotEmpty() }?.let { levels ->
        "Contours: " + levels.joinToString(" / ") { format.format(it) } + " m"
    }
    val mountain = feature.category == "Mountain ranges" || feature.category == "Mountain peaks"
    val terrain = mountain || feature.category in setOf("Volcanoes", "Deserts")
    val water = focusedShape.sourcedWaterfall ||
        feature.category in setOf("Rivers", "Lakes and reservoirs", "Oceans", "Seas", "Waterfalls")
    val referenceVisit = feature.catalogOnly || !roomOffersPractice ||
        (!allowReferenceStudy && feature.category in setOf("World Heritage", "Landmarks", "Polar regions"))
    val pilot = feature.id == NIAGARA_STUDY_PILOT
    val pilotLookup = pilot && visit == GeographyVisit.LOOKUP && !referenceVisit && !studied
    val pilotStudy = pilot && visit == GeographyVisit.STUDY && !referenceVisit
    NiagaraStudyCredit(enabled = pilotStudy && !studied && detailGeometry != null, save = study)
    val uriHandler = LocalUriHandler.current
    val textColors = MaterialTheme.colorScheme
    val tint = when {
        textColors.background.luminance() < 0.24f -> textColors.surfaceVariant
        mountain -> textColors.primaryContainer
        terrain -> Color(0xFFEFE5D8)
        water -> Color(0xFFE3F0F7)
        else -> textColors.secondaryContainer
    }
    var failedSource by remember(feature.id) { mutableStateOf(false) }
    val source = when {
        feature.category == "Wonders" && feature.collection?.startsWith("Seven Wonders of the Ancient") == true -> "National Geographic"
        feature.category == "Wonders" -> "New7Wonders Foundation"
        feature.category == "Volcanoes" -> if (feature.source?.contains("usgs.gov") == true)
            "U.S. Geological Survey" else "Smithsonian Global Volcanism Program"
        feature.category == "Landmarks" -> "Official landmark sources"
        feature.category == "World Heritage" -> "UNESCO DataHub • World Heritage List • CC BY-SA 4.0"
        feature.category == "Polar regions" -> "NOAA ETOPO 2022"
        feature.category == "Waterfalls" -> when (feature.id) {
            "waterfall-niagara" -> "Canadian Geographical Names Database"
            "waterfall-yosemite" -> "U.S. Geological Survey"
            else -> "UNESCO World Heritage Centre"
        }
        feature.collection == "The 14 eight-thousanders" -> "UIAA and 8000ers.com"
        else -> "Natural Earth"
    }
    // Large text must not make lesson controls compete with a gesture-consuming map.
    val scrollLesson = compactMap
    Column(Modifier.fillMaxSize()
        .then(if (scrollLesson) Modifier.verticalScroll(rememberScrollState()) else Modifier)
        .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!pilot) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (roomLabel == null) GeographyAction(if (compactMap) "Back" else "Back to Geography", mountain, back)
            if (preview != null) OutlinedButton(onClick = { showPhoto = !showPhoto; showFacts = false }) {
                Text(if (showPhoto) "Focused map" else "Site photo")
            }
            if (!showPhoto && !showFacts && section != null) {
                OutlinedButton(onClick = { showFieldSection = !showFieldSection }) {
                    Text(if (showFieldSection) {
                        if (feature.category == "Mountain ranges") "Wider range" else "Wider map"
                    } else section.title)
                }
            }
            if (!showPhoto && !showFacts && localShape.overview != null) {
                OutlinedButton(onClick = { showBroaderMap = !showBroaderMap }) {
                    Text(if (showBroaderMap) "Mutianyu section" else "Wider wall map")
                }
            }
            if (!showPhoto) GeographyAction(
                if (showFacts) "Map" else if (referenceVisit) "Site details"
                else "Facts",
                mountain || roomLabel != null, { showFacts = !showFacts },
            )
        }
        Card(colors = CardDefaults.cardColors(containerColor = tint, contentColor = textColors.onSurface)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(listOfNotNull(feature.category, feature.region).joinToString(" \u00b7 "),
                    style = MaterialTheme.typography.labelMedium)
                if (pilot) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(feature.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        if (pilotLookup) OutlinedButton(onClick = study, modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) { Text("Mark studied") }
                        else if (studied) Text("Studied", style = MaterialTheme.typography.labelSmall)
                    }
                } else Text(feature.name, style = MaterialTheme.typography.titleLarge)
                if (roomLabel != null) {
                    feature.lengthKm?.let { length ->
                        Text(format.format(length) + " km · reference length", style = MaterialTheme.typography.labelLarge)
                    }
                    if (feature.category == "Rivers") Text("Map: generalized river segments", style = MaterialTheme.typography.bodySmall)
                    feature.mappedAreaKm2?.let { area ->
                        val hint = if (feature.hasPartialMappedLakeArea) "mapped area, one part" else "approx. mapped area"
                        Text(format.format(area) + " km² · " + hint, style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (peakStep != null) {
                    val value = if (feature.id == "mountain-peaks-1159105715") "8,848.86"
                        else feature.elevationM?.let(format::format).orEmpty()
                    Text("Peak ${peakStep.rank} of ${peakStep.total} · $value m", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (peakStep != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!studied) Button(onClick = study, modifier = Modifier.heightIn(min = 48.dp)) { Text("Mark studied") }
                val action = when {
                    peakStep.last && peakStep.total == 7 -> "Back to seven peaks"
                    peakStep.last -> "Back to peak list"
                    studied -> "Next peak"
                    else -> "Skip peak"
                }
                if (studied) Button(onClick = peakStep.advance, modifier = Modifier.heightIn(min = 48.dp)) { Text(action) }
                else OutlinedButton(onClick = peakStep.advance, modifier = Modifier.heightIn(min = 48.dp)) { Text(action) }
            }
        }
        if (!pilot && roomLabel != null && !referenceVisit && peakStep == null && !studied) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                Button(onClick = study, modifier = Modifier.heightIn(min = 48.dp)) { Text("Mark studied") }
            }
        }
        if (!pilot && scrollLesson && openTerrain != null && !showPhoto) {
            OutlinedButton(onClick = openTerrain, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(terrainLabel)
            }
        }
        if (showPhoto && preview != null) {
            val photoLayout = if (scrollLesson) Modifier.fillMaxWidth()
                else Modifier.weight(1f).verticalScroll(rememberScrollState())
            Column(photoLayout.padding(bottom = 16.dp)) {
                LandmarkStory(preview, Modifier.fillMaxWidth())
            }
        } else if (!showFacts) {
            if (detailGeometry != null) GeographyMap(detailGeometry, countries, focusedShape, pacific,
                river = water, terrain = terrain,
                modifier = (if (scrollLesson) Modifier.heightIn(min = 210.dp, max = 250.dp) else Modifier.weight(1f)).fillMaxWidth(),
                showOverviewControl = !pilot && !mountain && roomLabel == null, animateFocus = true,
                showZoomControls = !pilot,
                openMapCredit = feature.sourcedOutline?.source?.takeIf { pilot || focusedShape.sourcedEnglishHeritageCore }?.let { url ->
                    { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }
                },
                boundedRegion = mountain || roomLabel != null,
                localGeometry = (feature.localMapCredit != null && !showBroaderMap) || summitContourKey != null ||
                    focusedShape.localFieldOverlay || feature.sourcedOutline != null,
                outlineCategory = feature.category.takeIf {
                    feature.localMapCredit != null || summitContourKey != null || feature.sourcedOutline != null
                })
            else if (map.failed) TextButton(onClick = loadMap) { Text("Retry map") }
            else Text("Opening the focused map.")
            section?.let {
                Text(if (showFieldSection) it.localLegend
                    else "Blue box or dot: the 3D section.", style = MaterialTheme.typography.bodySmall)
            }
            summitContourKey?.let { Text("Dot: summit. $it", style = MaterialTheme.typography.bodySmall) }
            feature.sourcedOutline?.takeUnless { pilot }?.let {
                val key = if (focusedShape.studyPoint != null) "Dot: summit reference. " else ""
                val credit = it.mapCredit.takeIf(String::isNotBlank)?.let { value -> " $value" }.orEmpty()
                Text("$key${it.label}.$credit", style = MaterialTheme.typography.bodySmall)
            }
            feature.localMapCredit?.let {
                Text(if (showBroaderMap) "Mapped wall fragments across northern China. Coverage is incomplete. © OpenStreetMap contributors (ODbL)."
                    else "Bold line: Towers 8–10 in 3D. $it", style = MaterialTheme.typography.bodySmall)
            }
            if (pilot) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (openTerrain != null) Button(onClick = openTerrain, modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)) {
                        Text("Explore area")
                    }
                    OutlinedButton(onClick = { showFacts = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Facts")
                    }
                }
            } else if (openTerrain != null && !scrollLesson) {
                if (terrainLabel == "Explore regional terrain" && referenceVisit) {
                    TextButton(onClick = openTerrain, modifier = Modifier.fillMaxWidth()) { Text(terrainLabel) }
                } else {
                    Button(onClick = openTerrain, modifier = Modifier.fillMaxWidth()) { Text(terrainLabel) }
                }
            }
        } else {
            val factsLayout = if (scrollLesson) Modifier.fillMaxWidth()
                else Modifier.weight(1f).verticalScroll(rememberScrollState())
            if (pilot) {
                NiagaraPilotFacts(factsLayout.padding(bottom = 12.dp))
                OutlinedButton(onClick = { showFacts = false },
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) { Text("Map") }
            } else Column(factsLayout.padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = tint, contentColor = textColors.onSurface)) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        feature.collection?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                        feature.fact?.let { Text(it) }
                        feature.lengthKm?.let {
                            Text("Reference length " + format.format(it) + " km")
                            Text(riverLengthSource, style = MaterialTheme.typography.bodySmall)
                        }
                        feature.elevationM?.let {
                            Text("Reference elevation " + format.format(it) + " m")
                            Text(feature.elevationSource, style = MaterialTheme.typography.bodySmall)
                        }
                        feature.mappedAreaKm2?.let {
                            val label = if (feature.hasPartialMappedLakeArea) "Approximate mapped area (one part)"
                                else "Approximate mapped area"
                            Text(label + " " + format.format(it) + " km²")
                            Text(feature.mappedLakeAreaSource, style = MaterialTheme.typography.bodySmall)
                        }
                        if (summitContourKey != null) {
                            Text(summitContourKey)
                            Text("Approximate elevation contours from the 3D terrain data, not the mountain's boundary. " +
                                (feature.summitContourCredit ?: "Mapzen / Tilezen, USGS SRTM."),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Text(feature.sourcedOutline?.let { "${it.note} ${it.credit}" }
                            ?: feature.localMapCredit ?: if (summitContourKey != null)
                            "Contour heights are not the reference summit elevation."
                            else if (feature.maps.first().path.isNotBlank())
                            "Map: generalized outline for study, not an exact boundary."
                            else if (section != null) "Wider map: representative point, not a full outline."
                            else "Map: representative point, not a full outline.")
                        section?.let {
                            Text(it.factsCaption)
                            Text(it.credit, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = {
                                runCatching { uriHandler.openUri(it.source) }.onFailure { failedSource = true }
                            }) { Text(it.sourceLabel) }
                            it.supportingReference?.let { reference ->
                                Text(reference.summary)
                                Text(reference.credit, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = {
                                    failedSource = runCatching { uriHandler.openUri(reference.url) }.isFailure
                                }) { Text(reference.label) }
                            }
                        }
                        val heightUrl = feature.knownElevationSource?.url
                        val citedHeight = heightUrl != null && heightUrl == feature.source
                        val sourcePrefix = if (citedHeight && section != null && source == "Natural Earth")
                            "Wider map source" else "Source"
                        Text("$sourcePrefix: $source", style = MaterialTheme.typography.bodySmall)
                        feature.source?.takeIf { it.startsWith("https://") && it != section?.source }?.let { url ->
                            val openSource = { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }
                            if (url == heightUrl) {
                                OutlinedButton(onClick = openSource) { Text("Open height reference") }
                            } else {
                                TextButton(onClick = openSource) { Text("Open source (internet)") }
                            }
                        }
                        feature.coordinateSource?.takeIf {
                            it.startsWith("https://") && it != feature.source && it != section?.source
                        }?.let { url ->
                            TextButton(onClick = { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }) {
                                Text("Open map reference (internet)")
                            }
                        }
                        feature.sourcedOutline?.referenceSource?.let { url ->
                            TextButton(onClick = { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }) {
                                Text("Open summit reference (internet)")
                            }
                        }
                        if (localShape.requiresOsmAttribution || localShape.sourcedEnglishHeritageCore) feature.sourcedOutline?.source?.let { url ->
                            TextButton(onClick = { failedSource = runCatching { uriHandler.openUri(url) }.isFailure }) {
                                Text("Open map data license (internet)")
                            }
                        }
                        if (failedSource) Text("No app could open this source.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (openTerrain != null && !scrollLesson) {
                if (terrainLabel == "Explore regional terrain" && referenceVisit) {
                    TextButton(onClick = openTerrain, modifier = Modifier.fillMaxWidth()) { Text(terrainLabel) }
                } else {
                    Button(onClick = openTerrain, modifier = Modifier.fillMaxWidth()) { Text(terrainLabel) }
                }
            }
                if (!referenceVisit && roomLabel == null && peakStep == null) {
                    GeographyAction(if (studied) "Studied" else "Mark studied", mountain, study, !studied)
                }
            }
        }
    }
}

@Composable
private fun GeographyAction(label: String, outlined: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    if (outlined) OutlinedButton(onClick = onClick, enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
    else TextButton(onClick = onClick, enabled = enabled) { Text(label) }
}
