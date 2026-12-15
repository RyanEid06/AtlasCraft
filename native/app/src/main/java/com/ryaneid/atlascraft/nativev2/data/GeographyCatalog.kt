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
        val raw = canonicalFeatures(data.getJSONArray("features").features())
        val rawIds = raw.mapTo(mutableSetOf()) { it.id }
        val items = raw.map { feature -> peaks[feature.id]?.copy(maps = feature.maps) ?: feature } +
            peaks.values.filterNot { it.id in rawIds } + wonders.features() + landforms.features()
        return GeographyData(data.getInt("year"), data.getString("currencyDate"), countries, territories, items)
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
            )
    }
}

private fun JSONObject.textOrNull(name: String): String? = if (isNull(name)) null else getString(name)

private fun JSONObject.strings(key: String): List<String> =
    getJSONArray(key).let { items -> List(items.length()) { items.getString(it) } }
