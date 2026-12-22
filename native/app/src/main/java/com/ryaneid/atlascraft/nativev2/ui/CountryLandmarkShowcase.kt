package com.ryaneid.atlascraft.nativev2.ui

import android.content.Context
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

internal enum class LandmarkPresentation { AUTHORED_3D, MAP, REFERENCE }

internal data class LandmarkPhoto(
    val asset: String, val alt: String, val author: String, val license: String,
    val licenseUrl: String, val sourceUrl: String, val changes: String,
)

internal data class CountryLandmark(
    val id: String, val aliases: Set<String>, val name: String, val description: String,
    val sourceName: String, val sourceUrl: String, val presentation: LandmarkPresentation,
    val latitude: Double, val longitude: Double, val photo: LandmarkPhoto?,
)

private const val fieldPhotoGroup = "field-study-photos"

private val landmarkAssets = java.util.WeakHashMap<android.content.res.AssetManager, Map<String, List<CountryLandmark>>>()

private fun Context.curatedLandmarks(): Map<String, List<CountryLandmark>> = synchronized(landmarkAssets) {
    landmarkAssets[assets]?.let { return@synchronized it }
    val records: Map<String, List<CountryLandmark>> = try {
        val json = assets.open("country-landmark-showcase.json").bufferedReader().use { it.readText() }
        val countryKeys = JSONObject(json).getJSONObject("countries").keys().asSequence()
        buildMap {
            countryKeys.forEach { put(it, parseCountryLandmarkShowcase(json, it)) }
            put(fieldPhotoGroup, readFieldStudyPhotos())
        }
    } catch (_: IOException) {
        emptyMap()
    } catch (_: JSONException) {
        emptyMap()
    } catch (_: IllegalArgumentException) {
        emptyMap()
    }
    landmarkAssets[assets] = records
    records
}

internal fun Context.countryLandmarkShowcase(countryCode: String): List<CountryLandmark> =
    curatedLandmarks()[countryCode].orEmpty()

internal fun Context.curatedLandmarkById(id: String): CountryLandmark? =
    curatedLandmarks().values.asSequence().flatten().firstOrNull { it.id == id || id in it.aliases }

private fun Context.readFieldStudyPhotos(): List<CountryLandmark> = try {
    val data = assets.open("field-study-photos.json").bufferedReader().use { it.readText() }
    parseFieldStudyPhotos(data)
} catch (_: IOException) {
    emptyList()
} catch (_: JSONException) {
    emptyList()
} catch (_: IllegalArgumentException) {
    emptyList()
}

internal fun parseFieldStudyPhotos(json: String): List<CountryLandmark> {
    val root = JSONObject(json)
    return if (root.optInt("schemaVersion") == 1) parseLandmarkRows(root.getJSONArray("places")) else emptyList()
}

internal fun parseCountryLandmarkShowcase(json: String, countryCode: String): List<CountryLandmark> {
    val root = JSONObject(json)
    if (root.optInt("schemaVersion") != 1) return emptyList()
    val rows = root.getJSONObject("countries").optJSONArray(countryCode) ?: return emptyList()
    return parseLandmarkRows(rows)
}

private fun parseLandmarkRows(rows: org.json.JSONArray): List<CountryLandmark> {
    val seen = mutableSetOf<String>()
    return List(rows.length()) { i ->
        val row = rows.getJSONObject(i)
        val id = row.getString("id")
        val aliasRows = row.optJSONArray("aliases")
        val aliases = if (aliasRows == null) emptySet() else List(aliasRows.length(), aliasRows::getString).toSet()
        require((aliases + id).all { isValidRegionalSiteId(it) && seen.add(it) })
        val latitude = row.getDouble("latitude")
        val longitude = row.getDouble("longitude")
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        val sourceUrl = row.getString("sourceUrl")
        require(sourceUrl.startsWith("https://"))
        val photo = row.optJSONObject("photo")?.let {
            val asset = it.getString("asset")
            val licenseUrl = it.getString("licenseUrl")
            val mediaUrl = it.getString("sourceUrl")
            require(Regex("landmark-photos/[a-z0-9-]+\\.(?:jpg|webp)").matches(asset))
            require(licenseUrl.startsWith("https://") && mediaUrl.startsWith("https://"))
            LandmarkPhoto(asset, it.getString("alt"), it.getString("author"), it.getString("license"),
                licenseUrl, mediaUrl, it.getString("changes"))
        }
        CountryLandmark(id, aliases, row.getString("name"), row.getString("description"),
            row.getString("sourceName"), sourceUrl, LandmarkPresentation.valueOf(row.getString("presentation")),
            latitude, longitude, photo)
    }
}

