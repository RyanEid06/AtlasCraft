package com.ryaneid.atlascraft.nativev2.data

import android.content.res.AssetManager
import com.ryaneid.atlascraft.nativev2.domain.Country
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject

class CountryCatalog(private val assets: AssetManager) {
    fun load(): List<Country> {
        val json = assets.open("countries.json").bufferedReader().use { JSONArray(it.readText()) }
        val alternateCapitals = assets.open("alternate-capitals.json").bufferedReader()
            .use { JSONObject(it.readText()) }
        val countries = List(json.length()) { index ->
            val entry = json.getJSONObject(index)
            val aliases = entry.getJSONArray("aliases")
            val code = entry.getString("code")
            val capitals = alternateCapitals.optJSONArray(code)
            Country(
                code = code,
                name = entry.getString("name"),
                capital = entry.getString("capital"),
                continent = entry.getString("continent"),
                subregion = entry.getString("subregion"),
                fact = entry.getString("fact"),
                aliases = List(aliases.length()) { aliases.getString(it) },
                alternateCapitals = capitals?.let { names -> List(names.length()) { names.getString(it) } }.orEmpty(),
            )
        }
        if (countries.size != 197 || countries.map { it.code }.distinct().size != 197) {
            throw IOException("Unexpected bundled country roster")
        }
        return countries
    }
}
