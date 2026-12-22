package com.ryaneid.atlascraft.nativev2.data

import android.content.res.AssetManager
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.CountryStatistics
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyFieldSection
import com.ryaneid.atlascraft.nativev2.domain.DatedIceOutlines
import com.ryaneid.atlascraft.nativev2.domain.FieldReference
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatures
import com.ryaneid.atlascraft.nativev2.domain.SourcedGeographyOutline
import org.json.JSONArray
import org.json.JSONObject

data class TerritoryDetails(
    val officialLanguages: List<String>, val regionalOrDeFactoLanguages: List<String>,
    val currencies: List<String>, val zones: List<String>,
)

data class GeographyData(
    val year: Int, val currencyDate: String, val countries: Map<String, CountryStatistics>,
    val territories: Map<String, TerritoryDetails>, val features: List<GeographyFeature>,
    val heritageByCountry: Map<String, List<GeographyFeature>> = emptyMap(),
)

class GeographyCatalog(private val assets: AssetManager) {
    private val bundled by lazy { read() }

    fun load(): GeographyData = bundled

    private fun read(): GeographyData {
        val data = assets.open("geography.json").bufferedReader().use { JSONObject(it.readText()) }
        val facts = data.getJSONObject("facts")
        val countries = facts.keys().asSequence().associateWith { code ->
            val row = facts.getJSONObject(code)
            val neighbors = row.getJSONArray("neighbors")
            CountryStatistics(row.optDouble("population").takeIf(Double::isFinite)?.toLong(),
                row.optDouble("landKm2").takeIf(Double::isFinite), List(neighbors.length()) { neighbors.getString(it) })
        }
        val supplemental = data.getJSONObject("territories")
        val territories = supplemental.keys().asSequence().associateWith { code ->
            val row = supplemental.getJSONObject(code)
            TerritoryDetails(row.strings("official"), row.strings("otherOfficial"),
                row.strings("currencies"), row.strings("zones"))
        }
        val wonders = assets.open("wonders.json").bufferedReader().use { JSONArray(it.readText()) }
        val peaks = assets.open("highest-peaks.json").bufferedReader().use { JSONArray(it.readText()) }
            .features().associateBy { it.id }
        val landforms = assets.open("curated-landforms.json").bufferedReader().use { JSONArray(it.readText()) }
        val volcanoes = assets.open("volcano-reference.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONArray("features").features()
        }
        val visits = assets.open("places-to-visit.json").bufferedReader().use { JSONArray(it.readText()) }
        val visitFeatures = List(visits.length()) { visits.getJSONObject(it) }
            .filter { it.has("maps") }
            .map { place -> JSONObject().apply {
                put("id", reviewedVisitId(place.textOrNull("focus"), place.getString("code")))
                put("name", place.getString("label"))
                put("category", "Landmarks")
                put("region", place.getString("country"))
                put("source", place.getString("sourceUrl"))
                put("coordinateSource", place.textOrNull("coordinateSource"))
                put("fact", place.getString("fact"))
                put("maps", place.getJSONArray("maps"))
            } }
        val raw = canonicalFeatures(data.getJSONArray("features").features())
        val rawIds = raw.mapTo(mutableSetOf()) { it.id }
        val heritageRows = assets.open("world-heritage.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONArray("features")
        }
        val heritageSites = List(heritageRows.length()) { heritageRows.getJSONObject(it) }
        val wall = assets.open("mutianyu-traces-odbl.json").bufferedReader().use { JSONObject(it.readText()) }
        val wallIds = wall.strings("ids").toSet()
        val wallMaps = wall.getJSONArray("maps")
        val wallOverviewMaps = assets.open("wall-overview-odbl.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONArray("maps")
        }
        fun JSONObject.traceFrame(): MapFrame {
            val bounds = getJSONArray("bounds")
            return MapFrame(bounds.getDouble(0).toFloat(), bounds.getDouble(1).toFloat(),
                bounds.getDouble(2).toFloat(), bounds.getDouble(3).toFloat())
        }
        fun GeographyFeature.withLocalWallTrace(): GeographyFeature {
            if (id !in wallIds) return this
            return copy(
                maps = maps.mapIndexed { index, shape ->
                    val trace = wallMaps.getJSONObject(index)
                    val overview = wallOverviewMaps.getJSONObject(index)
                    shape.copy(
                        path = trace.getString("path"), frame = trace.traceFrame(),
                        sectionPath = trace.getString("sectionPath"),
                        overview = GeographyShape(shape.anchor, overview.traceFrame(), overview.getString("path")),
                    )
                },
                coordinateSource = wall.getString("source"),
                localMapCredit = wall.getString("credit"),
            )
        }
        val heritage = JSONArray(heritageSites.map { row ->
            row.apply {
                put("category", "World Heritage")
                put("source", "https://whc.unesco.org/en/list/${getString("id").removePrefix("heritage-")}/")
                val reference = if (getBoolean("shared")) " The pin marks one reference point of this shared site and may lie in another country." else ""
                put("fact", "Inscribed in ${getInt("year")} on the UNESCO World Heritage List.$reference")
            }
        }).features().map { it.withLocalWallTrace() }
        val byCountry = buildMap<String, MutableList<GeographyFeature>> {
            heritageSites.zip(heritage).forEach { (row, feature) ->
                row.strings("codes").forEach { code -> getOrPut(code) { mutableListOf() }.add(feature) }
            }
        }
        val terrainIds = assets.open("regional-terrain-sites.json").bufferedReader().use {
            JSONObject(it.readText()).keys().asSequence().toSet()
        }
        val contourRows = assets.open("summit-contours.json").bufferedReader().use { JSONArray(it.readText()) }
        val contoursById = List(contourRows.length(), contourRows::getJSONObject)
            .associateBy { it.getString("id") }
        fun GeographyFeature.withSummitContours(): GeographyFeature {
            val row = contoursById[id] ?: return this
            val contourMaps = row.getJSONArray("maps")
            val levels = row.getJSONArray("elevationsM")
            return copy(
                maps = maps.mapIndexed { index, map ->
                    val contour = contourMaps.getJSONObject(index)
                    val point = contour.getJSONArray("summit")
                    map.copy(path = contour.getString("path"), frame = contour.traceFrame(),
                        studyPoint = MapPoint(point.getDouble(0).toFloat(), point.getDouble(1).toFloat()))
                },
                summitContoursMetres = List(levels.length(), levels::getInt),
                summitContourCredit = row.optString("credit").takeIf(String::isNotBlank),
            )
        }
        val legacyFieldSections = listOf("baltoro-field-section.json", "mont-blanc-field-section.json", "aconcagua-field-section.json", "columbia-icefield-field-section.json", "high-atlas-field-section.json", "southern-alps-field-section.json", "ellsworth-field-section.json", "drakensberg-field-section.json", "broad-peak-field-section.json", "aconcagua-peak-field-section.json", "kilimanjaro-field-section.json", "fujisan-peak-field-section.json", "mont-blanc-peak-field-section.json", "denali-field-section.json", "toubkal-peak-field-section.json", "aoraki-peak-field-section.json", "vinson-peak-field-section.json", "elbrus-field-section.json", "manaslu-field-section.json", "puncak-jaya-field-section.json", "kosciuszko-field-section.json", "rainier-field-section.json", "mount-kenya-field-section.json", "mount-stanley-field-section.json").associate { file ->
            val section = assets.open(file).bufferedReader().use { JSONObject(it.readText()) }
            section.getString("rangeId") to section
        }
        val measuredRegistry = assets.open("measured-grid-fields.json").bufferedReader().use { JSONObject(it.readText()) }
        val measuredSections = measuredRegistry.keys().asSequence().associateWith { id ->
            val key = measuredRegistry.getString(id)
            require((id.startsWith("mountain-peaks-") || id.startsWith("mountain-ranges-")) &&
                id.matches(Regex("[-a-z0-9]{1,90}")))
            require(key.matches(Regex("[a-z0-9-]{1,60}")))
            val section = assets.open("$key-field-section.json").bufferedReader().use { JSONObject(it.readText()) }
            require(section.getString("rangeId") == id)
            section
        }
        require(measuredSections.keys.intersect(legacyFieldSections.keys).isEmpty())
        val fieldSections = legacyFieldSections + measuredSections
        fun GeographyFeature.withFieldSection(): GeographyFeature {
            val section = fieldSections[id] ?: return this
            val sectionMaps = section.getJSONArray("maps")
            val kind = section.optString("kind", "historical-ice")
            if (kind !in setOf("historical-ice", "elevation-contours", "mapped-cliff", "massif-contours")) return this
            val cliff = kind == "mapped-cliff"
            val massif = kind == "massif-contours"
            val contours = kind == "elevation-contours" || massif
            val ice = kind == "historical-ice"
            val year = if (ice) section.getString("outlineDate").take(4) else null
            val legend = if (!ice) section.getString("legend") else {
                val glacier = section.getString("glacierName")
                "Blue: $glacier in $year. Dashed box: 3D section."
            }
            val iceSource = section.optJSONObject("iceReference")
            val supportingReference = (iceSource ?: section.optJSONObject("contextualReference"))?.let {
                FieldReference(it.getString("summary"), it.getString("credit"), it.getString("url"),
                    it.optString("label").ifBlank { "Open ice data" })
            }
            return copy(fieldSection = GeographyFieldSection(
                title = section.getString("localLabel"),
                localLegend = legend,
                factsCaption = when {
                    cliff -> "One mapped Amphitheatre cliff segment. Not a complete escarpment outline or a trail."
                    massif -> "Measured contours show the massif. No surveyed summit or climbing route is marked."
                    contours -> "Measured elevation contours from the 3D terrain. Not trails or a mountain boundary."
                    else -> "Glacier outline from $year. Not current conditions."
                },
                sourceLabel = when {
                    cliff -> "Open cliff source"
                    contours -> "Open terrain source"
                    else -> "Open glacier source"
                },
                source = section.getString("source"),
                credit = section.getString("credit"),
                supportingReference = supportingReference,
                measuredGrid = id in measuredSections,
                maps = maps.mapIndexed { index, shape ->
                    val projection = sectionMaps.getJSONObject(index)
                    if (!ice) {
                        val summit = if (massif) null else projection.getJSONArray("summit")
                        val path = if (cliff) projection.getString("shape") else {
                            val lines = projection.getJSONArray("contours")
                            (0 until lines.length()).joinToString("") { lines.getJSONObject(it).getString("path") }
                        }
                        GeographyShape(shape.anchor, projection.traceFrame(), path,
                            sectionPath = projection.getString("section"),
                            studyPoint = summit?.let { MapPoint(it.getDouble(0).toFloat(), it.getDouble(1).toFloat()) },
                            sectionIsFrame = true, mappedCliff = cliff, massifContours = massif,
                            datedIce = projection.optJSONObject("datedIce")?.takeIf { iceSource != null }?.let {
                                DatedIceOutlines(it.getString("earlier"), it.getString("later"))
                            },
                            localWaterPath = projection.optString("waterContext").ifBlank {
                                projection.optString("iceContext")
                            }.takeIf(String::isNotBlank),
                            localWaterIsIce = projection.optString("iceContext").isNotBlank(),
                            localBorderPath = projection.optString("localBorder").takeIf(String::isNotBlank),
                            localTrailPath = projection.optString("trailContext").takeIf(String::isNotBlank))
                    } else GeographyShape(shape.anchor, projection.traceFrame(), projection.getString("shape"),
                        sectionPath = projection.getString("section"), sectionIsFrame = true, historicalIce = true)
                },
            ))
        }
        val outlineRows = listOf("sourced-feature-outlines.json", "waterfall-outlines-odbl.json", "volcanic-rims-odbl.json").flatMap { file ->
            assets.open(file).bufferedReader().use { reader ->
                val rows = JSONArray(reader.readText())
                List(rows.length(), rows::getJSONObject)
            }
        }
        val outlines = buildMap {
            for (row in outlineRows) {
                val aliases = row.optJSONArray("aliases")?.let { list ->
                    List(list.length(), list::getString)
                }.orEmpty()
                val ids = listOf(row.getString("id")) + aliases
                ids.forEach { id -> require(put(id, row) == null) { "Duplicate sourced outline: $id" } }
            }
        }
        fun GeographyFeature.withSourcedOutline(): GeographyFeature {
            val row = outlines[id] ?: return this
            val projections = row.getJSONArray("maps")
            require(projections.length() == maps.size && maps.size == 2)
            require(maps.none { it.path.isNotBlank() }) { "A new outline must not replace existing geometry: $id" }
            val source = row.getString("source")
            val kind = row.getString("kind")
            require(kind in setOf("isolated-coast", "topographic-contours", "mapped-waterfall", "mapped-volcanic-rim"))
            require(source.startsWith("https://") && row.getString("sourceSha256").matches(Regex("[a-f0-9]{64}")))
            val contours = kind == "topographic-contours"
            val waterfall = kind == "mapped-waterfall"
            val volcanicRim = kind == "mapped-volcanic-rim"
            return copy(
                maps = maps.mapIndexed { index, original ->
                    val projection = projections.getJSONObject(index)
                    val frame = projection.traceFrame()
                    val path = projection.getString("path")
                    require(frame.width > 0 && frame.height > 0 && path.startsWith("M") &&
                        (if (waterfall || volcanicRim) 'L' in path else path.endsWith("Z")))
                    val studyPoint = projection.optJSONArray("studyPoint")?.let {
                        require(it.length() == 2)
                        MapPoint(it.getDouble(0).toFloat(), it.getDouble(1).toFloat())
                    }
                    original.copy(frame = frame, path = path, studyPoint = studyPoint,
                        sourcedTopographicContours = contours, sourcedWaterfall = waterfall, sourcedVolcanicRim = volcanicRim,
                        localWaterPath = projection.textOrNull("contextPath").takeIf { waterfall },
                        isolatedSourceCoast = kind == "isolated-coast")
                },
                sourcedOutline = SourcedGeographyOutline(
                    row.getString("label"), row.getString("note"), row.getString("credit"), source, row.optString("shortCredit", row.getString("credit")),
                    row.textOrNull("referenceSource")?.also { require(it.startsWith("https://")) },
                ),
            )
        }
        val items = (raw.map { feature -> peaks[feature.id]?.copy(maps = feature.maps) ?: feature } +
            peaks.values.filterNot { it.id in rawIds } + wonders.features().map { it.withLocalWallTrace() } + landforms.features() +
            JSONArray(visitFeatures).features() + heritage + volcanoes).map { feature ->
            val withContours = feature.withSummitContours().withFieldSection().withSourcedOutline()
            if (feature.id in terrainIds) withContours.copy(hasRegionalRelief = true) else withContours
        }
        require(outlines.keys.all { id -> items.any { it.id == id && it.sourcedOutline != null } })
        return GeographyData(data.getInt("year"), data.getString("currencyDate"), countries, territories, items, byCountry)
    }

