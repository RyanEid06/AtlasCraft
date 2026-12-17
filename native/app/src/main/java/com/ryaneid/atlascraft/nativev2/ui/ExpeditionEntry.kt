package com.ryaneid.atlascraft.nativev2.ui

import android.content.Context
import android.content.Intent
import com.ryaneid.atlascraft.nativev2.data.reviewedVisitId
import org.json.JSONArray

private const val expeditionActivity = "com.ryaneid.atlascraft.expedition.ExpeditionActivity"
private const val expeditionFeature = "atlascraft.expedition.FEATURE"

internal enum class ExpeditionDestination(val key: String) {
    HimalayanRange("range"), Everest("everest"), Nile("nile"), Dubai("dubai"),
    HagiaSophia("hagia"), Baalbek("baalbek"), ElizabethTower("london"), EiffelTower("paris"), Antarctica("antarctica"),
    Kilauea("kilauea"), Rainier("rainier"),
}

internal fun geographicExpedition(id: String): ExpeditionDestination? = when (id) {
    "mountain-ranges-1159104307" -> ExpeditionDestination.HimalayanRange
    "mountain-peaks-1159105715" -> ExpeditionDestination.Everest
    "rivers-c703ffe1ee35" -> ExpeditionDestination.Nile
    "cities-1159151497" -> ExpeditionDestination.Dubai
    "volcano-332010" -> ExpeditionDestination.Kilauea
    "volcano-321030" -> ExpeditionDestination.Rainier
    "polar-regions-1159320335" -> ExpeditionDestination.Antarctica
    else -> id.removePrefix("place-").takeIf { id.startsWith("place-") }
        ?.let { key -> ExpeditionDestination.entries.firstOrNull { it.key == key } }
}

internal fun Context.expeditionAction(destination: ExpeditionDestination?): (() -> Unit)? =
    destination?.let { expeditionAction(it.key) }

internal fun Context.regionalReliefAction(siteId: String): (() -> Unit)? =
    expeditionAction("regional", siteId)

private fun Context.expeditionAction(key: String, siteId: String? = null): (() -> Unit)? {
    val intent = Intent().setClassName(packageName, expeditionActivity)
        .putExtra(expeditionFeature, key)
        .apply { if (siteId != null) putExtra("atlascraft.expedition.SITE", siteId) }
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    // An explicit Intent echoes its class without checking whether Android can launch it.
    if (packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName != packageName) return null
    return { startActivity(intent) }
}

internal data class ReviewedPlace(
    val id: String, val name: String, val description: String, val expedition: ExpeditionDestination?,
)

internal fun Context.reviewedPlaces(countryCode: String): List<ReviewedPlace> {
    val records = JSONArray(assets.open("places-to-visit.json").bufferedReader().use { it.readText() })
    return buildList {
        for (index in 0 until records.length()) {
            val place = records.getJSONObject(index)
            if (place.getString("code") != countryCode) continue
            val expedition = ExpeditionDestination.entries.firstOrNull { it.key == place.optString("focus") }
            add(ReviewedPlace(reviewedVisitId(expedition?.key, countryCode),
                place.getString("label"), place.getString("fact"), expedition))
        }
    }
}
