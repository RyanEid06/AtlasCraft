package com.ryaneid.atlascraft.nativev2.data

import android.content.res.AssetManager
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.CountryStatistics
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatures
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
        val heritage = JSONArray(heritageSites.map { row ->
            row.apply {
                put("category", "World Heritage")
                put("source", "https://whc.unesco.org/en/list/${getString("id").removePrefix("heritage-")}/")
                val reference = if (getBoolean("shared")) " The pin marks one reference point of this shared site and may lie in another country." else ""
                put("fact", "Inscribed in ${getInt("year")} on the UNESCO World Heritage List.$reference")
            }
        }).features()
        val byCountry = buildMap<String, MutableList<GeographyFeature>> {
            heritageSites.zip(heritage).forEach { (row, feature) ->
                row.strings("codes").forEach { code -> getOrPut(code) { mutableListOf() }.add(feature) }
            }
        }
        val terrainIds = assets.open("regional-terrain-sites.json").bufferedReader().use {
            JSONObject(it.readText()).keys().asSequence().toSet()
        }
        val items = (raw.map { feature -> peaks[feature.id]?.copy(maps = feature.maps) ?: feature } +
            peaks.values.filterNot { it.id in rawIds } + wonders.features() + landforms.features() +
            JSONArray(visitFeatures).features() + heritage + volcanoes).map { feature ->
            if (feature.id in terrainIds) feature.copy(hasRegionalRelief = true) else feature
        }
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
