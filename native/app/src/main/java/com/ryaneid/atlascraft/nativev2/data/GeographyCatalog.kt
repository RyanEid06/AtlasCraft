package com.ryaneid.atlascraft.nativev2.data

import android.content.res.AssetManager
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.CountryStatistics
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import org.json.JSONObject

data class GeographyData(val year: Int, val countries: Map<String, CountryStatistics>, val features: List<GeographyFeature>)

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
        val features = data.getJSONArray("features")
        val items = List(features.length()) { index ->
            val row = features.getJSONObject(index)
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
            )
        }
        return GeographyData(data.getInt("year"), countries, items)
    }
}