internal data class LandmarkShortlist(val curated: Boolean, val landmarks: List<CountryLandmark>)

/** Ordered for usability, never an estimate of popularity. The full directory remains separate. */
internal fun Context.countryLandmarkShortlist(countryCode: String, heritage: List<com.ryaneid.atlascraft.nativev2.domain.GeographyFeature>): LandmarkShortlist {
    val curated = countryLandmarkShowcase(countryCode)
    if (curated.isNotEmpty()) return LandmarkShortlist(true, curated.take(7))
    val reviewed = try {
        val rows = assets.open("places-to-visit.json").bufferedReader().use { org.json.JSONArray(it.readText()) }
        List(rows.length(), rows::getJSONObject).filter { it.optString("code") == countryCode }.mapNotNull { row ->
            val source = row.optString("sourceUrl")
            val name = row.optString("label")
            val fact = row.optString("fact")
            val lat = row.optDouble("latitude")
            val lon = row.optDouble("longitude")
            if (!source.startsWith("https://") || name.isBlank() || fact.isBlank() ||
                lat !in -90.0..90.0 || lon !in -180.0..180.0) return@mapNotNull null
            val focus = row.optString("focus").takeIf { key -> ExpeditionDestination.entries.any { it.key == key } }
            CountryLandmark(com.ryaneid.atlascraft.nativev2.data.reviewedVisitId(focus, countryCode),
                emptySet(), name, fact, row.optString("source").ifBlank { "Bundled Atlas reference" }, source,
                if (focus == null) LandmarkPresentation.MAP else LandmarkPresentation.AUTHORED_3D, lat, lon, null)
        }.sortedBy(CountryLandmark::id)
    } catch (_: IOException) {
        emptyList()
    } catch (_: JSONException) {
        emptyList()
    }
    val siteIds = heritage.associateBy { it.id }
    val heritageRows = if (siteIds.isEmpty()) emptyList() else try {
        val rows = assets.open("world-heritage.json").bufferedReader().use { JSONObject(it.readText()).getJSONArray("features") }
        List(rows.length(), rows::getJSONObject).mapNotNull { row ->
            val id = row.optString("id")
            val site = siteIds[id] ?: return@mapNotNull null
            val dossier = id.removePrefix("heritage-").takeIf { it.matches(Regex("[0-9]+")) } ?: return@mapNotNull null
            val lat = row.optDouble("latitude")
            val lon = row.optDouble("longitude")
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return@mapNotNull null
            val year = row.optInt("year")
            val kind = row.optString("collection").ifBlank { "World Heritage" }
            val description = if (year > 0) "$kind · UNESCO inscription: $year." else "$kind · UNESCO World Heritage List."
            CountryLandmark(id, emptySet(), site.name, description, "UNESCO World Heritage Centre",
                "https://whc.unesco.org/en/list/$dossier/", LandmarkPresentation.MAP, lat, lon, null)
        }.sortedWith(compareBy<CountryLandmark> { it.name.lowercase(java.util.Locale.ROOT) }.thenBy { it.id })
    } catch (_: IOException) {
        emptyList()
    } catch (_: JSONException) {
        emptyList()
    }
    return LandmarkShortlist(false, distinctLandmarks(reviewed + heritageRows))
}

internal fun distinctLandmarks(rows: List<CountryLandmark>): List<CountryLandmark> {
    val ids = mutableSetOf<String>()
    val names = mutableSetOf<String>()
    return rows.filter { row ->
        val heading = java.text.Normalizer.normalize(row.name, java.text.Normalizer.Form.NFKD)
            .replace(Regex("\\p{M}"), "").lowercase(java.util.Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val current = row.aliases + row.id
        if (current.any(ids::contains) || heading.isBlank() || !names.add(heading)) false else {
            ids.addAll(current)
            true
        }
    }.take(7)
}