    private fun JSONArray.features() = List(length()) { index ->
            val row = getJSONObject(index)
            val maps = row.getJSONArray("maps")
            GeographyFeature(
                row.getString("id"), row.getString("name"), row.getString("category"),
                if (row.isNull("region")) null else row.getString("region"),
                row.optDouble("elevationM").takeIf(Double::isFinite)?.toInt(),
                row.optDouble("mappedAreaKm2").takeIf(Double::isFinite),
                List(maps.length()) { position ->
                    val shape = maps.getJSONArray(position)
                    val center = MapPoint(shape.getDouble(0).toFloat(), shape.getDouble(1).toFloat())
                    val width = shape.getDouble(2).toFloat()
                    val height = shape.getDouble(3).toFloat()
                    val anchor = MapPoint(shape.optDouble(5, center.x.toDouble()).toFloat(), shape.optDouble(6, center.y.toDouble()).toFloat())
                    GeographyShape(anchor, MapFrame(center.x - width / 2, center.y - height / 2, width, height), shape.getString(4))
                },
                continent = row.textOrNull("continent"),
                collection = row.textOrNull("collection"),
                fact = row.textOrNull("fact"),
                source = row.textOrNull("source"),
                coordinateSource = row.textOrNull("coordinateSource"),
                catalogOnly = row.optBoolean("catalogOnly"),
            )
    }
}

private fun JSONObject.textOrNull(name: String): String? = if (isNull(name)) null else getString(name)

internal fun reviewedVisitId(focus: String?, code: String) = "place-${focus ?: code.lowercase()}"

private fun JSONObject.strings(key: String): List<String> =
    getJSONArray(key).let { items -> List(items.length()) { items.getString(it) } }
