package com.ryaneid.atlascraft.nativev2.data

import android.content.res.AssetManager
import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.MapCountry
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.MapPolygon
import com.ryaneid.atlascraft.nativev2.domain.MapScene
import org.json.JSONObject

class MapCatalog(private val assets: AssetManager) {
    private val bundled by lazy { read() }

    fun load(): AtlasGeometry = bundled

    private fun read(): AtlasGeometry {
        val data = assets.open("reference-map.json").bufferedReader().use { JSONObject(it.readText()) }
        val antarctica = assets.open("antarctica-context.json").bufferedReader().use { JSONObject(it.readText()) }
        val views = data.getJSONObject("frames")
        val frames = views.keys().asSequence().associateWith { key ->
            val box = views.getJSONArray(key)
            val frame = MapFrame(box.floatAt(0), box.floatAt(1), box.floatAt(2), box.floatAt(3))
            if (key.isEmpty()) frame.copy(height = maxOf(frame.height, antarctica.getDouble("bottom").toFloat() + 12f - frame.y))
            else frame
        }
        val scenes = data.getJSONArray("projections")
        val parsed = List(scenes.length()) { index ->
            val projection = scenes.getJSONObject(index)
            val backdrop = projection.getJSONArray("context")
            val countries = projection.getJSONArray("countries")
            val context = List(backdrop.length()) { MapPolygon.fromReferencePath(backdrop.getString(it)) }
            MapScene(
                countries = List(countries.length()) { position ->
                    val row = countries.getJSONArray(position)
                    val path = row.getString(1).takeIf { it.isNotEmpty() }?.let { MapPolygon.fromReferencePath(it) }
                    MapCountry(row.getString(0), path, MapPoint(row.floatAt(2), row.floatAt(3)), row.floatAt(4))
                },
                context = if (index == 0) context + MapPolygon.fromReferencePath(antarctica.getString("path")) else context,
            )
        }
        check(parsed.map { it.countries.size } == listOf(197, 14))
        return AtlasGeometry(parsed[0], parsed[1], frames)
    }
}

private fun org.json.JSONArray.floatAt(index: Int) = getDouble(index).toFloat()
